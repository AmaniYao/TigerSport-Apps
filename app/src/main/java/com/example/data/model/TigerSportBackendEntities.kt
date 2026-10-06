package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * =============================================================================
 * TIGER SPORTS PADEL BOOKING SYSTEM — KOTLIN BACKEND ENTITIES (MOSHI ANNOTATIONS)
 * Mirrors PostgreSQL/MySQL backend schema and REST API endpoints.
 * =============================================================================
 */

// =============================================================================
// 1. COURT ENTITY
// Backend table: courts
// =============================================================================
@JsonClass(generateAdapter = true)
data class CourtEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "name")
    val name: String,

    @Json(name = "facility")
    val facility: String = "PADEL",

    @Json(name = "type")
    val type: String, // "COVERED", "OPEN", "MULTIPURPOSE"

    @Json(name = "subtitle")
    val subtitle: String? = null,

    @Json(name = "description")
    val description: String? = null,

    @Json(name = "is_active")
    val isActive: Boolean = true,

    @Json(name = "display_order")
    val displayOrder: Int = 1,

    @Json(name = "created_at")
    val createdAt: String? = null
) {
    val isCovered: Boolean
        get() = type.equals("COVERED", ignoreCase = true)
    val isMultipurpose: Boolean
        get() = facility.equals("MULTIPURPOSE", ignoreCase = true) || type.equals("MULTIPURPOSE", ignoreCase = true)
}

// =============================================================================
// 2. BOOKING ENTITY
// Backend table: bookings
// =============================================================================
@JsonClass(generateAdapter = true)
data class BookingEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "court_id")
    val courtId: String,

    @Json(name = "customer_id")
    val customerId: String? = null,

    @Json(name = "customer_name")
    val customerName: String,

    @Json(name = "customer_phone")
    val customerPhone: String,

    @Json(name = "customer_email")
    val customerEmail: String? = null,

    @Json(name = "date")
    val date: String, // YYYY-MM-DD

    @Json(name = "start_time")
    val startTime: String, // HH:mm (24h)

    @Json(name = "end_time")
    val endTime: String, // HH:mm

    @Json(name = "duration_hours")
    val durationHours: Double, // min 1.0, 1.5 allowed, max 10.0

    @Json(name = "court_gross_amount")
    val courtGrossAmount: Long = 0L,

    @Json(name = "membership_discount_amount")
    val membershipDiscountAmount: Long = 0L,

    @Json(name = "add_ons_gross_amount")
    val addOnsGrossAmount: Long = 0L,

    @Json(name = "add_ons_waiver_amount")
    val addOnsWaiverAmount: Long = 0L,

    @Json(name = "total_net_amount")
    val totalNetAmount: Long = 0L,

    @Json(name = "racket_rentals")
    val racketRentals: Int = 0,

    @Json(name = "wilson_ball_cans")
    val wilsonBallCans: Int = 0,

    @Json(name = "payment_method")
    val paymentMethod: String, // "ONLINE", "VENUE", "PACKAGE"

    @Json(name = "payment_carrier")
    val paymentCarrier: String? = null, // "AIRTEL", "MPAMBA"

    @Json(name = "status")
    val status: String = "PENDING_VERIFICATION", // "PENDING_VERIFICATION", "PENDING_VENUE_PAYMENT", "PAID", "REJECTED", "CANCELLED", "EXPIRED"

    @Json(name = "proof_file_url")
    val proofFileUrl: String? = null,

    @Json(name = "package_id_used")
    val packageIdUsed: String? = null,

    @Json(name = "package_sessions_deducted")
    val packageSessionsDeducted: Double = 0.0,

    @Json(name = "membership_tier_applied")
    val membershipTierApplied: String? = null,

    @Json(name = "created_by")
    val createdBy: String = "CUSTOMER", // "CUSTOMER", "STAFF"

    @Json(name = "rejection_reason")
    val rejectionReason: String? = null,

    @Json(name = "court_name")
    val courtName: String? = null,

    @Json(name = "court_type")
    val courtType: String? = null,

    @Json(name = "created_at")
    val createdAt: String? = null,

    @Json(name = "updated_at")
    val updatedAt: String? = null
)

// =============================================================================
// 3. PACKAGE ENTITIES
// Backend tables: package_products & customer_packages
// =============================================================================

/**
 * Prepaid Package catalog tier
 * Backend table: package_products
 */
