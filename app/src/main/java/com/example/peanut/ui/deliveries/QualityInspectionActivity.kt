package com.example.peanut.ui.deliveries

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.QualityInspectionRequest
import com.example.peanut.data.model.QualityRecordModel
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class QualityInspectionActivity : AppCompatActivity() {

    private lateinit var etMoisture: EditText
    private lateinit var etAflatoxin: EditText
    private lateinit var etDefect: EditText
    private lateinit var etAccepted: EditText
    private lateinit var etRejected: EditText
    private lateinit var etGrade: EditText
    private lateinit var etNotes: EditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var progressBar: ProgressBar

    private lateinit var sessionManager: SessionManager
    private var deliveryId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quality_inspection)

        deliveryId = intent.getIntExtra("DELIVERY_ID", 0)
        sessionManager = SessionManager(this)

        etMoisture = findViewById(R.id.etMoisture)
        etAflatoxin = findViewById(R.id.etAflatoxin)
        etDefect = findViewById(R.id.etDefect)
        etAccepted = findViewById(R.id.etAccepted)
        etRejected = findViewById(R.id.etRejected)
        etGrade = findViewById(R.id.etGrade)
        etNotes = findViewById(R.id.etNotes)
        btnSubmit = findViewById(R.id.btnSubmitQuality)
        progressBar = findViewById(R.id.progressBar)

        btnSubmit.setOnClickListener {
            submitQualityRecord()
        }
    }

    private fun submitQualityRecord() {
        val moisture = etMoisture.text.toString().toDoubleOrNull() ?: 7.0
        val aflatoxin = etAflatoxin.text.toString().toDoubleOrNull() ?: 1.0
        val defect = etDefect.text.toString().toDoubleOrNull() ?: 1.0
        val accepted = etAccepted.text.toString().toDoubleOrNull() ?: 2000.0
        val rejected = etRejected.text.toString().toDoubleOrNull() ?: 0.0
        val grade = etGrade.text.toString().trim().uppercase().ifEmpty { "A" }
        val notes = etNotes.text.toString().trim()

        val qualityStatus = when {
            grade == "REJECTED" || accepted <= 0 -> "rejected"
            rejected > 0 -> "partially_accepted"
            else -> "accepted"
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        val token = "Bearer " + sessionManager.fetchAuthToken()
        val request = QualityInspectionRequest(
            deliveryId = deliveryId,
            moistureContentPct = moisture,
            aflatoxinPpb = aflatoxin,
            defectRatePct = defect,
            acceptedQuantityKg = accepted,
            rejectedQuantityKg = rejected,
            qualityGrade = grade,
            qualityStatus = qualityStatus,
            rejectionReasons = if (rejected > 0) "Exceeds moisture/defect limits" else null,
            inspectionNotes = if (notes.isEmpty()) "Standard factory quality inspection completed" else notes
        )

        RetrofitClient.deliveryApi.recordQuality(token, request).enqueue(object : Callback<ApiResponse<QualityRecordModel>> {
            override fun onResponse(call: Call<ApiResponse<QualityRecordModel>>, response: Response<ApiResponse<QualityRecordModel>>) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@QualityInspectionActivity, "Quality inspection saved successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val msg = response.body()?.message ?: "Failed to save inspection"
                    Toast.makeText(this@QualityInspectionActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<QualityRecordModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this@QualityInspectionActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
