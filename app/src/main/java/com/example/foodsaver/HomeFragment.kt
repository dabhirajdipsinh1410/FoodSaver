package com.example.foodsaver

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DealsAdapter
    private val dealsDatabase = FirebaseDatabase.getInstance().getReference("Deals")
    private val usersDatabase = FirebaseDatabase.getInstance().getReference("users")
    private val auth = FirebaseAuth.getInstance()

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var tvLocation: TextView
    private lateinit var tvWelcome: TextView
    private var currentUserZipCode: String? = null
    private var allDeals: List<Deal> = emptyList()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            getCurrentLocation()
        } else {
            Toast.makeText(requireContext(), "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvLocation = view.findViewById(R.id.tv_location)
        tvWelcome = view.findViewById(R.id.tv_welcome)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        setupRecyclerView(view)
        
        val isEco = AppPreferences.isEcoMode(requireContext())
        if (isEco) {
            view.findViewById<TextView>(R.id.tv_welcome_subtitle).visibility = View.GONE
        }

        fetchDeals()
        fetchUserData()
        setupClickListeners(view)
    }

    override fun onResume() {
        super.onResume()
        getCurrentLocation()
    }

    private fun fetchUserData() {
        val userId = auth.currentUser?.uid ?: return
        usersDatabase.child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!isAdded) return
                val user = snapshot.getValue(User::class.java)
                currentUserZipCode = user?.zipCode
                user?.fullName?.let { name ->
                    val firstName = name.split(" ").firstOrNull() ?: name
                    tvWelcome.text = getString(R.string.welcome_user_fmt, firstName)
                }

                filterAndDisplayDeals()
            }

            override fun onCancelled(error: DatabaseError) {
                // Ignore or log error
            }
        })
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }

        val cancellationTokenSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            location?.let {
                if (!isAdded) return@addOnSuccessListener
                val geocoder = Geocoder(requireContext(), Locale.getDefault())
                try {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(it.latitude, it.longitude, 1)
                    if (!addresses.isNullOrEmpty()) {
                        val city = addresses[0].locality
                        val country = addresses[0].countryName
                        tvLocation.text = if (city != null) "$city, $country" else country
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun setupRecyclerView(view: View) {
        recyclerView = view.findViewById(R.id.rv_deals)
        adapter = DealsAdapter(emptyList()) { deal ->
            val intent = Intent(requireContext(), DealDetailsActivity::class.java)
            intent.putExtra("DEAL", deal)
            startActivity(intent)
        }
        recyclerView.adapter = adapter
    }

    private fun fetchDeals() {
        dealsDatabase.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!isAdded) return
                val dealsList = mutableListOf<Deal>()
                for (dealSnapshot in snapshot.children) {
                    val deal = dealSnapshot.getValue(Deal::class.java)
                    deal?.let { dealsList.add(it) }
                }
                allDeals = dealsList
                filterAndDisplayDeals()
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Failed to load deals: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun filterAndDisplayDeals() {
        val filteredDeals = if (currentUserZipCode != null) {
            allDeals.filter { it.zipCode == currentUserZipCode }
        } else {
            emptyList()
        }
        adapter.updateData(filteredDeals)
    }

    private fun setupClickListeners(view: View) {
        // Notifications click
        view.findViewById<ImageView>(R.id.iv_notifications).setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
    }
}
