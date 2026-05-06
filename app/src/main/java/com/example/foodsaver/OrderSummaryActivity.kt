package com.example.foodsaver

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.location.Geocoder
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.bumptech.glide.Glide
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject
import java.util.Locale

class OrderSummaryActivity : AppCompatActivity(), PaymentResultListener {

    private var currentDeal: Deal? = null
    private var quantity: Int = 1
    private var fulfillmentType: String? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_order_summary)

        Checkout.preload(applicationContext)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        currentDeal = intent.getSerializableExtra("DEAL") as? Deal
        quantity = intent.getIntExtra("QUANTITY", 1)
        fulfillmentType = intent.getStringExtra("FULFILLMENT_TYPE")

        val btnBack = findViewById<ImageView>(R.id.btn_back)
        val ivDealImage = findViewById<ImageView>(R.id.iv_deal_image)
        val tvFoodName = findViewById<TextView>(R.id.tv_food_name)
        val tvBakeryName = findViewById<TextView>(R.id.tv_bakery_name)
        val tvQuantity = findViewById<TextView>(R.id.tv_quantity)
        val tvPickupTime = findViewById<TextView>(R.id.tv_pickup_time)
        val tvOriginalPrice = findViewById<TextView>(R.id.tv_original_price)
        val tvDiscountPrice = findViewById<TextView>(R.id.tv_discount_price)
        val tvTotalPrice = findViewById<TextView>(R.id.tv_total_price)

        btnBack.setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.btn_edit_details).setOnClickListener {
            showEditDetailsDialog()
        }

        // Populate UI
        currentDeal?.let { deal ->
            tvFoodName.text = deal.foodName
            tvBakeryName.text = deal.sellerAddress ?: "No Address"
            tvQuantity.text = "Qty: $quantity"
            tvPickupTime.text = deal.pickupWindow

            val original = deal.originalPrice?.toDoubleOrNull() ?: 0.0
            val discounted = deal.discountedPrice?.toDoubleOrNull() ?: 0.0

            val totalOriginal = original * quantity
            val totalDiscounted = discounted * quantity
            val savings = totalOriginal - totalDiscounted

            tvOriginalPrice.text = "₹${String.format(Locale.getDefault(), "%.2f", totalOriginal)}"
            tvOriginalPrice.paintFlags = tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

            tvDiscountPrice.text = "-₹${String.format(Locale.getDefault(), "%.2f", savings)}"
            tvTotalPrice.text = "₹${String.format(Locale.getDefault(), "%.2f", totalDiscounted)}"

            Glide.with(this)
                .load(deal.imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(ivDealImage)
        }

        findViewById<Button>(R.id.btn_pay_now).setOnClickListener {
            startPayment()
        }

        fetchUserData()
        fetchCurrentLocation()
    }

    private fun startPayment() {
        val checkout = Checkout()
        // Razorpay Key ID
        checkout.setKeyID("rzp_live_PnnV5JWqKyp6bY")

        try {
            val discounted = currentDeal?.discountedPrice?.toDoubleOrNull() ?: 0.0
            val totalAmount = discounted * quantity
            // Razorpay expects amount in paise (1 INR = 100 paise)
            val amountInPaise = (totalAmount * 100).toLong()

            val options = JSONObject()
            options.put("name", "FoodSaver")
            options.put("description", "Payment for ${currentDeal?.foodName}")
            options.put("image", "https://s3.amazonaws.com/rzp-mobile/images/rzp.png")
            options.put("theme.color", "#0A591A")
            options.put("currency", "INR") // Change to your preferred currency
            options.put("amount", amountInPaise)

            val prefill = JSONObject()
            prefill.put("email", findViewById<TextView>(R.id.tv_customer_email).text.toString())
            prefill.put("contact", findViewById<TextView>(R.id.tv_customer_phone).text.toString())
            options.put("prefill", prefill)

            checkout.open(this, options)
        } catch (e: Exception) {
            Toast.makeText(this, "Error in payment initialization: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        Toast.makeText(this, "Payment Successful: $razorpayPaymentId", Toast.LENGTH_LONG).show()
        saveOrderToFirebase(razorpayPaymentId)
    }

    private fun saveOrderToFirebase(paymentId: String?) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ordersRef = FirebaseDatabase.getInstance().getReference("orders")
        val orderId = ordersRef.push().key ?: return

        val discounted = currentDeal?.discountedPrice?.toDoubleOrNull() ?: 0.0
        val totalAmount = discounted * quantity

        val orderItem = OrderItem(
            orderId = orderId,
            paymentId = paymentId,
            userId = userId,
            sellerId = currentDeal?.sellerId,
            foodName = currentDeal?.foodName,
            bakeryName = currentDeal?.sellerAddress,
            quantity = quantity,
            totalPrice = totalAmount,
            imageUrl = currentDeal?.imageUrl,
            pickupWindow = currentDeal?.pickupWindow,
            fulfillmentType = fulfillmentType,
            customerAddress = findViewById<TextView>(R.id.tv_customer_address).text.toString(),
            status = "Success",
            timestamp = System.currentTimeMillis()
        )

        ordersRef.child(orderId).setValue(orderItem)
            .addOnSuccessListener {
                createOrderNotificationForSeller(orderItem)
                Toast.makeText(this, "Order placed successfully", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, HomeActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to save order", Toast.LENGTH_SHORT).show()
            }
    }

    private fun createOrderNotificationForSeller(order: OrderItem) {
        val sellerId = order.sellerId ?: return
        val notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(sellerId)
        val notifId = notifRef.push().key ?: return

        val notification = Notification(
            notificationId = notifId,
            userId = sellerId,
            title = "New Order Received! 📦",
            message = "You have a new order for ${order.foodName} from ${findViewById<TextView>(R.id.tv_customer_name).text}",
            timestamp = System.currentTimeMillis(),
            type = "order"
        )

        notifRef.child(notifId).setValue(notification)
    }

    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment Failed: $response", Toast.LENGTH_LONG).show()
    }

    private fun fetchUserData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)

        userRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val user = snapshot.getValue(User::class.java)
                    user?.let {
                        findViewById<TextView>(R.id.tv_customer_name).text = it.fullName
                        findViewById<TextView>(R.id.tv_customer_phone).text = it.phone
                        findViewById<TextView>(R.id.tv_customer_email).text = it.email
                        findViewById<TextView>(R.id.tv_customer_address).text = it.address ?: "No Address Provided"
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@OrderSummaryActivity, "Failed to fetch user data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun fetchCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1001
            )
            return
        }

        val cancellationTokenSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            if (location != null) {
                val geocoder = Geocoder(this, Locale.getDefault())
                try {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    if (addresses != null && addresses.isNotEmpty()) {
                        val address = addresses[0].getAddressLine(0)
                        findViewById<TextView>(R.id.tv_customer_address).text = address
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Failed to get address: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Location not found. Please enable GPS.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentLocation()
        }
    }

    private fun showEditDetailsDialog() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_edit_customer_details, null)
        
        val etName = view.findViewById<EditText>(R.id.et_name)
        val etPhone = view.findViewById<EditText>(R.id.et_phone)
        val etEmail = view.findViewById<EditText>(R.id.et_email)
        val etAddress = view.findViewById<EditText>(R.id.et_address)
        val btnSave = view.findViewById<Button>(R.id.btn_save)

        val tvName = findViewById<TextView>(R.id.tv_customer_name)
        val tvPhone = findViewById<TextView>(R.id.tv_customer_phone)
        val tvEmail = findViewById<TextView>(R.id.tv_customer_email)
        val tvAddress = findViewById<TextView>(R.id.tv_customer_address)

        // Pre-fill existing data
        etName.setText(tvName.text)
        etPhone.setText(tvPhone.text)
        etEmail.setText(tvEmail.text)
        etAddress.setText(if (tvAddress.text == "No Address Provided") "" else tvAddress.text)

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val phone = etPhone.text.toString()
            val email = etEmail.text.toString()
            val address = etAddress.text.toString()

            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId != null && name.isNotEmpty() && phone.isNotEmpty() && email.isNotEmpty() && address.isNotEmpty()) {
                val updates = hashMapOf<String, Any>(
                    "fullName" to name,
                    "phone" to phone,
                    "email" to email,
                    "address" to address
                )
                FirebaseDatabase.getInstance().getReference("users")
                    .child(userId)
                    .updateChildren(updates)
                    .addOnSuccessListener {
                        tvName.text = name
                        tvPhone.text = phone
                        tvEmail.text = email
                        tvAddress.text = address
                        dialog.dismiss()
                        Toast.makeText(this, "Details updated successfully", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to save details", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.setContentView(view)
        dialog.show()
    }
}
