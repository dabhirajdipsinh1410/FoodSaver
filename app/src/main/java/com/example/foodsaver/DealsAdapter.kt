package com.example.foodsaver

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class DealsAdapter(private var deals: List<Deal>, private val onItemClick: (Deal) -> Unit) :
    RecyclerView.Adapter<DealsAdapter.DealViewHolder>() {

    class DealViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivDealImage: ImageView = view.findViewById(R.id.iv_deal_image)
        val tvDiscount: TextView = view.findViewById(R.id.tv_discount)
        val tvFoodName: TextView = view.findViewById(R.id.tv_food_name)
        val tvSellerAddress: TextView = view.findViewById(R.id.tv_seller_address)
        val tvDiscountedPrice: TextView = view.findViewById(R.id.tv_discounted_price)
        val tvOriginalPrice: TextView = view.findViewById(R.id.tv_original_price)
        val tvDescription: TextView = view.findViewById(R.id.tv_description)
        val tvQuantity: TextView = view.findViewById(R.id.tv_quantity)
        val tvPickupWindow: TextView = view.findViewById(R.id.tv_pickup_window)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DealViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_deal, parent, false)
        return DealViewHolder(view)
    }

    override fun onBindViewHolder(holder: DealViewHolder, position: Int) {
        val deal = deals[position]
        val context = holder.itemView.context
        val isEco = AppPreferences.isEcoMode(context)

        holder.tvFoodName.text = deal.foodName ?: "No Name"
        holder.tvSellerAddress.text = deal.sellerAddress ?: "No Address"
        holder.tvDescription.text = deal.description ?: ""
        holder.tvDiscountedPrice.text = "₹${deal.discountedPrice ?: "0.00"}"
        holder.tvOriginalPrice.text = "₹${deal.originalPrice ?: "0.00"}"
        holder.tvOriginalPrice.paintFlags = holder.tvOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        holder.tvPickupWindow.text = deal.pickupWindow ?: "N/A"
        holder.tvQuantity.text = "ONLY ${deal.quantity ?: 0} LEFT"

        // Eco Mode: Remove unnecessary things
        if (isEco) {
            holder.ivDealImage.visibility = View.GONE
            holder.tvDescription.visibility = View.GONE
            holder.tvOriginalPrice.visibility = View.GONE
            holder.itemView.findViewById<View>(R.id.divider).visibility = View.GONE
        } else {
            holder.ivDealImage.visibility = View.VISIBLE
            holder.tvDescription.visibility = View.VISIBLE
            holder.tvOriginalPrice.visibility = View.VISIBLE
            holder.itemView.findViewById<View>(R.id.divider).visibility = View.VISIBLE
            
            ImageLoader.loadImage(context, deal.imageUrl, holder.ivDealImage)
        }

        // Calculate discount percentage
        val original = deal.originalPrice?.toDoubleOrNull() ?: 0.0
        val discounted = deal.discountedPrice?.toDoubleOrNull() ?: 0.0
        if (original > 0 && original > discounted) {
            val discountPercent = ((original - discounted) / original * 100).toInt()
            holder.tvDiscount.text = "-$discountPercent%"
            holder.tvDiscount.visibility = View.VISIBLE
        } else {
            holder.tvDiscount.visibility = View.GONE
        }

        ImageLoader.loadImage(holder.itemView.context, deal.imageUrl, holder.ivDealImage)

        holder.itemView.setOnClickListener { onItemClick(deal) }
    }

    override fun getItemCount() = deals.size

    fun updateData(newDeals: List<Deal>) {
        deals = newDeals
        notifyDataSetChanged()
    }
}
