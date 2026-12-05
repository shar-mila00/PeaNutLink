package com.example.peanut.ui.contracts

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
import com.example.peanut.data.model.ContractModel
import com.example.peanut.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ContractListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager
    private val contractList = mutableListOf<ContractModel>()
    private lateinit var adapter: ContractAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contract_list)

        sessionManager = SessionManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)

        adapter = ContractAdapter(contractList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        fetchContracts()
    }

    private fun fetchContracts() {
        progressBar.visibility = View.VISIBLE
        val token = "Bearer " + sessionManager.fetchAuthToken()

        RetrofitClient.contractApi.getContracts(token).enqueue(object : Callback<ApiResponse<ContractModel>> {
            override fun onResponse(
                call: Call<ApiResponse<ContractModel>>,
                response: Response<ApiResponse<ContractModel>>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.contracts ?: emptyList()
                    contractList.clear()
                    contractList.addAll(list)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@ContractListActivity, "Failed to load contracts", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<ContractModel>>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@ContractListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    class ContractAdapter(private val items: List<ContractModel>) :
        RecyclerView.Adapter<ContractAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvCode: TextView = view.findViewById(R.id.tvContractCode)
            val tvStatus: TextView = view.findViewById(R.id.tvContractStatus)
            val tvTitle: TextView = view.findViewById(R.id.tvContractTitle)
            val tvFarmer: TextView = view.findViewById(R.id.tvFarmerName)
            val tvQty: TextView = view.findViewById(R.id.tvAgreedQty)
            val tvPrice: TextView = view.findViewById(R.id.tvPricePerKg)
            val tvMrli: TextView = view.findViewById(R.id.tvMrliBadge)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_contract, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvCode.text = item.contractCode
            holder.tvStatus.text = item.status.uppercase()
            holder.tvTitle.text = item.title
            holder.tvFarmer.text = "Farmer: ${item.farmerName ?: "Farmer #${item.farmerId}"}"
            holder.tvQty.text = "${item.agreedQuantity.toInt()} kg"
            holder.tvPrice.text = "$${item.pricePerKg} / kg"

            if (item.mrliCode != null) {
                val passText = if (item.chemicalTestPassed == 1) "PASSED" else "FAILED"
                holder.tvMrli.text = "MRLI: ${item.mrliCode} ($passText - MRL ${item.maxResidueLimitPpm} ppm)"
                holder.tvMrli.visibility = View.VISIBLE
            } else {
                holder.tvMrli.visibility = View.GONE
            }
        }

        override fun getItemCount() = items.size
    }
}