@JsonClass(generateAdapter = true)
data class PackageProductEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "name")
    val name: String,

    @Json(name = "description")
    val description: String? = null,

    @Json(name = "sessions")
    val sessions: Int, // 1 session = 1 hour court time

    @Json(name = "price_mwk")
    val priceMWK: Long,

    @Json(name = "discount_badge")
    val discountBadge: String? = null,

    @Json(name = "validity_days")
    val validityDays: Int = 90,

    @Json(name = "is_active")
    val isActive: Boolean = true,

    @Json(name = "display_order")
    val displayOrder: Int = 1,

    @Json(name = "created_at")
    val createdAt: String? = null
)

/**
 * Customer purchased package session balance
 * Backend table: customer_packages
 */
@JsonClass(generateAdapter = true)
data class CustomerPackageEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "customer_id")
    val customerId: String? = null,

    @Json(name = "customer_phone")
    val customerPhone: String,

    @Json(name = "customer_name")
    val customerName: String,

    @Json(name = "product_id")
    val productId: String,

    @Json(name = "tier_name")
    val tierName: String? = null,

    @Json(name = "sessions_total")
    val sessionsTotal: Double,

    @Json(name = "sessions_used")
    val sessionsUsed: Double = 0.0,

    @Json(name = "sessions_remaining")
    val sessionsRemaining: Double,

    @Json(name = "purchased_at")
    val purchasedAt: String? = null,

    @Json(name = "expires_at")
    val expiresAt: String,

    @Json(name = "status")
    val status: String = "ACTIVE" // "ACTIVE", "EXHAUSTED", "EXPIRED"
)

// =============================================================================
// 4. MEMBERSHIP ENTITIES
// Backend tables: membership_products & customer_memberships
// =============================================================================

/**
 * Membership Product / Tier catalog offer
 * Backend table: membership_products
 */
@JsonClass(generateAdapter = true)
data class MembershipProductEntity(
    @Json(name = "id")
    val id: String, // "guest", "play", "club", "elite_pro"

    @Json(name = "name")
    val name: String,

    @Json(name = "discount_percent")
    val discountPercent: Int = 0,

    @Json(name = "free_rackets")
    val freeRackets: Boolean = false,

    @Json(name = "free_balls")
    val freeBalls: Boolean = false,

    @Json(name = "included_sessions_per_month")
    val includedSessionsPerMonth: Int = 0,

    @Json(name = "early_booking_days")
    val earlyBookingDays: Int = 3,

    @Json(name = "member_only_events")
    val memberOnlyEvents: Boolean = false,

    @Json(name = "monthly_price_mwk")
    val monthlyPriceMWK: Long = 0L,

    @Json(name = "annual_price_mwk")
    val annualPriceMWK: Long = 0L,

    @Json(name = "is_active")
    val isActive: Boolean = true,

    @Json(name = "display_order")
    val displayOrder: Int = 1,

    @Json(name = "created_at")
    val createdAt: String? = null
)

/**
 * Customer Membership Active Subscription
 * Backend table: customer_memberships
 */
@JsonClass(generateAdapter = true)
data class CustomerMembershipEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "customer_id")
    val customerId: String,

    @Json(name = "product_id")
    val productId: String,

    @Json(name = "tier_name")
    val tierName: String? = null,

    @Json(name = "status")
    val status: String = "ACTIVE", // "ACTIVE", "EXPIRED", "CANCELLED"

    @Json(name = "starts_at")
    val startsAt: String,

    @Json(name = "expires_at")
    val expiresAt: String,

    @Json(name = "free_sessions_remaining")
    val freeSessionsRemaining: Int = 0,

    @Json(name = "discount_percent")
    val discountPercent: Int? = null,

    @Json(name = "free_rackets")
    val freeRackets: Boolean? = null,

    @Json(name = "free_balls")
    val freeBalls: Boolean? = null,

    @Json(name = "created_at")
    val createdAt: String? = null
)

// =============================================================================
// 5. CUSTOMER & AUTH ENTITIES
// Backend table: customers
// =============================================================================

@JsonClass(generateAdapter = true)
data class CustomerEntity(
    @Json(name = "id")
    val id: String,

    @Json(name = "full_name")
    val fullName: String,

    @Json(name = "phone")
    val phone: String,

    @Json(name = "email")
    val email: String? = null,

    @Json(name = "created_at")
    val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "success")
    val success: Boolean,

    @Json(name = "token")
    val token: String? = null,

    @Json(name = "customer")
    val customer: CustomerEntity? = null,

    @Json(name = "error")
    val error: String? = null
)

// =============================================================================
// 6. PRICING & AVAILABILITY DTO ENTITIES
// =============================================================================

@JsonClass(generateAdapter = true)
data class CalculatePriceRequest(
    @Json(name = "courtId")
    val courtId: String,

    @Json(name = "date")
    val date: String,

    @Json(name = "startTime")
    val startTime: String,

    @Json(name = "durationHours")
    val durationHours: Double,

    @Json(name = "racketRentals")
    val racketRentals: Int = 0,

    @Json(name = "wilsonBallCans")
    val wilsonBallCans: Int = 0,

    @Json(name = "customerPhone")
    val customerPhone: String? = null,

    @Json(name = "customerId")
    val customerId: String? = null
)

