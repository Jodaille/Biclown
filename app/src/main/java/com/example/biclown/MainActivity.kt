package com.example.biclown

import android.Manifest
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var txtTime: TextView
    private lateinit var txtGps: TextView

    private lateinit var txtSpeed: TextView


    private lateinit var txtStartTime: TextView
    private lateinit var txtDuration: TextView

    private lateinit var btnStart: Button
    private var originalTint: ColorStateList? = null
    private lateinit var btnStop: Button

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    private var recording = false

    private val intervalMs = 1000L // 5 secondes

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences("biclown_prefs", MODE_PRIVATE)

        txtTime = findViewById(R.id.txtTime)
        txtGps = findViewById(R.id.txtGps)
        txtSpeed = findViewById(R.id.txtSpeed)
        txtStartTime = findViewById(R.id.txtStartTime)
        txtDuration = findViewById(R.id.txtDuration)

        btnStart = findViewById(R.id.btnStart)

        btnStop = findViewById(R.id.btnStop)

        updateUi()

        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)

        updateClock()

        requestPermissions()

        locationCallback = object : LocationCallback() {

            override fun onLocationResult(locationResult: LocationResult) {

                val location = locationResult.lastLocation

                if (location != null) {

                    val latitude = location.latitude
                    val longitude = location.longitude
                    val speedMs = location.speed
                    var speedKmh = speedMs * 3.6
                    if (speedKmh < 2) {
                        speedKmh = 0.0
                    }
                    val text =
                        "GPS : $latitude , $longitude\n"

                    txtGps.text = text
                    txtSpeed.text = "%.1f km/h".format(
                        Locale.getDefault(),
                        speedKmh
                    )

//                    Log.d("GPS", text)

                    val line =
                        "${System.currentTimeMillis()},$latitude,$longitude,$speedKmh\n"

                    val file =
                        File(getExternalFilesDir(null), "gps_log.csv")

                    file.appendText(line)

//                    Log.d("GPS", "CSV écrit : ${file.absolutePath}")
                }
            }
        }

        btnStart.setOnClickListener {
            startRecording()
        }

        btnStop.setOnClickListener {
            stopRecording()
        }

    }

    private fun updateClock() {

        val thread = object : Thread() {

            override fun run() {

                while (true) {

                    runOnUiThread {

                        val sdf = SimpleDateFormat(
                            "HH:mm:ss",
                            Locale.getDefault()
                        )

                        txtTime.text = sdf.format(Date())
                    }

                    sleep(1000)
                }
            }
        }

        thread.start()
    }

    private fun startRecording() {

        if (recording) return

        recording = true

        updateUi()

        val timestampStart = System.currentTimeMillis()
        prefs.edit()
            .putLong("start_timestamp", timestampStart)
            .apply()

        val sdf = SimpleDateFormat(
            "HH:mm:ss",
            Locale.getDefault()
        )

        val startText = sdf.format(Date(timestampStart))

        txtStartTime.text = "Début : $startText"

        Log.d("GPS", "START")

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            intervalMs
        ).build()

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun stopRecording() {

        recording = false
        updateUi()

        // calcul durée entre START et STOP
        val stopTimestamp = System.currentTimeMillis()
        val startTimestamp =
            prefs.getLong("start_timestamp", 0)
        val durationMs =
            stopTimestamp - startTimestamp
        val seconds = durationMs / 1000
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        val formatted = String.format(
            Locale.getDefault(),
            "%02d:%02d:%02d",
            hours,
            minutes,
            secs
        )

        txtDuration.text = "Durée : $formatted"

        Log.d("GPS", "STOP")

        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun updateUi() {

        if (recording) {

            btnStart.text = "REC"

            btnStart.setBackgroundColor(
                getColor(android.R.color.holo_red_dark)
            )

            btnStart.isEnabled = false

            btnStop.isEnabled = true

        } else {

            btnStart.text = "START"

            btnStart.setBackgroundColor(
                getColor(android.R.color.holo_green_dark)
            )

            btnStart.isEnabled = true

            btnStop.isEnabled = false
        }
    }
    private fun requestPermissions() {

        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
            1
        )
    }
}

