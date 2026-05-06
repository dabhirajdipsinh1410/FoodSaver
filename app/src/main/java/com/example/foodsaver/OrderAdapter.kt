package com.example.foodsaver

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale

class OrderAdapter(private val orders: List<OrderItem>) :
    RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivOrderImage: ImageView = view.findViewById(R.id.iv_order_image)
        val tvOrderFoodName: TextView = view.findViewById(R.id.tv_order_food_name)
        val tvOrderStatus: TextView = view.findViewById(R.id.tv_order_status)
        val tvOrderBakery: TextView = view.findViewById(R.id.tv_order_bakery)
        val tvOrderDetails: TextView = view.findViewById(R.id.tv_order_details)
        val tvOrderTime: TextView = view.findViewById(R.id.tv_order_time)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]
        holder.tvOrderFoodName.text = order.foodName
        holder.tvOrderStatus.text = order.status
        holder.tvOrderBakery.text = order.bakeryName
        holder.tvOrderDetails.text = String.format(
            Locale.getDefault(),
            "Qty: %d • ₹%.2f",
            order.quantity,
            order.totalPrice
        )
        holder.tvOrderTime.text = order.pickupWindow

        Glide.with(holder.itemView.context)
            .load(order.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .into(holder.ivOrderImage)

        holder.itemView.setOnClickListener {
            val intent = android.content.Intent(holder.itemView.context, OrderDetailActivity::class.java)
            intent.putExtra("ORDER_ITEM", order)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = orders.size
}