@JsonClass(generateAdapter = true)
data class PriceBreakdownEntity(
    @Json(name = "courtId")
    val courtId: String,

    @Json(name = "courtName")
    val courtName: String,

    @Json(name = "courtType")
    val courtType: String,

    @Json(name = "date")
    val date: String,

    @Json(name = "dayType")
    val dayType: String,

    @Json(name = "startTime")
    val startTime: String,

    @Json(name = "endTime")
    val endTime: String,

    @Json(name = "durationHours")
    val durationHours: Double,

    @Json(name = "dayHours")
    val dayHours: Double,

    @Json(name = "dayRateHourly")
    val dayRateHourly: Long,

    @Json(name = "daySubtotal")
    val daySubtotal: Long,

    @Json(name = "eveningHours")
    val eveningHours: Double,

    @Json(name = "eveningRateHourly")
    val eveningRateHourly: Long,

    @Json(name = "eveningSubtotal")
    val eveningSubtotal: Long,

    @Json(name = "courtGrossAmount")
    val courtGrossAmount: Long,

    @Json(name = "membershipDiscountPercent")
    val membershipDiscountPercent: Int = 0,

    @Json(name = "membershipDiscountAmount")
    val membershipDiscountAmount: Long = 0L,

    @Json(name = "courtNetAmount")
    val courtNetAmount: Long,

    @Json(name = "racketRentals")
    val racketRentals: Int = 0,

    @Json(name = "wilsonBallCans")
    val wilsonBallCans: Int = 0,

    @Json(name = "addOnsGrossAmount")
    val addOnsGrossAmount: Long = 0L,

    @Json(name = "addOnsWaiverAmount")
    val addOnsWaiverAmount: Long = 0L,

    @Json(name = "addOnsNetAmount")
    val addOnsNetAmount: Long = 0L,

    @Json(name = "totalNetAmount")
    val totalNetAmount: Long
)

@JsonClass(generateAdapter = true)
data class CalculatePriceResponse(
    @Json(name = "success")
    val success: Boolean,

    @Json(name = "pricing")
    val pricing: PriceBreakdownEntity? = null,

    @Json(name = "error")
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class TimeSlotEntity(
    @Json(name = "startTime")
    val startTime: String,

    @Json(name = "endTime")
    val endTime: String,

    @Json(name = "isAvailable")
    val isAvailable: Boolean,

    @Json(name = "isPeak")
    val isPeak: Boolean,

    @Json(name = "bookedBy")
    val bookedBy: String? = null,

    @Json(name = "bookingId")
    val bookingId: String? = null,

    @Json(name = "status")
    val status: String = "AVAILABLE"
)

@JsonClass(generateAdapter = true)
data class CourtAvailabilityEntity(
    @Json(name = "courtId")
    val courtId: String,

    @Json(name = "courtName")
    val courtName: String,

    @Json(name = "courtType")
    val courtType: String,

    @Json(name = "slots")
    val slots: List<TimeSlotEntity>
)

@JsonClass(generateAdapter = true)
data class AvailabilityResponse(
    @Json(name = "success")
    val success: Boolean,

    @Json(name = "date")
    val date: String,

    @Json(name = "courts")
    val courts: List<CourtAvailabilityEntity>? = null,

    @Json(name = "slots")
    val slots: List<TimeSlotEntity>? = null,

    @Json(name = "error")
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class ContactConfigResponse(
    @Json(name = "success")
    val success: Boolean = true,

    @Json(name = "hotline_phone")
    val hotlinePhone: String = "+265981150000",

    @Json(name = "whatsapp_number")
    val whatsappNumber: String = "+265981150000",

    @Json(name = "whatsapp_prefill_message")
    val whatsappPrefillMessage: String = "Hi Tiger Sports, I want to book a court."
)

@JsonClass(generateAdapter = true)
data class FacilityDto(
    @Json(name = "id")
    val id: String,

    @Json(name = "name")
    val name: String,

    @Json(name = "tagline")
    val tagline: String? = null,

    @Json(name = "description")
    val description: String? = null,

    @Json(name = "courtsCount")
    val courtsCount: Int = 1,

    @Json(name = "hasAddOns")
    val hasAddOns: Boolean = false
)

@JsonClass(generateAdapter = true)
data class FacilitiesResponse(
    @Json(name = "success")
    val success: Boolean = true,

    @Json(name = "facilities")
    val facilities: List<FacilityDto> = emptyList()
)
