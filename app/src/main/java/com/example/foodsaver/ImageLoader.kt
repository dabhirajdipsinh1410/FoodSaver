package com.example.foodsaver

import android.content.Context
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

object ImageLoader {
    fun loadImage(context: Context, url: String?, imageView: ImageView, placeholder: Int = android.R.drawable.ic_menu_gallery, circleCrop: Boolean = false) {
        if (url.isNullOrEmpty()) {
            imageView.setImageResource(placeholder)
            return
        }

        val isEco = AppPreferences.isEcoMode(context)
        var request = Glide.with(context)
            .load(url)
            .placeholder(placeholder)

        if (circleCrop) {
            request = request.circleCrop()
        }

        if (isEco) {
            // Eco mode: Efficiency first - lower resolution and prioritize data usage
            request = request
                .override(200, 200) 
                .diskCacheStrategy(DiskCacheStrategy.DATA)
        } else {
            // Visual mode: Experience first - high quality
            request = request
                .diskCacheStrategy(DiskCacheStrategy.ALL)
        }

        request.into(imageView)
    }
}
