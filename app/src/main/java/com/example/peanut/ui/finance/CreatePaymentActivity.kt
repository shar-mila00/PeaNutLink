package com.example.peanut.ui.finance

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
import com.example.peanut.data.model.PaymentModel
import com.example.peanut.data.model.PaymentRequest
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CreatePaymentActivity : AppCompatActivity() {

    private lateinit var etDeliveryId: EditText
    private lateinit var etGrossAmount: EditText
    private lateinit var etDeductions: EditText
    private lateinit var etBonusPenalty: EditText
    private lateinit var tvNetPayableCalc: TextView
    private lateinit var etPaymentMethod: EditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var progressBar: ProgressBar

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_payment)

        sessionManager = SessionManager(this)

        etDeliveryId = findViewById(R.id.etDeliveryId)
        etGrossAmount = findViewById(R.id.etGrossAmount)
        etDeductions = findViewById(R.id.etDeductions)
        etBonusPenalty = findViewById(R.id.etBonusPenalty)
        tvNetPayableCalc = findViewById(R.id.tvNetPayableCalc)
        etPaymentMethod = findViewById(R.id.etPaymentMethod)
        btnSubmit = findViewById(R.id.btnSubmitPayment)
        progressBar = findViewById(R.id.progressBar)

        val deliveryIdExtra = intent.getIntExtra("DELIVERY_ID", 0)
        if (deliveryIdExtra > 0) {
            etDeliveryId.setText(deliveryIdExtra.toString())
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                calculateNetPayable()
            }
            override fun afterTextChanged(s: Editable?) {}
        }

        etGrossAmount.addTextChangedListener(watcher)
        etDeductions.addTextChangedListener(watcher)
        etBonusPenalty.addTextChangedListener(watcher)

        btnSubmit.setOnClickListener { createPayment() }
    }

    private fun calculateNetPayable() {
        val gross = etGrossAmount.text.toString().toDoubleOrNull() ?: 0.0
        val deductions = etDeductions.text.toString().toDoubleOrNull() ?: 0.0
        val bonus = etBonusPenalty.text.toString().toDoubleOrNull() ?: 0.0
        val net = maxOf(0.0, (gross - deductions) + bonus)
        tvNetPayableCalc.text = "Net Payable: $${String.format("%.2f", net)}"
    }

    private fun createPayment() {
        val deliveryId = etDeliveryId.text.toString().toIntOrNull() ?: 0
        val gross = etGrossAmount.text.toString().toDoubleOrNull() ?: 0.0
        val deductions = etDeductions.text.toString().toDoubleOrNull() ?: 0.0
        val bonus = etBonusPenalty.text.toString().toDoubleOrNull() ?: 0.0
        val method = etPaymentMethod.text.toString().trim().ifEmpty { "Bank Transfer" }

        if (deliveryId <= 0 || gross <= 0) {
            Toast.makeText(this, "Please enter valid delivery ID and gross amount", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        val token = "Bearer " + sessionManager.fetchAuthToken()
        val request = PaymentRequest(
            deliveryId = deliveryId,
            grossAmount = gross,
            deductions = deductions,
            bonusPenalty = bonus,
            paymentStatus = "completed",
            paymentMethod = method,
            referenceNo = "REF-" + System.currentTimeMillis()
        )

        RetrofitClient.financeApi.createPayment(token, request).enqueue(object : Callback<ApiResponse<PaymentModel>> {
            override fun onResponse(call: Call<ApiResponse<PaymentModel>>, response: Response<ApiResponse<PaymentModel>>) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@CreatePaymentActivity, "Payment processed successfully!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    val msg = response.body()?.message ?: "Failed to process payment"
                    Toast.makeText(this@CreatePaymentActivity, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<PaymentModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this@CreatePaymentActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
