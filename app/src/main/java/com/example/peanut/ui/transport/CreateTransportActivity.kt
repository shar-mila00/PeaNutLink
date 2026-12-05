package com.example.peanut.ui.transport

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.TransportCreateRequest
import com.example.peanut.data.model.TransportRequestModel
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CreateTransportActivity : AppCompatActivity() {

    private lateinit var etHarvestOrderId: EditText
    private lateinit var etExpectedQty: EditText
    private lateinit var etPickupLoc: EditText
    private lateinit var etDeliveryLoc: EditText
    private lateinit var etPickupDate: EditText
    private lateinit var etInstructions: EditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var progressBar: ProgressBar

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_transport)

        sessionManager = SessionManager(this)

        etHarvestOrderId = findViewById(R.id.etHarvestOrderId)
        etExpectedQty = findViewById(R.id.etExpectedQty)
        etPickupLoc = findViewById(R.id.etPickupLoc)
        etDeliveryLoc = findViewById(R.id.etDeliveryLoc)
        etPickupDate = findViewById(R.id.etPickupDate)
        etInstructions = findViewById(R.id.etInstructions)
        btnSubmit = findViewById(R.id.btnSubmitTransport)
        progressBar = findViewById(R.id.progressBar)

        btnSubmit.setOnClickListener {
            submitTransportRequest()
        }
    }

    private fun submitTransportRequest() {
        val harvestOrderIdStr = etHarvestOrderId.text.toString().trim()
        val harvestOrderId = if (harvestOrderIdStr.isNotEmpty()) harvestOrderIdStr.toIntOrNull() else null

        val expQty = etExpectedQty.text.toString().toDoubleOrNull() ?: 0.0
        val pickup = etPickupLoc.text.toString().trim()
        val delivery = etDeliveryLoc.text.toString().trim()
        val date = etPickupDate.text.toString().trim()
        val instructions = etInstructions.text.toString().trim()

        if (pickup.isEmpty() || delivery.isEmpty()) {
            Toast.makeText(this, "Please enter pickup and delivery locations", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        val token = "Bearer " + sessionManager.fetchAuthToken()
        val request = TransportCreateRequest(
            harvestOrderId = harvestOrderId,
            farmerId = if (sessionManager.getUserRole() == "farmer") sessionManager.getUserId() else null,
            expectedQuantityKg = expQty,
            pickupLocation = pickup,
            deliveryLocation = delivery,
            requestedPickupDate = if (date.isEmpty()) null else date,
            additionalInstructions = if (instructions.isEmpty()) null else instructions
        )

        RetrofitClient.transportApi.createTransportRequest(token, request).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(call: Call<ApiResponse<TransportRequestModel>>, response: Response<ApiResponse<TransportRequestModel>>) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@CreateTransportActivity, "Transport order successfully booked!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    val msg = response.body()?.message ?: "Failed to book transport order"
                    Toast.makeText(this@CreateTransportActivity, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this@CreateTransportActivity, "Network error: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
