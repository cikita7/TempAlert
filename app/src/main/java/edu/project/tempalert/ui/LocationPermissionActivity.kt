package edu.project.tempalert.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import edu.project.tempalert.R
import edu.project.tempalert.utils.LocationUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationPermissionActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var isLocationUpdateRequested = false

    private lateinit var currentTimeTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val updateTimeRunnable = object : Runnable {
        override fun run() {
            updateCurrentTime()
            handler.postDelayed(this, 1000) // Update setiap 1 detik
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            when {
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                    Log.d("LocationPermissionActivity", "Izin lokasi akurat diberikan.")
                    requestLocationUpdateAndProceed(isAccurate = true)
                }
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                    Log.d("LocationPermissionActivity", "Izin lokasi perkiraan diberikan.")
                    requestLocationUpdateAndProceed(isAccurate = false)
                }
                else -> {
                    Toast.makeText(this, "Izin lokasi ditolak. Menggunakan lokasi default.", Toast.LENGTH_SHORT).show()
                    proceedToMainActivity()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location_permission)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        currentTimeTextView = findViewById(R.id.current_time)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    Log.d("LocationPermissionActivity", "Lokasi diterima: Lat=${location.latitude}, Lon=${location.longitude}")
                    LocationUtils.saveLocation(this@LocationPermissionActivity, location.latitude, location.longitude)
                    stopLocationUpdates()
                    proceedToMainActivity()
                }
            }
        }

        if (hasLocationPermission()) {
            proceedToMainActivity()
            return
        }

        findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_allow_location).setOnClickListener {
            checkLocationPermission()
        }

        startUpdatingTime()
    }

    private fun hasLocationPermission(): Boolean {
        return (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }

    private fun checkLocationPermission() {
        val fineLocationPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseLocationPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        when {
            fineLocationPermission -> {
                requestLocationUpdateAndProceed(isAccurate = true)
            }
            coarseLocationPermission -> {
                requestLocationUpdateAndProceed(isAccurate = false)
            }
            else -> {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun requestLocationUpdateAndProceed(isAccurate: Boolean) {
        if (!hasLocationPermission()) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                Log.d("LocationPermissionActivity", "Lokasi terakhir didapat: Lat=${location.latitude}, Lon=${location.longitude}")
                LocationUtils.saveLocation(this, location.latitude, location.longitude)
                proceedToMainActivity()
            } else {
                Log.d("LocationPermissionActivity", "Lokasi terakhir tidak tersedia. Meminta pembaruan lokasi...")
                startLocationUpdates(isAccurate)
            }
        }.addOnFailureListener { exception ->
            Log.e("LocationPermissionActivity", "Gagal mendapatkan lokasi terakhir: ${exception.message}")
            startLocationUpdates(isAccurate)
        }
    }

    private fun startLocationUpdates(isAccurate: Boolean) {
        if (!isLocationUpdateRequested) {
            val priority = if (isAccurate) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
            val locationRequest = LocationRequest.Builder(priority, 1000)
                .setMinUpdateIntervalMillis(500)
                .setMaxUpdateDelayMillis(1000)
                .build()

            if (hasLocationPermission()) {
                isLocationUpdateRequested = true
                fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
                Toast.makeText(this, "Mencari lokasi...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun stopLocationUpdates() {
        if (isLocationUpdateRequested) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            isLocationUpdateRequested = false
        }
    }

    private fun startUpdatingTime() {
        handler.post(updateTimeRunnable)
    }

    private fun stopUpdatingTime() {
        handler.removeCallbacks(updateTimeRunnable)
    }

    private fun updateCurrentTime() {
        val sdf = SimpleDateFormat("d/M/yyyy, HH.mm.ss", Locale.getDefault())
        val currentTime = sdf.format(Date())
        currentTimeTextView.text = currentTime
    }

    private fun proceedToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        startUpdatingTime()
    }

    override fun onPause() {
        super.onPause()
        stopUpdatingTime()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
        stopUpdatingTime()
    }
}