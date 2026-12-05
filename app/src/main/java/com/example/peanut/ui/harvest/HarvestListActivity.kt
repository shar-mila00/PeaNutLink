package com.example.peanut.ui.harvest

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.HarvestOrderModel
import com.example.peanut.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HarvestListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager
    private val harvestList = mutableListOf<HarvestOrderModel>()
    private lateinit var adapter: HarvestAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_harvest_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)

        adapter = HarvestAdapter(harvestList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fetchHarvestOrders()
    }

    private fun fetchHarvestOrders() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.harvestApi.getHarvestOrders(token).enqueue(object : Callback<ApiResponse<HarvestOrderModel>> {
            override fun onResponse(
                call: Call<ApiResponse<HarvestOrderModel>>,
                response: Response<ApiResponse<HarvestOrderModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.harvest_orders ?: emptyList()
                    harvestList.clear()
                    harvestList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@HarvestListActivity, "Failed to load harvest orders", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<HarvestOrderModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@HarvestListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class HarvestAdapter(private val items: List<HarvestOrderModel>) :
        RecyclerView.Adapter<HarvestAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvOrderCode: TextView = view.findViewById(R.id.tvOrderCode)
            val tvStatus: TextView = view.findViewById(R.id.tvStatus)
            val tvField: TextView = view.findViewById(R.id.tvFieldName)
            val tvFarmer: TextView = view.findViewById(R.id.tvFarmerName)
            val tvExpectedQty: TextView = view.findViewById(R.id.tvExpectedQty)
            val tvHarvestDate: TextView = view.findViewById(R.id.tvHarvestDate)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_harvest, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvOrderCode.text = item.orderCode
            holder.tvStatus.text = item.status.replace("_", " ").uppercase()
            holder.tvField.text = "Field: ${item.fieldName ?: "Field #${item.fieldId}"}"
            holder.tvFarmer.text = "Farmer: ${item.farmerName ?: "Farmer #${item.farmerId}"}"
            holder.tvExpectedQty.text = "Expected: ${item.expectedQuantityKg.toInt()} kg"
            holder.tvHarvestDate.text = "Date: ${item.harvestDate}"
        }

        override fun getItemCount() = items.size
    }
}
