package com.example.peanut.ui.transport

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.peanut.R
import com.example.peanut.data.api.RetrofitClient
import com.example.peanut.data.model.ApiResponse
import com.example.peanut.data.model.DriverModel
import com.example.peanut.data.model.TransportAssignRequest
import com.example.peanut.data.model.TransportRequestModel
import com.example.peanut.data.model.TransportStatusRequest
import com.example.peanut.utils.Constants
import com.example.peanut.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class TransportListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var fabCreateTransport: FloatingActionButton
    private lateinit var sessionManager: SessionManager
    private val transportList = mutableListOf<TransportRequestModel>()
    private val availableDrivers = mutableListOf<DriverModel>()
    private lateinit var adapter: TransportAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transport_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        fabCreateTransport = findViewById(R.id.fabCreateTransport)

        val userRole = sessionManager.getUserRole()
        if (userRole == Constants.ROLE_DRIVER) {
            fabCreateTransport.visibility = View.GONE
        } else {
            fabCreateTransport.visibility = View.VISIBLE
            fabCreateTransport.setOnClickListener {
                startActivity(Intent(this, CreateTransportActivity::class.java))
            }
        }

        adapter = TransportAdapter(
            transportList,
            userRole,
            onStatusClick = { transportId, newStatus ->
                updateStatus(transportId, newStatus)
            },
            onApproveClick = { transportId ->
                approveRequest(transportId)
            },
            onRejectClick = { transportId ->
                rejectRequest(transportId)
            },
            onAssignClick = { transportId ->
                showAssignDriverDialog(transportId)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fetchTransportRequests()
        if (userRole == Constants.ROLE_ADMIN || userRole == Constants.ROLE_FACTORY) {
            fetchAvailableDrivers()
        }
    }

    override fun onResume() {
        super.onResume()
        fetchTransportRequests()
    }

    private fun fetchTransportRequests() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.transportApi.getTransportRequests(token).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(
                call: Call<ApiResponse<TransportRequestModel>>,
                response: Response<ApiResponse<TransportRequestModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.transport_requests ?: emptyList()
                    transportList.clear()
                    transportList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@TransportListActivity, "Failed to load transport jobs", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@TransportListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun fetchAvailableDrivers() {
        val token = "Bearer " + sessionManager.fetchAuthToken()
        RetrofitClient.driverApi.getAvailableDrivers(token).enqueue(object : Callback<ApiResponse<DriverModel>> {
            override fun onResponse(call: Call<ApiResponse<DriverModel>>, response: Response<ApiResponse<DriverModel>>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    availableDrivers.clear()
                    availableDrivers.addAll(response.body()?.drivers ?: emptyList())
                }
            }

            override fun onFailure(call: Call<ApiResponse<DriverModel>>, t: Throwable) {
                // Silently fallback
            }
        })
    }

    private fun approveRequest(transportId: Int) {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()
        val body = mapOf("id" to transportId)

        RetrofitClient.transportApi.approveTransport(token, body).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(call: Call<ApiResponse<TransportRequestModel>>, response: Response<ApiResponse<TransportRequestModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@TransportListActivity, "Transport request approved!", Toast.LENGTH_SHORT).show()
                    fetchTransportRequests()
                } else {
                    Toast.makeText(this@TransportListActivity, "Failed to approve request", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@TransportListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun rejectRequest(transportId: Int) {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()
        val body = mapOf("id" to transportId.toString(), "rejection_reason" to "Capacity constraints")

        RetrofitClient.transportApi.rejectTransport(token, body).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(call: Call<ApiResponse<TransportRequestModel>>, response: Response<ApiResponse<TransportRequestModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@TransportListActivity, "Transport request rejected", Toast.LENGTH_SHORT).show()
                    fetchTransportRequests()
                } else {
                    Toast.makeText(this@TransportListActivity, "Failed to reject request", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@TransportListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showAssignDriverDialog(transportId: Int) {
        if (availableDrivers.isEmpty()) {
            Toast.makeText(this, "No active drivers available. Register a driver first.", Toast.LENGTH_LONG).show()
            return
        }

        val driverNames = availableDrivers.map { "${it.fullName} (${it.vehicleNumber ?: "No Truck"})" }.toTypedArray()
        var selectedIndex = 0

        AlertDialog.Builder(this)
            .setTitle("Assign Driver to Transport")
            .setSingleChoiceItems(driverNames, 0) { _, which ->
                selectedIndex = which
            }
            .setPositiveButton("Assign") { _, _ ->
                val chosenDriver = availableDrivers[selectedIndex]
                assignDriverToTransport(transportId, chosenDriver.id, chosenDriver.vehicleId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun assignDriverToTransport(transportId: Int, driverId: Int, vehicleId: Int?) {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()
        val req = TransportAssignRequest(id = transportId, driverId = driverId, vehicleId = vehicleId)

        RetrofitClient.transportApi.assignDriver(token, req).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(call: Call<ApiResponse<TransportRequestModel>>, response: Response<ApiResponse<TransportRequestModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@TransportListActivity, "Driver assigned successfully!", Toast.LENGTH_SHORT).show()
                    fetchTransportRequests()
                } else {
                    Toast.makeText(this@TransportListActivity, "Failed to assign driver", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@TransportListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateStatus(transportId: Int, newStatus: String) {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()
        val request = TransportStatusRequest(id = transportId, status = newStatus)

        RetrofitClient.transportApi.updateStatus(token, request).enqueue(object : Callback<ApiResponse<TransportRequestModel>> {
            override fun onResponse(call: Call<ApiResponse<TransportRequestModel>>, response: Response<ApiResponse<TransportRequestModel>>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@TransportListActivity, "Status updated to $newStatus", Toast.LENGTH_SHORT).show()
                    fetchTransportRequests()
                } else {
                    Toast.makeText(this@TransportListActivity, "Failed to update status", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<TransportRequestModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@TransportListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class TransportAdapter(
        private val items: List<TransportRequestModel>,
        private val userRole: String,
        private val onStatusClick: (Int, String) -> Unit,
        private val onApproveClick: (Int) -> Unit,
        private val onRejectClick: (Int) -> Unit,
        private val onAssignClick: (Int) -> Unit
    ) : RecyclerView.Adapter<TransportAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvCode: TextView = view.findViewById(R.id.tvTransportCode)
            val tvStatus: TextView = view.findViewById(R.id.tvStatus)
            val tvOrderCode: TextView = view.findViewById(R.id.tvOrderCode)
            val tvFarmerName: TextView = view.findViewById(R.id.tvFarmerName)
            val tvExpectedQty: TextView = view.findViewById(R.id.tvExpectedQty)
            val tvDriverName: TextView = view.findViewById(R.id.tvDriverName)
            val tvPickupLoc: TextView = view.findViewById(R.id.tvPickupLoc)
            val tvDeliveryLoc: TextView = view.findViewById(R.id.tvDeliveryLoc)
            val tvDriverNotes: TextView = view.findViewById(R.id.tvDriverNotes)

            val layoutActionButtons: View = view.findViewById(R.id.layoutActionButtons)
            val btnActionPickedUp: MaterialButton = view.findViewById(R.id.btnActionPickedUp)
            val btnActionDelivered: MaterialButton = view.findViewById(R.id.btnActionDelivered)

            val layoutAdminActions: View = view.findViewById(R.id.layoutAdminActions)
            val btnApprove: MaterialButton = view.findViewById(R.id.btnApproveRequest)
            val btnAssign: MaterialButton = view.findViewById(R.id.btnAssignDriver)
            val btnReject: MaterialButton = view.findViewById(R.id.btnRejectRequest)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_transport, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvCode.text = item.transportCode
            holder.tvStatus.text = item.status.replace("_", " ").uppercase()

            holder.tvOrderCode.text = if (!item.orderCode.isNullOrEmpty()) "Order: ${item.orderCode}" else "Custom Booking"
            holder.tvFarmerName.text = "Farmer: ${item.farmerName ?: "N/A"}"
            holder.tvExpectedQty.text = "Expected Quantity: ${(item.expectedQuantityKg ?: 0.0).toInt()} kg"

            val vehicleInfo = if (!item.vehicleNumber.isNullOrEmpty()) " (${item.vehicleNumber})" else ""
            holder.tvDriverName.text = "Driver: ${item.driverName ?: "Unassigned"}$vehicleInfo"

            holder.tvPickupLoc.text = "🚩 Pickup: ${item.pickupLocation}"
            holder.tvDeliveryLoc.text = "🏁 Delivery: ${item.deliveryLocation}"

            if (!item.driverNotes.isNullOrEmpty()) {
                holder.tvDriverNotes.visibility = View.VISIBLE
                holder.tvDriverNotes.text = "Driver Notes: ${item.driverNotes}"
            } else {
                holder.tvDriverNotes.visibility = View.GONE
            }

            // Driver view
            if (userRole == Constants.ROLE_DRIVER) {
                holder.layoutAdminActions.visibility = View.GONE
                if (item.status == "assigned" || item.status == "picked_up" || item.status == "in_transit") {
                    holder.layoutActionButtons.visibility = View.VISIBLE
                    holder.btnActionPickedUp.setOnClickListener { onStatusClick(item.id, "picked_up") }
                    holder.btnActionDelivered.setOnClickListener { onStatusClick(item.id, "delivered") }
                } else {
                    holder.layoutActionButtons.visibility = View.GONE
                }
            }
            // Admin & Factory Staff view
            else if (userRole == Constants.ROLE_ADMIN || userRole == Constants.ROLE_FACTORY) {
                holder.layoutActionButtons.visibility = View.GONE
                holder.layoutAdminActions.visibility = View.VISIBLE

                holder.btnApprove.setOnClickListener { onApproveClick(item.id) }
                holder.btnAssign.setOnClickListener { onAssignClick(item.id) }
                holder.btnReject.setOnClickListener { onRejectClick(item.id) }
            } else {
                holder.layoutActionButtons.visibility = View.GONE
                holder.layoutAdminActions.visibility = View.GONE
            }
        }

        override fun getItemCount() = items.size
    }
}
