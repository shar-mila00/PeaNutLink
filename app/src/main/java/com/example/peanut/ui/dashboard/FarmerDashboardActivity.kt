package com.example.peanut.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.FarmerSummary
import com.example.peanut.ui.contracts.ContractListActivity
import com.example.peanut.ui.fields.FieldListActivity
import com.example.peanut.ui.finance.FinanceActivity
import com.example.peanut.ui.harvest.HarvestListActivity
import com.example.peanut.ui.settings.SettingsActivity
import com.example.peanut.utils.SessionManager
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FarmerDashboardActivity : AppCompatActivity() {

    private lateinit var tvWelcomeName: TextView
    private lateinit var tvMyFieldsCount: TextView
    private lateinit var tvMyContractsCount: TextView
    private lateinit var tvMyDeliveredKg: TextView
    private lateinit var tvMyTotalPaid: TextView

    private lateinit var cardFarmerFields: MaterialCardView
    private lateinit var cardFarmerContracts: MaterialCardView
    private lateinit var cardFarmerHarvest: MaterialCardView
    private lateinit var cardFarmerFinance: MaterialCardView
    private lateinit var btnSettings: ImageButton

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_farmer_dashboard)

        sessionManager = SessionManager(this)

        tvWelcomeName = findViewById(R.id.tvWelcomeName)
        tvMyFieldsCount = findViewById(R.id.tvMyFieldsCount)
        tvMyContractsCount = findViewById(R.id.tvMyContractsCount)
        tvMyDeliveredKg = findViewById(R.id.tvMyDeliveredKg)
        tvMyTotalPaid = findViewById(R.id.tvMyTotalPaid)

        cardFarmerFields = findViewById(R.id.cardFarmerFields)
        cardFarmerContracts = findViewById(R.id.cardFarmerContracts)
        cardFarmerHarvest = findViewById(R.id.cardFarmerHarvest)
        cardFarmerFinance = findViewById(R.id.cardFarmerFinance)
        btnSettings = findViewById(R.id.btnSettings)

        tvWelcomeName.text = sessionManager.getUserName()

        cardFarmerFields.setOnClickListener { startActivity(Intent(this, FieldListActivity::class.java)) }
        cardFarmerContracts.setOnClickListener { startActivity(Intent(this, ContractListActivity::class.java)) }
        cardFarmerHarvest.setOnClickListener { startActivity(Intent(this, HarvestListActivity::class.java)) }
        cardFarmerFinance.setOnClickListener { startActivity(Intent(this, FinanceActivity::class.java)) }
        btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }

        loadFarmerSummary()
    }

    private fun loadFarmerSummary() {
        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.farmerApi.getFarmerSummary(token).enqueue(object : Callback<ApiResponse<FarmerSummary>> {
            override fun onResponse(call: Call<ApiResponse<FarmerSummary>>, response: Response<ApiResponse<FarmerSummary>>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val sum = response.body()?.summary
                    if (sum != null) {
                        tvMyFieldsCount.text = sum.totalFields.toString()
                        tvMyContractsCount.text = sum.activeContracts.toString()
                        tvMyDeliveredKg.text = "${sum.totalDeliveredKg.toInt()} kg"
                        tvMyTotalPaid.text = "$${String.format("%.2f", sum.totalPaid)}"
                    }
                }
            }

            override fun onFailure(call: Call<ApiResponse<FarmerSummary>>, t: Throwable) {
                // Silently handle fallback
            }
        })
    }
}
