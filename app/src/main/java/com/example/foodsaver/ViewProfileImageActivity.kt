package com.example.foodsaver

import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide

class ViewProfileImageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_view_profile_image)

        val imageUrl = intent.getStringExtra("IMAGE_URL")
        val ivFullImage = findViewById<ImageView>(R.id.iv_full_image)
        val btnClose = findViewById<ImageView>(R.id.btn_close)

        if (!imageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(ivFullImage)
        }

        btnClose.setOnClickListener {
            finish()
        }
    }
}
