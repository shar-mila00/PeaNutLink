package com.example.peanut.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.ui.deliveries.DeliveryListActivity
import com.example.peanut.ui.settings.SettingsActivity
import com.example.peanut.ui.transport.TransportListActivity
import com.example.peanut.utils.SessionManager
import com.google.android.material.card.MaterialCardView

class FactoryDashboardActivity : AppCompatActivity() {

    private lateinit var tvWelcomeName: TextView
    private lateinit var cardFactoryDeliveries: MaterialCardView
    private lateinit var cardFactoryQuality: MaterialCardView
    private lateinit var cardFactoryTransport: MaterialCardView
    private lateinit var btnSettings: ImageButton

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_factory_dashboard)

        sessionManager = SessionManager(this)

        tvWelcomeName = findViewById(R.id.tvWelcomeName)
        cardFactoryDeliveries = findViewById(R.id.cardFactoryDeliveries)
        cardFactoryQuality = findViewById(R.id.cardFactoryQuality)
        cardFactoryTransport = findViewById(R.id.cardFactoryTransport)
        btnSettings = findViewById(R.id.btnSettings)

        tvWelcomeName.text = sessionManager.getUserName()

        cardFactoryDeliveries.setOnClickListener { startActivity(Intent(this, DeliveryListActivity::class.java)) }
        cardFactoryQuality.setOnClickListener { startActivity(Intent(this, DeliveryListActivity::class.java)) }
        cardFactoryTransport.setOnClickListener { startActivity(Intent(this, TransportListActivity::class.java)) }
        btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
    }
}
