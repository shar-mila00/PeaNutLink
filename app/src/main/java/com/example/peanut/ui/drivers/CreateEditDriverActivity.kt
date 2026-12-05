package com.example.peanut.ui.drivers

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.DriverCreateRequest
import com.example.peanut.data.model.DriverModel
import com.example.peanut.data.model.DriverUpdateRequest
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CreateEditDriverActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var etLicense: EditText
    private lateinit var etVehicleNumber: EditText
    private lateinit var etNotes: EditText
    private lateinit var btnSave: MaterialButton
    private lateinit var progressBar: ProgressBar

    private lateinit var sessionManager: SessionManager
    private var driverId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_edit_driver)

        sessionManager = SessionManager(this)

        tvTitle = findViewById(R.id.tvTitle)
        etFullName = findViewById(R.id.etDriverFullName)
        etEmail = findViewById(R.id.etDriverEmail)
        etPhone = findViewById(R.id.etDriverPhone)
        etLicense = findViewById(R.id.etDriverLicense)
        etVehicleNumber = findViewById(R.id.etVehicleNumber)
        etNotes = findViewById(R.id.etDriverNotes)
        btnSave = findViewById(R.id.btnSaveDriver)
        progressBar = findViewById(R.id.progressBar)

        driverId = intent.getIntExtra("DRIVER_ID", 0)
        if (driverId > 0) {
            tvTitle.text = "Edit Driver Profile"
            etFullName.setText(intent.getStringExtra("DRIVER_NAME"))
            etEmail.setText(intent.getStringExtra("DRIVER_EMAIL"))
            etEmail.isEnabled = false // Email cannot be changed
            etPhone.setText(intent.getStringExtra("DRIVER_PHONE"))
            etLicense.setText(intent.getStringExtra("DRIVER_LICENSE"))
            etVehicleNumber.setText(intent.getStringExtra("VEHICLE_NUMBER"))
            etNotes.setText(intent.getStringExtra("DRIVER_NOTES"))
            btnSave.text = "Update Driver"
        }

        btnSave.setOnClickListener { saveDriver() }
    }

    private fun saveDriver() {
        val name = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val license = etLicense.text.toString().trim()
        val notes = etNotes.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || license.isEmpty()) {
            Toast.makeText(this, "Please enter full name, email and license number", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSave.isEnabled = false
        val token = "Bearer " + sessionManager.fetchAuthToken()

        if (driverId > 0) {
            val updateReq = DriverUpdateRequest(
                id = driverId,
                fullName = name,
                phone = if (phone.isEmpty()) null else phone,
                licenseNumber = license,
                status = intent.getStringExtra("DRIVER_STATUS") ?: "active",
                notes = if (notes.isEmpty()) null else notes
            )
            RetrofitClient.driverApi.updateDriver(token, updateReq).enqueue(object : Callback<ApiResponse<DriverModel>> {
                override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@CreateEditDriverActivity, "Driver updated!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@CreateEditDriverActivity, "Failed to update driver", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    Toast.makeText(this@CreateEditDriverActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        } else {
            val createReq = DriverCreateRequest(
                fullName = name,
                email = email,
                password = "Password123",
                phone = if (phone.isEmpty()) null else phone,
                licenseNumber = license,
                notes = if (notes.isEmpty()) null else notes
            )
            RetrofitClient.driverApi.createDriver(token, createReq).enqueue(object : Callback<ApiResponse<DriverModel>> {
                override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@CreateEditDriverActivity, "Driver created successfully!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        val msg = response.body()?.message ?: "Failed to create driver"
                        Toast.makeText(this@CreateEditDriverActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    btnSave.isEnabled = true
                    Toast.makeText(this@CreateEditDriverActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}
