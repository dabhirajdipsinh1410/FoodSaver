package com.example.foodsaver

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class OrdersFragment : Fragment() {

    private lateinit var rvOrders: RecyclerView
    private lateinit var tvEmptyOrders: TextView
    private lateinit var orderAdapter: OrderAdapter
    private val ordersList = mutableListOf<OrderItem>()
    private lateinit var database: DatabaseReference

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_orders, container, false)

        rvOrders = view.findViewById(R.id.rv_orders)
        tvEmptyOrders = view.findViewById(R.id.tv_empty_orders)
        
        rvOrders.layoutManager = LinearLayoutManager(context)
        orderAdapter = OrderAdapter(ordersList)
        rvOrders.adapter = orderAdapter

        database = FirebaseDatabase.getInstance().getReference("orders")
        
        fetchOrders()

        return view
    }

    private fun fetchOrders() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            tvEmptyOrders.visibility = View.VISIBLE
            tvEmptyOrders.text = "Please login to see orders"
            return
        }

        // Fetch user role to determine which orders to show
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(userId)
        userRef.child("role").get().addOnSuccessListener { roleSnapshot ->
            val role = roleSnapshot.getValue(String::class.java)
            
            val query = if (role == "Donor") {
                // If user is a Donor (seller), show orders placed with them
                database.orderByChild("sellerId").equalTo(userId)
            } else {
                // If user is a Customer, show orders they placed
                database.orderByChild("userId").equalTo(userId)
            }

            query.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!isAdded) return
                    ordersList.clear()
                    for (orderSnapshot in snapshot.children) {
                        val order = orderSnapshot.getValue(OrderItem::class.java)
                        order?.let { ordersList.add(it) }
                    }
                    
                    ordersList.sortByDescending { it.timestamp }
                    
                    if (ordersList.isEmpty()) {
                        tvEmptyOrders.visibility = View.VISIBLE
                        tvEmptyOrders.text = if (role == "Donor") "No orders received yet" else "No orders found"
                    } else {
                        tvEmptyOrders.visibility = View.GONE
                    }
                    orderAdapter.notifyDataSetChanged()
                }

                override fun onCancelled(error: DatabaseError) {
                    if (isAdded) {
                        Toast.makeText(context, "Failed to load orders: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            })
        }.addOnFailureListener {
            if (isAdded) {
                Toast.makeText(context, "Failed to fetch user role", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
