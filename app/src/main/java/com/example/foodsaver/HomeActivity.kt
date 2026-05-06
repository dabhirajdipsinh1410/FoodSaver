package com.example.foodsaver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HomeActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private var ordersListener: ValueEventListener? = null
    private val lastKnownStatuses = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        bottomNavigation = findViewById(R.id.bottom_navigation)

        // Handle window insets for edge-to-edge
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bottom_navigation)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }
        
        // Set default fragment
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_orders -> {
                    loadFragment(OrdersFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }

        startOrderStatusListener()
        requestNotificationPermission()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun startOrderStatusListener() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ordersRef = FirebaseDatabase.getInstance().getReference("orders")
        
        ordersListener = ordersRef.orderByChild("userId").equalTo(userId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (orderSnapshot in snapshot.children) {
                        val orderId = orderSnapshot.child("orderId").getValue(String::class.java) ?: continue
                        val status = orderSnapshot.child("status").getValue(String::class.java) ?: "Pending"
                        val foodName = orderSnapshot.child("foodName").getValue(String::class.java) ?: "Order"

                        val oldStatus = lastKnownStatuses[orderId]
                        if (oldStatus != null && oldStatus != status) {
                            // Status changed! Create a notification
                            createNotification(userId, foodName, status)
                            showLocalNotification("Order Status Updated", "Your order for $foodName is now $status")
                        }
                        lastKnownStatuses[orderId] = status
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun createNotification(userId: String, foodName: String, status: String) {
        val notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(userId)
        val notifId = notifRef.push().key ?: return
        
        val notification = Notification(
            notificationId = notifId,
            userId = userId,
            title = "Order Status Updated",
            message = "Your order for $foodName is now $status",
            timestamp = System.currentTimeMillis(),
            type = "status"
        )
        
        notifRef.child(notifId).setValue(notification)
    }

    private fun showLocalNotification(title: String, message: String) {
        val channelId = "order_notifications"
        val notificationId = System.currentTimeMillis().toInt()

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Order Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        notificationManager.notify(notificationId, builder.build())
    }

    override fun onDestroy() {
        super.onDestroy()
        ordersListener?.let {
            FirebaseDatabase.getInstance().getReference("orders").removeEventListener(it)
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    fun navigateToProfile() {
        bottomNavigation.selectedItemId = R.id.nav_profile
    }
}
