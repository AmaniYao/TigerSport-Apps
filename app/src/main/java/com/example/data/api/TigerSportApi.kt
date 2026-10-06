package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit
import com.example.data.model.*

// Customer Account & Auth DTOs
data class RegisterRequestDto(
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val password: String? = null
)

data class LoginRequestDto(
    val phone: String,
    val passwordOrOtp: String? = null
)

data class UserAuthResponseDto(
    val success: Boolean,
    val token: String?,
    val fullName: String?,
    val phone: String?,
    val email: String?,
    val membershipLevel: String?,
    val membershipStatus: String?,
    val membershipExpiryDate: String?,
    val freeSessionsRemaining: Int?,
    val message: String? = null
)

// Membership DTOs
data class MembershipTierDto(
    val id: String,
    val title: String,
    val monthlyPriceMWK: Long,
    val discountPercent: Int,
    val advanceBookingDays: Int,
    val freeRackets: Boolean,
    val freeWilsonBalls: Boolean,
    val freeSessionsPerMonth: Int,
    val memberOnlyEvents: Boolean
)

data class SubscribeMembershipRequestDto(
    val phone: String,
    val tierId: String,
    val paymentMethod: String,
    val isAnnual: Boolean = false
)

data class MembershipResponseDto(
    val success: Boolean,
    val tierId: String,
    val tierTitle: String,
    val status: String,
    val expiryDate: String,
    val freeSessionsCredited: Int
)

// Court & Booking DTOs
data class CourtDto(
    val id: String,
    val name: String,
    val subtitle: String?,
    val description: String?,
    val isCovered: Boolean = true
)

data class BookingRequestDto(
    val courtId: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val durationHours: Double,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String? = null,
    val paymentMethod: String,
    val racketRentals: Int = 0,
    val wilsonBallCans: Int = 0,
    val totalAmountMWK: Long,
    val membershipTierApplied: String? = null,
    val membershipDiscountMWK: Long = 0L
)

data class BookingResponseDto(
    val id: String,
    val courtId: String,
    val courtName: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val durationHours: Double,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String? = null,
    val paymentMethod: String,
    val paymentStatus: String,
    val totalAmountMWK: Long,
    val racketRentals: Int = 0,
    val wilsonBallCans: Int = 0,
    val membershipTierApplied: String? = null,
    val membershipDiscountMWK: Long = 0L,
    val proofImageUrl: String? = null,
    val createdAt: Long? = null,
    val packageSessionsDeducted: Double = 0.0
)

data class PackageTierDto(
    val id: String,
    val name: String,
    val sessionsCount: Int,
    val priceMWK: Long,
    val discountBadge: String,
    val description: String,
    val validityDays: Int = 90,
    val perks: List<String>
)

data class PurchasePackageRequestDto(
    val customerPhone: String,
    val customerName: String,
    val tierId: String,
    val paymentMethod: String
)

data class CustomerPackageDto(
    val id: String,
    val customerPhone: String,
    val customerName: String,
    val tierId: String,
    val tierName: String,
    val totalSessions: Double,
    val remainingSessions: Double,
    val expiryDate: String
)

data class ClubEventDto(
    val id: String,
    val title: String,
    val date: String,
    val time: String,
    val courtName: String,
    val description: String,
    val isMembersOnly: Boolean,
    val priceMWK: Long,
    val maxParticipants: Int,
    val currentParticipants: Int
)

interface TigerSportApiService {
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): UserAuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): UserAuthResponseDto

    @GET("contact")
    suspend fun getContactConfig(): ContactConfigResponse

    @GET("facilities")
    suspend fun getFacilities(): FacilitiesResponse

    @GET("courts")
    suspend fun getCourts(
        @Query("facility") facility: String? = null
    ): List<CourtDto>

    @GET("courts")
    suspend fun getCourtEntities(
        @Query("facility") facility: String? = null
    ): List<CourtEntity>

    @GET("availability")
    suspend fun getAvailability(
        @Query("date") date: String,
        @Query("court_id") courtId: String? = null
    ): AvailabilityResponse

    @POST("pricing/calculate")
    suspend fun calculatePrice(
        @Body request: CalculatePriceRequest
    ): CalculatePriceResponse

    @GET("bookings")
    suspend fun getBookings(
        @Query("date") date: String? = null,
        @Query("courtId") courtId: String? = null
    ): List<BookingResponseDto>

    @GET("bookings/my")
    suspend fun getMyBookings(
        @Query("phone") phone: String
    ): List<BookingResponseDto>

    @POST("bookings")
    suspend fun createBooking(
        @Body request: BookingRequestDto
    ): BookingResponseDto

    @Multipart
    @POST("bookings/{id}/proof")
    suspend fun uploadProof(
        @Path("id") bookingId: String,
        @Part file: MultipartBody.Part
    ): BookingResponseDto

    @GET("packages")
    suspend fun getPackageTiers(): List<PackageTierDto>

    @GET("packages")
    suspend fun getPackageProducts(): List<PackageProductEntity>

    @POST("packages/purchase")
    suspend fun purchasePackage(
        @Body request: PurchasePackageRequestDto
    ): CustomerPackageDto

    @GET("packages/balance")
    suspend fun getPackageBalance(
        @Query("phone") phone: String
    ): CustomerPackageDto?

    @GET("memberships")
    suspend fun getMembershipProducts(): List<MembershipProductEntity>

    @POST("memberships/subscribe")
    suspend fun subscribeMembership(
        @Body request: SubscribeMembershipRequestDto
    ): MembershipResponseDto

    @GET("events")
    suspend fun getClubEvents(): List<ClubEventDto>
}

object ApiClientProvider {
    const val DEFAULT_BASE_URL = "https://ais-pre-lcawxmkxoxoxhzu623o5xc-379984915711.europe-west1.run.app/api/"
    const val DEV_BASE_URL = "https://ais-dev-lcawxmkxoxoxhzu623o5xc-379984915711.europe-west1.run.app/api/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    fun createService(baseUrl: String = DEFAULT_BASE_URL): TigerSportApiService {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val retrofit = Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        return retrofit.create(TigerSportApiService::class.java)
    }
}
