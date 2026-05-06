package com.example.foodsaver

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView

class DealDetailsActivity : AppCompatActivity() {

    private var quantity = 1
    private var currentDeal: Deal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_deal_details)

        currentDeal = intent.getSerializableExtra("DEAL") as? Deal

        val btnBack = findViewById<ShapeableImageView>(R.id.btn_back)
        val btnMinus = findViewById<ShapeableImageView>(R.id.btn_minus)
        val btnPlus = findViewById<ShapeableImageView>(R.id.btn_plus)
        val tvQuantitySelector = findViewById<TextView>(R.id.tv_quantity)
        val btnReserve = findViewById<MaterialButton>(R.id.btn_reserve)

        // Binding views for deal data
        val ivDeal = findViewById<ImageView>(R.id.iv_deal)
        val tvTitle = findViewById<TextView>(R.id.tv_title)
        val tvDiscount = findViewById<TextView>(R.id.tv_discount)
        val tvBakeryName = findViewById<TextView>(R.id.tv_bakery_name)
        val tvPrice = findViewById<TextView>(R.id.tv_price)
        val tvOldPrice = findViewById<TextView>(R.id.tv_old_price)
        val tvStock = findViewById<TextView>(R.id.tv_stock)
        val tvDescription = findViewById<TextView>(R.id.tv_description)
        val tvPickupTime = findViewById<TextView>(R.id.tv_pickup_time)

        val isEco = AppPreferences.isEcoMode(this)
        if (isEco) {
            findViewById<android.view.View>(R.id.image_container).visibility = android.view.View.GONE
            findViewById<com.google.android.material.card.MaterialCardView>(R.id.content_card).let {
                val params = it.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
                params.topMargin = 0
                it.layoutParams = params
            }
            tvOldPrice.visibility = android.view.View.GONE
            findViewById<android.view.View>(R.id.divider).visibility = android.view.View.GONE
        }

        // Populate UI
        currentDeal?.let { deal ->
            tvTitle.text = deal.foodName ?: "No Name"
            tvBakeryName.text = deal.sellerAddress ?: "No Address"
            tvDescription.text = deal.description ?: ""
            tvPrice.text = "₹${deal.discountedPrice ?: "0.00"}"
            tvOldPrice.text = "₹${deal.originalPrice ?: "0.00"}"
            tvOldPrice.paintFlags = tvOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            tvPickupTime.text = deal.pickupWindow ?: "N/A"
            tvStock.text = "ONLY ${deal.quantity ?: 0} LEFT"

            // Calculate discount percentage
            val original = deal.originalPrice?.toDoubleOrNull() ?: 0.0
            val discounted = deal.discountedPrice?.toDoubleOrNull() ?: 0.0
            if (original > 0 && original > discounted) {
                val discountPercent = ((original - discounted) / original * 100).toInt()
                tvDiscount.text = "-$discountPercent%"
                tvDiscount.visibility = android.view.View.VISIBLE
            } else {
                tvDiscount.visibility = android.view.View.GONE
            }

            ImageLoader.loadImage(this, deal.imageUrl, ivDeal)
        }

        btnBack.setOnClickListener {
            finish()
        }

        btnPlus.setOnClickListener {
            val maxQuantity = currentDeal?.quantity ?: 1
            if (quantity < maxQuantity) {
                quantity++
                tvQuantitySelector.text = quantity.toString()
            } else {
                Toast.makeText(this, "Maximum available reached", Toast.LENGTH_SHORT).show()
            }
        }

        btnMinus.setOnClickListener {
            if (quantity > 1) {
                quantity--
                tvQuantitySelector.text = quantity.toString()
            }
        }

        btnReserve.setOnClickListener {
            navigateToOrderSummary("PICKUP")
        }
    }

    private fun navigateToOrderSummary(fulfillmentType: String) {
        val intent = Intent(this, OrderSummaryActivity::class.java)
        intent.putExtra("DEAL", currentDeal)
        intent.putExtra("QUANTITY", quantity)
        intent.putExtra("FULFILLMENT_TYPE", fulfillmentType)
        startActivity(intent)
    }
}
