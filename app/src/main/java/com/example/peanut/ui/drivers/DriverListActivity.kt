package com.example.peanut.ui.drivers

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
import com.example.peanut.data.model.DriverModel
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var etSearch: EditText
    private lateinit var fabAddDriver: FloatingActionButton
    private lateinit var sessionManager: SessionManager

    private val driverList = mutableListOf<DriverModel>()
    private lateinit var adapter: DriverAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        etSearch = findViewById(R.id.etSearchDriver)
        fabAddDriver = findViewById(R.id.fabAddDriver)

        adapter = DriverAdapter(driverList,
            onEditClick = { driver ->
                val intent = Intent(this, CreateEditDriverActivity::class.java)
                intent.putExtra("DRIVER_ID", driver.id)
                intent.putExtra("DRIVER_NAME", driver.fullName)
                intent.putExtra("DRIVER_EMAIL", driver.email)
                intent.putExtra("DRIVER_PHONE", driver.phone ?: "")
                intent.putExtra("DRIVER_LICENSE", driver.licenseNumber ?: "")
                intent.putExtra("DRIVER_STATUS", driver.accountStatus ?: "active")
                intent.putExtra("VEHICLE_NUMBER", driver.vehicleNumber ?: "")
                intent.putExtra("DRIVER_NOTES", driver.notes ?: "")
                startActivity(intent)
            },
            onToggleStatusClick = { driver ->
                val newStatus = if (driver.accountStatus == "active") "inactive" else "active"
                toggleStatus(driver.id, newStatus)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fabAddDriver.setOnClickListener {
            startActivity(Intent(this, CreateEditDriverActivity::class.java))
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                fetchDrivers(s?.toString()?.trim() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        fetchDrivers()
    }

    override fun onResume() {
        super.onResume()
        fetchDrivers(etSearch.text.toString().trim())
    }

    private fun fetchDrivers(search: String = "") {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.driverApi.getDrivers(token, search = if (search.isEmpty()) null else search).enqueue(object : Callback<ApiResponse<DriverModel>> {
            override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.drivers ?: emptyList()
                    driverList.clear()
                    driverList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@DriverListActivity, "Failed to load drivers", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@DriverListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun toggleStatus(driverId: Int, newStatus: String) {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()
        val body = mapOf("id" to driverId, "status" to newStatus)

        RetrofitClient.driverApi.toggleDriverStatus(token, body).enqueue(object : Callback<ApiResponse<DriverModel>> {
            override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@DriverListActivity, "Driver status set to $newStatus", Toast.LENGTH_SHORT).show()
                    fetchDrivers(etSearch.text.toString().trim())
                } else {
                    Toast.makeText(this@DriverListActivity, "Failed to update driver status", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@DriverListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class DriverAdapter(
        private val items: List<DriverModel>,
        private val onEditClick: (DriverModel) -> Unit,
        private val onToggleStatusClick: (DriverModel) -> Unit
    ) : RecyclerView.Adapter<DriverAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView = view.findViewById(R.id.tvDriverName)
            val tvStatus: TextView = view.findViewById(R.id.tvStatus)
            val tvLicense: TextView = view.findViewById(R.id.tvLicense)
            val tvContact: TextView = view.findViewById(R.id.tvContact)
            val tvVehicle: TextView = view.findViewById(R.id.tvVehicle)
            val btnToggle: MaterialButton = view.findViewById(R.id.btnToggleStatus)
            val btnEdit: MaterialButton = view.findViewById(R.id.btnEditDriver)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_driver, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvName.text = item.fullName
            val isActive = item.accountStatus == "active"
            holder.tvStatus.text = if (isActive) "ACTIVE" else "INACTIVE"
            holder.tvStatus.setTextColor(if (isActive) 0xFF2E7D32.toInt() else 0xFFC62828.toInt())

            holder.tvLicense.text = "License: ${item.licenseNumber ?: "N/A"}"
            holder.tvContact.text = "Email: ${item.email} | Phone: ${item.phone ?: "N/A"}"

            val vehicleText = if (!item.vehicleNumber.isNullOrEmpty()) {
                "🚚 Vehicle: ${item.vehicleNumber} (${item.vehicleModel ?: "Truck"})"
            } else {
                "🚚 Vehicle: Unassigned"
            }
            holder.tvVehicle.text = vehicleText

            holder.btnToggle.text = if (isActive) "Deactivate" else "Activate"
            holder.btnToggle.setOnClickListener { onToggleStatusClick(item) }
            holder.btnEdit.setOnClickListener { onEditClick(item) }
        }

        override fun getItemCount() = items.size
    }
}
