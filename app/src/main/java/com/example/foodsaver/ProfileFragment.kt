package com.example.foodsaver

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.switchmaterial.SwitchMaterial
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage

class ProfileFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private var profileImageUrl: String? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            uploadImage(it)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // Handle Eco Mode Switch
        val switchEcoMode = view.findViewById<SwitchMaterial>(R.id.switch_eco_mode)
        val tvModeTitle = view.findViewById<TextView>(R.id.tv_mode_title)
        val tvModeDesc = view.findViewById<TextView>(R.id.tv_mode_desc)

        val isEco = AppPreferences.isEcoMode(requireContext())
        switchEcoMode.isChecked = isEco
        updateModeText(isEco, tvModeTitle, tvModeDesc)

        switchEcoMode.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setEcoMode(requireContext(), isChecked)
            updateModeText(isChecked, tvModeTitle, tvModeDesc)
            val message = if (isChecked) "Eco Mode Activated (Efficiency First)" else "Visual Mode Activated (Experience First)"
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            
            // Recreate activity to apply changes across all fragments/views
            requireActivity().recreate()
        }

        view.findViewById<View>(R.id.btn_edit_profile).setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            startActivity(intent)
        }

        view.findViewById<View>(R.id.btn_help_contact).setOnClickListener {
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:dabhirajdipsinh1410@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "FoodSaver Support/Help")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "No email app found", Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<View>(R.id.iv_profile).setOnClickListener {
            pickImage.launch("image/*")
        }

        view.findViewById<View>(R.id.iv_profile).setOnLongClickListener {
            if (!profileImageUrl.isNullOrEmpty()) {
                val intent = Intent(requireContext(), ViewProfileImageActivity::class.java)
                intent.putExtra("IMAGE_URL", profileImageUrl)
                startActivity(intent)
            } else {
                Toast.makeText(requireContext(), "No profile photo to preview", Toast.LENGTH_SHORT).show()
            }
            true
        }

        view.findViewById<View>(R.id.btn_logout).setOnClickListener {
            auth.signOut()
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }

        fetchUserData(view)
    }

    private fun updateModeText(isEco: Boolean, title: TextView, desc: TextView) {
        if (isEco) {
            title.text = getString(R.string.eco_mode)
            desc.text = getString(R.string.eco_mode_desc)
        } else {
            title.text = getString(R.string.visual_mode)
            desc.text = getString(R.string.visual_mode_desc)
        }
    }

    private fun fetchUserData(view: View) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val database = FirebaseDatabase.getInstance().getReference("users")
        database.child(userId).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!isAdded) return
                if (snapshot.exists()) {
                    val user = snapshot.getValue(User::class.java)
                    user?.let {
                        view.findViewById<TextView>(R.id.tv_user_name).text = it.fullName ?: "No Name"
                        view.findViewById<TextView>(R.id.tv_user_email).text = it.email ?: "No Email"
                        view.findViewById<TextView>(R.id.tv_phone_val).text = it.phone ?: "Not provided"
                        view.findViewById<TextView>(R.id.tv_dob_val).text = it.dob ?: "Not set"
                        
                        profileImageUrl = it.profileImageUrl
                        val ivProfile = view.findViewById<ImageView>(R.id.iv_profile)
                        val isEco = AppPreferences.isEcoMode(requireContext())
                        
                        if (isEco) {
                            ivProfile.visibility = View.GONE
                            view.findViewById<View>(R.id.profile_image_container).visibility = View.GONE
                            // Also hide small icons for efficiency
                            view.findViewById<View>(R.id.iv_phone_icon).visibility = View.GONE
                            view.findViewById<View>(R.id.iv_dob_icon).visibility = View.GONE
                            view.findViewById<View>(R.id.iv_edit_icon).visibility = View.GONE
                            view.findViewById<View>(R.id.iv_help_icon).visibility = View.GONE
                        } else {
                            ivProfile.visibility = View.VISIBLE
                            view.findViewById<View>(R.id.profile_image_container).visibility = View.VISIBLE
                            view.findViewById<View>(R.id.iv_phone_icon).visibility = View.VISIBLE
                            view.findViewById<View>(R.id.iv_dob_icon).visibility = View.VISIBLE
                            view.findViewById<View>(R.id.iv_edit_icon).visibility = View.VISIBLE
                            view.findViewById<View>(R.id.iv_help_icon).visibility = View.VISIBLE
                            ImageLoader.loadImage(requireContext(), it.profileImageUrl, ivProfile, circleCrop = true)
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun uploadImage(uri: Uri) {
        val userId = auth.currentUser?.uid ?: return
        val storageRef = FirebaseStorage.getInstance().getReference("profile_images/$userId.jpg")
        
        Toast.makeText(requireContext(), "Uploading photo...", Toast.LENGTH_SHORT).show()

        storageRef.putFile(uri)
            .addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    updateProfileImageUrl(downloadUri.toString())
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to upload image", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateProfileImageUrl(url: String) {
        val userId = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance().getReference("users").child(userId)
        database.child("profileImageUrl").setValue(url)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to update profile", Toast.LENGTH_SHORT).show()
            }
    }
}
