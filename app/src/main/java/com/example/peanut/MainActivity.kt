package com.example.peanut

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.ui.auth.LoginActivity
import com.example.peanut.ui.dashboard.AdminDashboardActivity
import com.example.peanut.ui.dashboard.DriverDashboardActivity
import com.example.peanut.ui.dashboard.FactoryDashboardActivity
import com.example.peanut.ui.dashboard.FarmerDashboardActivity
import com.example.peanut.utils.Constants
import com.example.peanut.utils.SessionManager

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionManager = SessionManager(this)

        if (sessionManager.isLoggedIn()) {
            navigateByRole(sessionManager.getUserRole())
        } else {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun navigateByRole(role: String) {
        val targetIntent = when (role) {
            Constants.ROLE_ADMIN -> Intent(this, AdminDashboardActivity::class.java)
            Constants.ROLE_FARMER -> Intent(this, FarmerDashboardActivity::class.java)
            Constants.ROLE_FACTORY -> Intent(this, FactoryDashboardActivity::class.java)
            Constants.ROLE_DRIVER -> Intent(this, DriverDashboardActivity::class.java)
            else -> Intent(this, LoginActivity::class.java)
        }
        startActivity(targetIntent)
        finish()
    }
}
