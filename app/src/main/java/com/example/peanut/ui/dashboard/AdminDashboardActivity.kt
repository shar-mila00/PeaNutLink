package com.example.peanut.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.ReportSummary
import com.example.peanut.ui.contracts.ContractListActivity
import com.example.peanut.ui.deliveries.DeliveryListActivity
import com.example.peanut.ui.drivers.DriverListActivity
import com.example.peanut.ui.fields.FieldListActivity
import com.example.peanut.ui.finance.FinanceActivity
import com.example.peanut.ui.reports.ReportsActivity
import com.example.peanut.ui.settings.SettingsActivity
import com.example.peanut.ui.transport.TransportListActivity
import com.example.peanut.utils.SessionManager
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var tvWelcomeName: TextView
    private lateinit var tvStatFarmers: TextView
    private lateinit var tvStatFields: TextView
    private lateinit var tvStatDelivered: TextView
    private lateinit var tvStatAccepted: TextView

    private lateinit var cardContracts: MaterialCardView
    private lateinit var cardFields: MaterialCardView
    private lateinit var cardTransport: MaterialCardView
    private lateinit var cardDrivers: MaterialCardView
    private lateinit var cardDeliveries: MaterialCardView
    private lateinit var cardFinance: MaterialCardView
    private lateinit var cardReports: MaterialCardView
    private lateinit var btnSettings: ImageButton

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        sessionManager = SessionManager(this)

        tvWelcomeName = findViewById(R.id.tvWelcomeName)
        tvStatFarmers = findViewById(R.id.tvStatFarmers)
        tvStatFields = findViewById(R.id.tvStatFields)
        tvStatDelivered = findViewById(R.id.tvStatDelivered)
        tvStatAccepted = findViewById(R.id.tvStatAccepted)

        cardContracts = findViewById(R.id.cardContracts)
        cardFields = findViewById(R.id.cardFields)
        cardTransport = findViewById(R.id.cardTransport)
        cardDrivers = findViewById(R.id.cardDrivers)
        cardDeliveries = findViewById(R.id.cardDeliveries)
        cardFinance = findViewById(R.id.cardFinance)
        cardReports = findViewById(R.id.cardReports)
        btnSettings = findViewById(R.id.btnSettings)

        tvWelcomeName.text = "Admin: ${sessionManager.getUserName()}"

        cardContracts.setOnClickListener { startActivity(Intent(this, ContractListActivity::class.java)) }
        cardFields.setOnClickListener { startActivity(Intent(this, FieldListActivity::class.java)) }
        cardTransport.setOnClickListener { startActivity(Intent(this, TransportListActivity::class.java)) }
        cardDrivers.setOnClickListener { startActivity(Intent(this, DriverListActivity::class.java)) }
        cardDeliveries.setOnClickListener { startActivity(Intent(this, DeliveryListActivity::class.java)) }
        cardFinance.setOnClickListener { startActivity(Intent(this, FinanceActivity::class.java)) }
        cardReports.setOnClickListener { startActivity(Intent(this, ReportsActivity::class.java)) }
        btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }

        loadDashboardStats()
    }

    private fun loadDashboardStats() {
        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.reportApi.getSummaryReport(token).enqueue(object : Callback<ApiResponse<ReportSummary>> {
            override fun onResponse(call: Call<ApiResponse<ReportSummary>>, response: Response<ApiResponse<ReportSummary>>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val rep = response.body()?.reports
                    if (rep != null) {
                        tvStatFarmers.text = rep.totalFarmers.toString()
                        tvStatFields.text = rep.totalFields.toString()
                        tvStatDelivered.text = "${rep.totalDeliveredKg.toInt()} kg"
                        tvStatAccepted.text = "${rep.totalAcceptedKg.toInt()} kg"
                    }
                }
            }

            override fun onFailure(call: Call<ApiResponse<ReportSummary>>, t: Throwable) {
                // Silently handle offline/error fallback
            }
        })
    }
}
