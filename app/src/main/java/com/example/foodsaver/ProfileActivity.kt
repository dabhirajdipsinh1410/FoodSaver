package com.example.foodsaver

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private var profileImageUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btn_edit_profile).setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivity(intent)
        }

        findViewById<View>(R.id.btn_help_contact).setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:dabhirajdipsinh1410@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "FoodSaver Support/Help")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.iv_profile).setOnClickListener {
            if (!profileImageUrl.isNullOrEmpty()) {
                val intent = Intent(this, ViewProfileImageActivity::class.java)
                intent.putExtra("IMAGE_URL", profileImageUrl)
                startActivity(intent)
            }
        }

        findViewById<View>(R.id.btn_logout).setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        fetchUserData()
    }

    private fun fetchUserData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val database = FirebaseDatabase.getInstance().getReference("users")
        database.child(userId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val user = snapshot.getValue(User::class.java)
                    user?.let {
                        findViewById<TextView>(R.id.tv_user_name).text = it.fullName ?: "No Name"
                        findViewById<TextView>(R.id.tv_user_email).text = it.email ?: "No Email"
                        findViewById<TextView>(R.id.tv_phone_val).text = it.phone ?: "Not provided"
                        findViewById<TextView>(R.id.tv_dob_val).text = it.dob ?: "Not set"
                        
                        profileImageUrl = it.profileImageUrl
                        val ivProfile = findViewById<ImageView>(R.id.iv_profile)
                        if (!it.profileImageUrl.isNullOrEmpty()) {
                            Glide.with(this@ProfileActivity)
                                .load(it.profileImageUrl)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .into(ivProfile)
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ProfileActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
