package com.example.peanut.ui.fields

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
import com.example.peanut.data.model.FieldModel
import com.example.peanut.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FieldListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager
    private val fieldList = mutableListOf<FieldModel>()
    private lateinit var adapter: FieldAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_field_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)

        adapter = FieldAdapter(fieldList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fetchFields()
    }

    private fun fetchFields() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.fieldApi.getFields(token).enqueue(object : Callback<ApiResponse<FieldModel>> {
            override fun onResponse(
                call: Call<ApiResponse<FieldModel>>,
                response: Response<ApiResponse<FieldModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.fields ?: emptyList()
                    fieldList.clear()
                    fieldList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@FieldListActivity, "Failed to load fields", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<FieldModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@FieldListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class FieldAdapter(private val items: List<FieldModel>) :
        RecyclerView.Adapter<FieldAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(R.id.tvFieldName)
            val tvStatus: TextView = view.findViewById(R.id.tvFieldStatus)
            val tvFarmer: TextView = view.findViewById(R.id.tvFarmerName)
            val tvLocation: TextView = view.findViewById(R.id.tvLocationName)
            val tvArea: TextView = view.findViewById(R.id.tvArea)
            val tvCoords: TextView = view.findViewById(R.id.tvGpsCoords)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_field, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvName.text = item.name
            holder.tvStatus.text = item.status.uppercase()
            holder.tvFarmer.text = "Farmer: ${item.farmerName ?: "Farmer #${item.farmerId}"}"
            holder.tvLocation.text = "📍 ${item.locationName}"
            holder.tvArea.text = "Area: ${item.areaHectares} Hectares"

            if (item.latitude != null && item.longitude != null) {
                holder.tvCoords.text = "GPS: ${item.latitude}, ${item.longitude}"
            } else {
                holder.tvCoords.text = "GPS: Not recorded"
            }
        }

        override fun getItemCount() = items.size
    }
}
