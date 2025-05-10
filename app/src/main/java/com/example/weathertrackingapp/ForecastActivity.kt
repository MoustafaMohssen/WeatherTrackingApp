package com.example.weatherapp
import com.example.weathertrackingapp.R
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ForecastActivity : AppCompatActivity() {
    private lateinit var forecastTextView: TextView
    private val apiKey = "https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/31.2435%2C29.9906?unitGroup=us&key=KAX6DTLUWYYJPXWKBRRAXPBCT&contentType=json"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forecast)

        forecastTextView = findViewById(R.id.forecast_text)
        fetchForecast()
    }

    private fun fetchForecast() {
        if (!isConnected()) {
            forecastTextView.text = "No internet connection."
            return
        }

        Thread {
            try {
                val lat = 57.0
                val lon = 116.0
                val url = URL("https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/$lat,$lon?unitGroup=metric&key=$apiKey&include=days&contentType=json")
                val connection = url.openConnection() as HttpURLConnection
                connection.connect()
                val response = connection.inputStream.bufferedReader().readText()

                val json = JSONObject(response)
                val list = json.getJSONArray("days")
                val forecastBuilder = StringBuilder()

                for (i in 0 until 5) {
                    val item = list.getJSONObject(i)
                    val date = item.getString("datetime")
                    val temp = item.getDouble("temp")
                    val desc = item.getString("conditions")
                    forecastBuilder.append("$date: $temp°C, $desc\n")
                }

                runOnUiThread {
                    forecastTextView.text = forecastBuilder.toString()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    forecastTextView.text = "Failed to load forecast."
                }
            }
        }.start()
    }

    private fun isConnected(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork: NetworkInfo? = cm.activeNetworkInfo
        return activeNetwork?.isConnectedOrConnecting == true
    }
}
