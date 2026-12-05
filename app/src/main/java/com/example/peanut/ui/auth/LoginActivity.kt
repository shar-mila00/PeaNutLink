package com.example.peanut.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.LoginRequest
import com.example.peanut.data.model.User
import com.example.peanut.ui.dashboard.AdminDashboardActivity
import com.example.peanut.ui.dashboard.DriverDashboardActivity
import com.example.peanut.ui.dashboard.FactoryDashboardActivity
import com.example.peanut.ui.dashboard.FarmerDashboardActivity
import com.example.peanut.utils.Constants
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var tvRegister: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        sessionManager = SessionManager(this)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)
        progressBar = findViewById(R.id.progressBar)

        btnLogin.setOnClickListener {
            performLogin()
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isEmpty()) {
            etEmail.error = "Please enter your email"
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Please enter a valid email address"
            etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Please enter your password"
            etPassword.requestFocus()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnLogin.isEnabled = false

        val request = LoginRequest(email = email, password = password)

        RetrofitClient.authApi.login(request).enqueue(object : Callback<ApiResponse<User>> {
            override fun onResponse(
                call: Call<ApiResponse<User>>,
                response: Response<ApiResponse<User>>
            ) {
                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true

                if (response.isSuccessful && response.body()?.success == true) {
                    val body = response.body()!!
                    val token = body.token ?: ""
                    val user = body.user

                    if (user != null && token.isNotEmpty()) {
                        sessionManager.saveAuthToken(token)
                        sessionManager.saveUserDetails(
                            user.id,
                            user.full_name,
                            user.email,
                            user.role,
                            user.phone
                        )
                        Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_SHORT).show()
                        navigateByRole(user.role)
                    } else {
                        Toast.makeText(this@LoginActivity, "Invalid server response", Toast.LENGTH_LONG).show()
                    }
                } else {
                    val msg = response.body()?.message ?: "Login failed. Please check credentials."
                    Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<User>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true
                Toast.makeText(this@LoginActivity, "Connection error: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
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
