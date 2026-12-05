package com.example.peanut.data.api

import android.util.Log
import com.example.peanut.utils.Constants
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                Log.d("RetrofitClient", "Sending request to: ${request.url()}")
                try {
                    val response = chain.proceed(request)
                    Log.d("RetrofitClient", "Received response: ${response.code()} for ${request.url()}")
                    response
                } catch (e: Exception) {
                    Log.e("RetrofitClient", "Network exception for ${request.url()}: ${e.message}", e)
                    throw e
                }
            }
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val contractApi: ContractApi by lazy { retrofit.create(ContractApi::class.java) }
    val fieldApi: FieldApi by lazy { retrofit.create(FieldApi::class.java) }
    val farmerApi: FarmerApi by lazy { retrofit.create(FarmerApi::class.java) }
    val harvestApi: HarvestApi by lazy { retrofit.create(HarvestApi::class.java) }
    val transportApi: TransportApi by lazy { retrofit.create(TransportApi::class.java) }
    val deliveryApi: DeliveryApi by lazy { retrofit.create(DeliveryApi::class.java) }
    val financeApi: FinanceApi by lazy { retrofit.create(FinanceApi::class.java) }
    val reportApi: ReportApi by lazy { retrofit.create(ReportApi::class.java) }
    val notificationApi: NotificationApi by lazy { retrofit.create(NotificationApi::class.java) }
    val sapApi: SapApi by lazy { retrofit.create(SapApi::class.java) }
    val driverApi: DriverApi by lazy { retrofit.create(DriverApi::class.java) }
}
