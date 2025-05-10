package com.example.weatherapp
import com.example.weathertrackingapp.R
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var locationManager: LocationManager
    private lateinit var weatherTextView: TextView
    private lateinit var errorTextView: TextView
    private val apiKey = "https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/31.2435%2C29.9906?unitGroup=us&key=KAX6DTLUWYYJPXWKBRRAXPBCT&contentType=json"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        weatherTextView = findViewById(R.id.weather_text)
        errorTextView = findViewById(R.id.error_text)

        findViewById<Button>(R.id.refresh_button).setOnClickListener {
            requestLocation()
        }

        findViewById<Button>(R.id.forecast_button).setOnClickListener {
            val intent = Intent(this, ForecastActivity::class.java)
            startActivity(intent)
        }

        requestLocation()
    }

    private fun requestLocation() {
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }

        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val latitude = location.latitude
                val longitude = location.longitude
                getWeather(latitude, longitude)
                locationManager.removeUpdates(this)
            }
        }

        locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, locationListener, Looper.getMainLooper())
    }

    private fun isConnected(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork: NetworkInfo? = cm.activeNetworkInfo
        return activeNetwork?.isConnectedOrConnecting == true
    }

    private fun getWeather(lat: Double, lon: Double) {
        if (!isConnected()) {
            showOfflineDataOrError()
            return
        }

        Thread {
            try {
                val url = URL("https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/$lat,$lon?unitGroup=metric&key=$apiKey&include=current&contentType=json")
                val connection = url.openConnection() as HttpURLConnection
                connection.connect()
                val response = connection.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val current = json.getJSONObject("currentConditions")
                val temp = current.getDouble("temp")
                val desc = current.getString("conditions")

                val displayText = "Temp: $temp°C\nDescription: $desc"
                saveToCache(displayText)

                runOnUiThread {
                    weatherTextView.text = displayText
                    errorTextView.visibility = View.GONE
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    showOfflineDataOrError()
                }
            }
        }.start()
    }

    private fun saveToCache(data: String) {
        val prefs = getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
        prefs.edit().putString("current_weather", data).apply()
    }

    private fun showOfflineDataOrError() {
        val cached = getSharedPreferences("weather_cache", Context.MODE_PRIVATE).getString("current_weather", null)
        if (cached != null) {
            weatherTextView.text = cached
            errorTextView.visibility = View.VISIBLE
            errorTextView.text = "No internet. Showing cached data."
        } else {
            weatherTextView.text = ""
            errorTextView.visibility = View.VISIBLE
            errorTextView.text = "No internet and no cached data available."
        }
    }
}