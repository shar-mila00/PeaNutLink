package com.example.peanut.ui.finance

import android.content.Intent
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
import com.example.peanut.data.model.PaymentModel
import com.example.peanut.utils.Constants
import com.example.peanut.utils.SessionManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FinanceActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var fabCreatePayment: FloatingActionButton
    private lateinit var sessionManager: SessionManager
    private val paymentList = mutableListOf<PaymentModel>()
    private lateinit var adapter: PaymentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_finance)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        fabCreatePayment = findViewById(R.id.fabCreatePayment)

        val userRole = sessionManager.getUserRole()
        if (userRole == Constants.ROLE_FARMER || userRole == Constants.ROLE_DRIVER) {
            fabCreatePayment.visibility = View.GONE
        } else {
            fabCreatePayment.visibility = View.VISIBLE
            fabCreatePayment.setOnClickListener {
                startActivity(Intent(this, CreatePaymentActivity::class.java))
            }
        }

        adapter = PaymentAdapter(paymentList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fetchPayments()
    }

    override fun onResume() {
        super.onResume()
        fetchPayments()
    }

    private fun fetchPayments() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.financeApi.getPayments(token).enqueue(object : Callback<ApiResponse<PaymentModel>> {
            override fun onResponse(
                call: Call<ApiResponse<PaymentModel>>,
                response: Response<ApiResponse<PaymentModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.payments ?: emptyList()
                    paymentList.clear()
                    paymentList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@FinanceActivity, "Failed to load payments", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<PaymentModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@FinanceActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class PaymentAdapter(private val items: List<PaymentModel>) :
        RecyclerView.Adapter<PaymentAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvCode: TextView = view.findViewById(R.id.tvPaymentCode)
            val tvStatus: TextView = view.findViewById(R.id.tvStatus)
            val tvFarmer: TextView = view.findViewById(R.id.tvFarmerName)
            val tvAmount: TextView = view.findViewById(R.id.tvAmount)
            val tvDate: TextView = view.findViewById(R.id.tvDate)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_payment, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvCode.text = item.paymentCode
            holder.tvStatus.text = item.paymentStatus.uppercase()
            holder.tvFarmer.text = "Farmer: ${item.farmerName ?: "Farmer #${item.farmerId}"}"
            holder.tvAmount.text = "Net Paid: $${String.format("%.2f", item.netAmount)}"
            holder.tvDate.text = item.paymentDate.split(" ")[0]
        }

        override fun getItemCount() = items.size
    }
}
