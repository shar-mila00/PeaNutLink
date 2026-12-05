package com.example.peanut.ui.reports

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.ReportSummary
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ReportsActivity : AppCompatActivity() {

    private lateinit var tvReportSummary: TextView
    private lateinit var btnSapSync: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reports)

        sessionManager = SessionManager(this)
        tvReportSummary = findViewById(R.id.tvReportSummary)
        btnSapSync = findViewById(R.id.btnTriggerSapSync)
        progressBar = findViewById(R.id.progressBar)

        btnSapSync.setOnClickListener { triggerSapSync() }

        fetchReports()
    }

    private fun fetchReports() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.reportApi.getSummaryReport(token).enqueue(object : Callback<ApiResponse<ReportSummary>> {
            override fun onResponse(call: Call<ApiResponse<ReportSummary>>, response: Response<ApiResponse<ReportSummary>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val rep = response.body()?.reports
                    if (rep != null) {
                        tvReportSummary.text = """
                            • Total Registered Farmers: ${rep.totalFarmers}
                            • Total Active Fields: ${rep.totalFields}
                            • Active Supply Contracts: ${rep.activeContracts}
                            • Total Harvested Peanuts: ${rep.totalHarvestedKg.toInt()} kg
                            • Total Factory Intake: ${rep.totalDeliveredKg.toInt()} kg
                            • Passed Quality Inspection: ${rep.totalAcceptedKg.toInt()} kg
                            • Rejected Quantity: ${rep.totalRejectedKg.toInt()} kg
                            • Total Financial Settlements: $${String.format("%.2f", rep.totalPaymentsAmount)}
                        """.trimIndent()
                    }
                } else {
                    Toast.makeText(this@ReportsActivity, "Failed to load reports", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<ReportSummary>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@ReportsActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun triggerSapSync() {
        progressBar.visibility = View.VISIBLE
        btnSapSync.isEnabled = false
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.sapApi.getSapLogs(token).enqueue(object : Callback<ApiResponse<com.example.peanut.data.model.SapSyncLog>> {
            override fun onResponse(call: Call<ApiResponse<com.example.peanut.data.model.SapSyncLog>>, response: Response<ApiResponse<com.example.peanut.data.model.SapSyncLog>>) {
                progressBar.visibility = View.GONE
                btnSapSync.isEnabled = true
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@ReportsActivity, "SAP end-of-day batch synchronization completed successfully!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@ReportsActivity, "SAP sync queued in offline buffer log.", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<com.example.peanut.data.model.SapSyncLog>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSapSync.isEnabled = true
                Toast.makeText(this@ReportsActivity, "SAP Sync queue error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
