package com.example.peanut.ui.deliveries

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.DeliveryFieldContribution
import com.example.peanut.data.model.DeliveryLinkFieldsRequest
import com.example.peanut.data.model.DeliveryModel
import com.example.peanut.data.model.FieldModel
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.abs

class LinkDeliveryFieldsActivity : AppCompatActivity() {

    private lateinit var tvDeliveryCode: TextView
    private lateinit var tvTargetNetWeight: TextView
    private lateinit var tvLiveSumQty: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnSaveFields: MaterialButton
    private lateinit var sessionManager: SessionManager

    private var deliveryId: Int = 0
    private var deliveryCodeStr: String = ""
    private var targetNetWeightKg: Double = 0.0

    private val fieldsList = mutableListOf<FieldModel>()
    private val selectedFieldQuantities = mutableMapOf<Int, Double>()
    private lateinit var adapter: FieldSelectionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_link_delivery_fields)

        sessionManager = SessionManager(this)

        deliveryId = intent.getIntExtra("DELIVERY_ID", 0)
        deliveryCodeStr = intent.getStringExtra("DELIVERY_CODE") ?: "DEL-$deliveryId"
        targetNetWeightKg = intent.getDoubleExtra("NET_WEIGHT_KG", 0.0)

        tvDeliveryCode = findViewById(R.id.tvDeliveryCode)
        tvTargetNetWeight = findViewById(R.id.tvTargetNetWeight)
        tvLiveSumQty = findViewById(R.id.tvLiveSumQty)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        btnSaveFields = findViewById(R.id.btnSaveFields)

        tvDeliveryCode.text = "Delivery: $deliveryCodeStr"
        tvTargetNetWeight.text = "Total Net Weight: ${String.format("%.1f", targetNetWeightKg)} kg"

        adapter = FieldSelectionAdapter(fieldsList, selectedFieldQuantities) {
            updateLiveSum()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        btnSaveFields.setOnClickListener { saveFieldAssociations() }

        fetchFieldsAndExistingLinks()
    }

    private fun updateLiveSum() {
        val currentSum = selectedFieldQuantities.values.sum()
        tvLiveSumQty.text = "Linked Fields Sum: ${String.format("%.1f", currentSum)} kg"

        val isMatch = abs(currentSum - targetNetWeightKg) <= 0.5
        if (isMatch) {
            tvLiveSumQty.setTextColor(0xFF2E7D32.toInt()) // Active green
        } else {
            tvLiveSumQty.setTextColor(0xFFEF6C00.toInt()) // Pending orange
        }
    }

    private fun fetchFieldsAndExistingLinks() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.fieldApi.getFields(token).enqueue(object : Callback<ApiResponse<FieldModel>> {
            override fun onResponse(call: Call<ApiResponse<FieldModel>>, response: Response<ApiResponse<FieldModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.fields ?: emptyList()
                    fieldsList.clear()
                    fieldsList.addAll(list)
                    adapter.notifyDataSetChanged()

                    // Also fetch existing linked fields for pre-filling
                    fetchExistingLinks()
                } else {
                    Toast.makeText(this@LinkDeliveryFieldsActivity, "Failed to load fields", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<FieldModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@LinkDeliveryFieldsActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun fetchExistingLinks() {
        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.deliveryApi.getDeliveryDetail(token, deliveryId).enqueue(object : Callback<ApiResponse<DeliveryModel>> {
            override fun onResponse(call: Call<ApiResponse<DeliveryModel>>, response: Response<ApiResponse<DeliveryModel>>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val delivery = response.body()?.delivery
                    val existingLinks = delivery?.linkedFields ?: emptyList()
                    selectedFieldQuantities.clear()
                    for (link in existingLinks) {
                        selectedFieldQuantities[link.fieldId] = link.quantityKg
                    }
                    adapter.notifyDataSetChanged()
                    updateLiveSum()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DeliveryModel>>, t: Throwable) {
                // Fallback
            }
        })
    }

    private fun saveFieldAssociations() {
        val currentSum = selectedFieldQuantities.values.sum()
        if (selectedFieldQuantities.isEmpty()) {
            Toast.makeText(this, "Please select at least one contributing field", Toast.LENGTH_SHORT).show()
            return
        }

        if (abs(currentSum - targetNetWeightKg) > 0.5) {
            Toast.makeText(
                this,
                "Field quantities sum (${String.format("%.1f", currentSum)} kg) must match Delivery Net Weight (${String.format("%.1f", targetNetWeightKg)} kg)",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSaveFields.isEnabled = false

        val contributions = selectedFieldQuantities.map { (fId, qty) ->
            DeliveryFieldContribution(fieldId = fId, quantityKg = qty)
        }

        val request = DeliveryLinkFieldsRequest(
            deliveryId = deliveryId,
            fieldContributions = contributions
        )

        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.deliveryApi.linkDeliveryFields(token, request).enqueue(object : Callback<ApiResponse<DeliveryModel>> {
            override fun onResponse(call: Call<ApiResponse<DeliveryModel>>, response: Response<ApiResponse<DeliveryModel>>) {
                progressBar.visibility = View.GONE
                btnSaveFields.isEnabled = true

                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@LinkDeliveryFieldsActivity, "Field associations saved!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val msg = response.body()?.message ?: "Failed to save field associations"
                    Toast.makeText(this@LinkDeliveryFieldsActivity, msg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DeliveryModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                btnSaveFields.isEnabled = true
                Toast.makeText(this@LinkDeliveryFieldsActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class FieldSelectionAdapter(
        private val items: List<FieldModel>,
        private val quantitiesMap: MutableMap<Int, Double>,
        private val onQuantityChanged: () -> Unit
    ) : RecyclerView.Adapter<FieldSelectionAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val cbSelect: CheckBox = view.findViewById(R.id.cbSelectField)
            val tvName: TextView = view.findViewById(R.id.tvFieldName)
            val tvArea: TextView = view.findViewById(R.id.tvFieldArea)
            val layoutQty: View = view.findViewById(R.id.layoutQtyInput)
            val etQty: EditText = view.findViewById(R.id.etFieldQty)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_field_contribution, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvName.text = item.name
            holder.tvArea.text = "${item.areaHectares} Hectares | ${item.locationName}"

            val isSelected = quantitiesMap.containsKey(item.id)
            holder.cbSelect.isChecked = isSelected
            holder.layoutQty.visibility = if (isSelected) View.VISIBLE else View.GONE

            if (isSelected) {
                val currentQty = quantitiesMap[item.id] ?: 0.0
                if (currentQty > 0) {
                    holder.etQty.setText(currentQty.toString())
                }
            } else {
                holder.etQty.setText("")
            }

            holder.cbSelect.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    holder.layoutQty.visibility = View.VISIBLE
                    val enteredQty = holder.etQty.text.toString().toDoubleOrNull() ?: 0.0
                    quantitiesMap[item.id] = enteredQty
                } else {
                    holder.layoutQty.visibility = View.GONE
                    quantitiesMap.remove(item.id)
                }
                onQuantityChanged()
            }

            holder.etQty.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (holder.cbSelect.isChecked) {
                        val enteredQty = s?.toString()?.toDoubleOrNull() ?: 0.0
                        quantitiesMap[item.id] = enteredQty
                        onQuantityChanged()
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        override fun getItemCount() = items.size
    }
}
