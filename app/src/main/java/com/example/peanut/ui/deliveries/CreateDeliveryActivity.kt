package com.example.peanut.ui.deliveries

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.DeliveryModel
import com.example.peanut.data.model.DeliveryRequest
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CreateDeliveryActivity : AppCompatActivity() {

    private lateinit var etTransportRequestId: EditText
    private lateinit var etGrossWeight: EditText
    private lateinit var etTareWeight: EditText
    private lateinit var tvNetWeightCalc: TextView
    private lateinit var etNotes: EditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var progressBar: ProgressBar

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_delivery)

        sessionManager = SessionManager(this)

        etTransportRequestId = findViewById(R.id.etTransportRequestId)
        etGrossWeight = findViewById(R.id.etGrossWeight)
        etTareWeight = findViewById(R.id.etTareWeight)
        tvNetWeightCalc = findViewById(R.id.tvNetWeightCalc)
        etNotes = findViewById(R.id.etDeliveryNotes)
        btnSubmit = findViewById(R.id.btnSubmitDelivery)
        progressBar = findViewById(R.id.progressBar)

        val transportIdExtra = intent.getIntExtra("TRANSPORT_ID", 0)
        if (transportIdExtra > 0) {
            etTransportRequestId.setText(transportIdExtra.toString())
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                calculateNet()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        etGrossWeight.addTextChangedListener(watcher)
        etTareWeight.addTextChangedListener(watcher)

        btnSubmit.setOnClickListener {
            submitDelivery()
        }
    }

    private fun calculateNet() {
        val gross = etGrossWeight.text.toString().toDoubleOrNull() ?: 0.0
        val tare = etTareWeight.text.toString().toDoubleOrNull() ?: 0.0
        val net = (gross - tare).coerceAtLeast(0.0)
        tvNetWeightCalc.text = "Calculated Net Weight: ${String.format("%.1f", net)} kg"
    }

    private fun submitDelivery() {
        val transportId = etTransportRequestId.text.toString().toIntOrNull() ?: 0
        val gross = etGrossWeight.text.toString().toDoubleOrNull() ?: 0.0
        val tare = etTareWeight.text.toString().toDoubleOrNull() ?: 0.0
        val notes = etNotes.text.toString().trim()

        if (transportId <= 0 || gross <= 0 || gross <= tare) {
            Toast.makeText(this, "Please enter valid transport ID and gross/tare weights", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        val token = "Bearer " + sessionManager.fetchAuthToken()
        val request = DeliveryRequest(
            transportRequestId = transportId,
            grossWeightKg = gross,
            tareWeightKg = tare,
            notes = if (notes.isEmpty()) null else notes
        )

        RetrofitClient.deliveryApi.createDelivery(token, request).enqueue(object : Callback<ApiResponse<DeliveryModel>> {
            override fun onResponse(call: Call<ApiResponse<DeliveryModel>>, response: Response<ApiResponse<DeliveryModel>>) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@CreateDeliveryActivity, "Delivery confirmed successfully!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    val msg = response.body()?.message ?: "Failed to confirm delivery"
                    Toast.makeText(this@CreateDeliveryActivity, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DeliveryModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this@CreateDeliveryActivity, "Error: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
