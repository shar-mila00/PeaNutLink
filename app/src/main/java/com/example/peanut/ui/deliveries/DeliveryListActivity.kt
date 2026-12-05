package com.example.peanut.ui.deliveries

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.example.peanut.data.model.DeliveryModel
import com.example.peanut.utils.Constants
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DeliveryListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var etSearch: EditText
    private lateinit var fabRecordDelivery: FloatingActionButton
    private lateinit var sessionManager: SessionManager

    private val deliveryList = mutableListOf<DeliveryModel>()
    private lateinit var adapter: DeliveryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_delivery_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        etSearch = findViewById(R.id.etSearchDelivery)
        fabRecordDelivery = findViewById(R.id.fabRecordDelivery)

        val userRole = sessionManager.getUserRole()
        if (userRole == Constants.ROLE_FARMER || userRole == Constants.ROLE_DRIVER) {
            fabRecordDelivery.visibility = View.GONE
        } else {
            fabRecordDelivery.visibility = View.VISIBLE
            fabRecordDelivery.setOnClickListener {
                startActivity(Intent(this, CreateDeliveryActivity::class.java))
            }
        }

        adapter = DeliveryAdapter(
            deliveryList,
            userRole,
            onInspectClick = { deliveryId ->
                val intent = Intent(this, QualityInspectionActivity::class.java)
                intent.putExtra("DELIVERY_ID", deliveryId)
                startActivity(intent)
            },
            onLinkFieldsClick = { delivery ->
                val intent = Intent(this, LinkDeliveryFieldsActivity::class.java)
                intent.putExtra("DELIVERY_ID", delivery.id)
                intent.putExtra("DELIVERY_CODE", delivery.deliveryCode)
                intent.putExtra("NET_WEIGHT_KG", delivery.netWeightKg)
                startActivity(intent)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                fetchDeliveries(s?.toString()?.trim() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        fetchDeliveries()
    }

    override fun onResume() {
        super.onResume()
        fetchDeliveries(etSearch.text.toString().trim())
    }

    private fun fetchDeliveries(search: String = "") {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.deliveryApi.getDeliveries(token).enqueue(object : Callback<ApiResponse<DeliveryModel>> {
            override fun onResponse(
                call: Call<ApiResponse<DeliveryModel>>,
                response: Response<ApiResponse<DeliveryModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.deliveries ?: emptyList()
                    deliveryList.clear()
                    if (search.isEmpty()) {
                        deliveryList.addAll(list)
                    } else {
                        deliveryList.addAll(list.filter {
                            it.deliveryCode.contains(search, ignoreCase = true) ||
                                    (it.farmerName ?: "").contains(search, ignoreCase = true)
                        })
                    }
                    adapter.notifyDataSetChanged()
                } else {
                    val errMsg = response.body()?.message ?: "Failed to load deliveries (${response.code()})"
                    Toast.makeText(this@DeliveryListActivity, errMsg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DeliveryModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@DeliveryListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class DeliveryAdapter(
        private val items: List<DeliveryModel>,
        private val userRole: String,
        private val onInspectClick: (Int) -> Unit,
        private val onLinkFieldsClick: (DeliveryModel) -> Unit
    ) : RecyclerView.Adapter<DeliveryAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvCode: TextView = view.findViewById(R.id.tvDeliveryCode)
            val tvGrade: TextView = view.findViewById(R.id.tvGrade)
            val tvFarmerName: TextView = view.findViewById(R.id.tvFarmerName)
            val tvNetWeight: TextView = view.findViewById(R.id.tvNetWeight)
            val tvAcceptedQty: TextView = view.findViewById(R.id.tvAcceptedQty)
            val btnInspect: MaterialButton = view.findViewById(R.id.btnInspectQuality)
            val btnLinkFields: MaterialButton = view.findViewById(R.id.btnLinkFields)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_delivery, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvCode.text = item.deliveryCode
            holder.tvGrade.text = item.qualityGrade ?: "UNTESTED"
            holder.tvFarmerName.text = "Farmer: ${item.farmerName ?: "Farmer #${item.farmerId}"}"

            val unit = item.measurementUnit ?: "kg"
            holder.tvNetWeight.text = "Net: ${item.netWeightKg.toInt()} $unit (Gross: ${item.grossWeightKg.toInt()}, Tare: ${item.tareWeightKg.toInt()})"
            holder.tvAcceptedQty.text = "Accepted: ${(item.acceptedQuantityKg ?: item.netWeightKg).toInt()} $unit"

            holder.btnLinkFields.setOnClickListener { onLinkFieldsClick(item) }

            if (userRole == Constants.ROLE_FACTORY || userRole == Constants.ROLE_ADMIN) {
                holder.btnInspect.visibility = View.VISIBLE
                holder.btnInspect.setOnClickListener { onInspectClick(item.id) }
            } else {
                holder.btnInspect.visibility = View.GONE
            }
        }

        override fun getItemCount() = items.size
    }
}
