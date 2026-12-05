package com.example.peanut.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.DriverModel
import com.example.peanut.ui.finance.FinanceActivity
import com.example.peanut.ui.settings.SettingsActivity
import com.example.peanut.ui.transport.TransportListActivity
import com.example.peanut.utils.SessionManager
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverDashboardActivity : AppCompatActivity() {

    private lateinit var tvWelcomeName: TextView
    private lateinit var tvVehicleDetails: TextView
    private lateinit var cardDriverJobs: MaterialCardView
    private lateinit var cardDriverPayments: MaterialCardView
    private lateinit var btnSettings: ImageButton

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_dashboard)

        sessionManager = SessionManager(this)

        tvWelcomeName = findViewById(R.id.tvWelcomeName)
        tvVehicleDetails = findViewById(R.id.tvVehicleDetails)
        cardDriverJobs = findViewById(R.id.cardDriverJobs)
        cardDriverPayments = findViewById(R.id.cardDriverPayments)
        btnSettings = findViewById(R.id.btnSettings)

        tvWelcomeName.text = sessionManager.getUserName()

        cardDriverJobs.setOnClickListener { startActivity(Intent(this, TransportListActivity::class.java)) }
        cardDriverPayments.setOnClickListener { startActivity(Intent(this, FinanceActivity::class.java)) }
        btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }

        loadDriverProfile()
    }

    private fun loadDriverProfile() {
        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.driverApi.getDriverDetail(token, sessionManager.getUserId()).enqueue(object : Callback<ApiResponse<DriverModel>> {
            override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val driver = response.body()?.driver
                    if (driver != null) {
                        val vNum = driver.vehicleNumber ?: "Unassigned Vehicle"
                        val vModel = driver.vehicleModel ?: ""
                        val lic = driver.licenseNumber ?: "No License"
                        tvVehicleDetails.text = "License: $lic | Assigned Truck: $vNum $vModel"
                        tvVehicleDetails.visibility = View.VISIBLE
                    }
                }
            }
            override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                // Silently fallback
            }
        })
    }
}
