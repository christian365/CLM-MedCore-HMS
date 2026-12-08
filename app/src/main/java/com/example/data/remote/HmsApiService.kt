package com.example.data.remote

import android.net.Uri
import com.example.data.local.AppointmentEntity
import com.example.data.local.BillingInvoiceEntity
import com.example.data.local.DoctorScheduleEntity
import com.example.data.local.LabResultEntity
import com.example.data.local.PatientRecordEntity
import com.example.data.local.PrescriptionEntity
import com.example.data.local.RadiologyStudyEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class HmsHealthResponse(
    val status: String = "ok",
    val version: String = "1.0.0",
    val pacsConnected: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PrescriptionDecisionRequest(
    val status: String,
    val note: String
)

@JsonClass(generateAdapter = true)
data class AppointmentBookRequest(
    val patientName: String,
    val department: String,
    val doctorName: String,
    val dateLabel: String,
    val timeSlot: String,
    val visitType: String,
    val reason: String
)

interface HmsApiService {
    @GET("api/v1/health")
    suspend fun checkHealth(): Response<HmsHealthResponse>

    @GET("api/v1/doctor/schedule")
    suspend fun getDoctorSchedule(): Response<List<DoctorScheduleEntity>>

    @GET("api/v1/patients")
    suspend fun getPatients(): Response<List<PatientRecordEntity>>

    @GET("api/v1/prescriptions")
    suspend fun getPrescriptions(): Response<List<PrescriptionEntity>>

    @POST("api/v1/prescriptions/{id}/decision")
    suspend fun submitPrescriptionDecision(
        @Path("id") id: String,
        @Body body: PrescriptionDecisionRequest
    ): Response<Unit>

    @GET("api/v1/patient/appointments")
    suspend fun getAppointments(): Response<List<AppointmentEntity>>

    @POST("api/v1/patient/appointments")
    suspend fun bookAppointment(@Body body: AppointmentBookRequest): Response<AppointmentEntity>

    @GET("api/v1/patient/labs")
    suspend fun getLabResults(): Response<List<LabResultEntity>>

    @GET("api/v1/patient/invoices")
    suspend fun getInvoices(): Response<List<BillingInvoiceEntity>>

    @POST("api/v1/patient/invoices/{id}/pay")
    suspend fun payInvoice(@Path("id") id: String): Response<Unit>

    @GET("api/v1/radiology/studies")
    suspend fun getRadiologyStudies(): Response<List<RadiologyStudyEntity>>
}

object HmsUrlValidator {
    private val hostRegex = Regex("^[a-zA-Z0-9.-]+$")

    fun validateHostAndPort(host: String, port: String): String? {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return "Server host or IP address is required."
        if (!hostRegex.matches(cleanHost)) return "Host contains invalid characters."
        val cleanPort = port.trim()
        if (cleanPort.isNotEmpty()) {
            val portNum = cleanPort.toIntOrNull()
                ?: return "Port must be a number between 1 and 65535."
            if (portNum !in 1..65535) return "Port must be between 1 and 65535."
        }
        return null
    }

    fun isSafeWebUrl(rawUrl: String): Boolean {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        return (scheme == "https" || scheme == "http") && !parsed.host.isNullOrBlank()
    }
}

object HmsNetworkClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun createService(baseUrl: String, bearerToken: String): HmsApiService {
        // Never log Authorization headers or PHI payloads
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                if (bearerToken.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $bearerToken")
                }
                chain.proceed(reqBuilder.build())
            }
            .addInterceptor(logger)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(HmsApiService::class.java)
    }
}
