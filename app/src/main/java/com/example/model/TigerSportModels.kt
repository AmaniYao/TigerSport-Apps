package com.example.model

import java.text.NumberFormat
import java.util.Locale

fun formatMWK(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return "MWK ${formatter.format(amount)}"
}

enum class FacilityType(val id: String, val displayName: String, val tagline: String) {
    PADEL("PADEL", "Padel", "3 Championship Courts • 2 Covered & 1 Open"),
    MULTIPURPOSE("MULTIPURPOSE", "Multipurpose", "Floodlit Arena • Futsal, Basketball, Tennis")
}

data class ContactConfig(
    val hotlinePhone: String = "+265981150000",
    val whatsappNumber: String = "+265981150000",
    val whatsappPrefillMessage: String = "Hi Tiger Sports, I want to book a court."
)

data class Court(
    val id: String,
    val name: String,
    val facility: FacilityType = FacilityType.PADEL,
    val subtitle: String,
    val description: String,
    val isCovered: Boolean
) {
    val isMultipurpose: Boolean
        get() = facility == FacilityType.MULTIPURPOSE
}

enum class DayType(val displayName: String) {
    WEEKDAY("Mon – Fri Weekday"),
    WEEKEND("Saturday Weekend"),
    SUNDAY_FAMILY("Sunday Family")
}

data class TimeSlot(
    val startTime: String, // e.g. "07:00", "07:30"
    val endTime: String,   // e.g. "07:30", "08:00"
    val isPeak: Boolean,   // 17:00 and onwards (Evening)
    val isAvailable: Boolean = true,
    val bookedBy: String? = null
)

enum class PaymentMethod(val displayName: String) {
    ONLINE_AIRTEL("Airtel Money"),
    ONLINE_MPAMBA("TNM Mpamba"),
    VENUE("Pay at Venue"),
    PACKAGE("Package Sessions")
}

enum class PaymentStatus(val displayName: String) {
    PENDING_VERIFICATION("Pending Verification"),
    PENDING_VENUE_PAYMENT("Pay at Venue"),
    PAID("Confirmed & Paid"),
    REJECTED("Payment Rejected"),
    CANCELLED("Cancelled")
}

data class AddOns(
    val racketRentals: Int = 0, // MWK 5,000 once per booking (Padel only)
    val wilsonBallCans: Int = 0  // MWK 50,000 once per booking (Wilson Pro Padel 3-ball can)
) {
    fun calculateGrossTotal(): Long {
        val racketsCost = if (racketRentals > 0) 5000L * racketRentals else 0L
        val ballsCost = if (wilsonBallCans > 0) 50000L * wilsonBallCans else 0L
        return racketsCost + ballsCost
    }
}

enum class MembershipLevel(
    val id: String,
    val title: String,
    val monthlyPriceMWK: Long,
    val discountPercent: Int,
    val advanceBookingDays: Int,
    val freeRackets: Boolean,
    val freeWilsonBalls: Boolean,
    val freeSessionsPerMonth: Int,
    val memberOnlyEvents: Boolean
) {
    GUEST(
        id = "guest",
        title = "Guest Player",
        monthlyPriceMWK = 0L,
        discountPercent = 0,
        advanceBookingDays = 3,
        freeRackets = false,
        freeWilsonBalls = false,
        freeSessionsPerMonth = 0,
        memberOnlyEvents = false
    ),
    PLAY(
        id = "play",
        title = "Play Member",
        monthlyPriceMWK = 35000L,
        discountPercent = 10,
        advanceBookingDays = 7,
        freeRackets = false,
        freeWilsonBalls = false,
        freeSessionsPerMonth = 0,
        memberOnlyEvents = false
    ),
    CLUB(
        id = "club",
        title = "Club Member",
        monthlyPriceMWK = 75000L,
        discountPercent = 15,
        advanceBookingDays = 10,
        freeRackets = true,
        freeWilsonBalls = false,
        freeSessionsPerMonth = 1,
        memberOnlyEvents = true
    ),
    ELITE_PRO(
        id = "elite_pro",
        title = "Elite Pro Member",
        monthlyPriceMWK = 140000L,
        discountPercent = 20,
        advanceBookingDays = 14,
        freeRackets = true,
        freeWilsonBalls = true,
        freeSessionsPerMonth = 2,
        memberOnlyEvents = true
    )
}

enum class MembershipStatus(val displayName: String) {
    ACTIVE("Active"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled")
}

data class UserAccount(
    val id: String,
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val membershipLevel: MembershipLevel = MembershipLevel.GUEST,
    val membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    val membershipExpiryDate: String? = null,
    val freeSessionsRemainingThisMonth: Int = 0,
    val totalBookingsCount: Int = 0
)

data class PriceBreakdown(
    val dayHours: Double,
    val dayRateHourly: Long,
    val daySubtotal: Long,
    val peakHours: Double,
    val peakRateHourly: Long,
    val peakSubtotal: Long,
    val courtGrossTotal: Long,
    val membershipDiscountPercent: Int,
    val membershipDiscountAmount: Long,
    val courtNetTotal: Long,
    val addOnsGrossTotal: Long,
    val addOnsWaiverAmount: Long,
    val addOnsNetTotal: Long,
    val grandTotal: Long,
    val dayType: DayType,
    val isCovered: Boolean,
    val courtType: String = "COVERED",
    val membershipApplied: String? = null
)

data class Booking(
    val id: String,
    val courtId: String,
    val courtName: String,
    val facility: FacilityType = FacilityType.PADEL,
    val date: String, // "YYYY-MM-DD"
    val startTime: String, // "17:00"
    val endTime: String, // "18:30"
    val durationHours: Double,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String? = null,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val totalAmountMWK: Long,
    val addOns: AddOns = AddOns(),
    val membershipTierApplied: String? = null,
    val membershipDiscountMWK: Long = 0L,
    val proofImageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val packageSessionsDeducted: Double = 0.0,
    val rejectionReason: String? = null
)

data class PackageTier(
    val id: String,
    val name: String,
    val sessionsCount: Int, // 1 session = 1 hour court time
    val priceMWK: Long,
    val discountBadge: String,
    val description: String,
    val validityDays: Int = 90,
    val perks: List<String>
)

data class CustomerPackage(
    val id: String,
    val customerPhone: String,
    val customerName: String,
    val tierId: String,
    val tierName: String,
    val totalSessions: Double,
    val remainingSessions: Double,
    val expiryDate: String,
    val purchasedAt: Long = System.currentTimeMillis()
)

data class ClubEvent(
    val id: String,
    val title: String,
    val date: String,
    val time: String,
    val courtName: String,
    val facility: FacilityType = FacilityType.PADEL,
    val description: String,
    val isMembersOnly: Boolean,
    val priceMWK: Long,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val isUserRegistered: Boolean = false
)

data class RateCard(
    // COVERED PADEL (Courts 1 & 2): Weekday 50k/80k · Weekend 70k/80k · Sunday Family 40k/50k
    val coveredWeekdayDay: Long = 50000L,
    val coveredWeekdayEvening: Long = 80000L,
    val coveredWeekendDay: Long = 70000L,
    val coveredWeekendEvening: Long = 80000L,
    val coveredSundayDay: Long = 40000L,
    val coveredSundayEvening: Long = 50000L,

    // OPEN PADEL (Court 3): Weekday 40k/80k · Weekend 60k/80k · Sunday Family 30k/40k
    val openWeekdayDay: Long = 40000L,
    val openWeekdayEvening: Long = 80000L,
    val openWeekendDay: Long = 60000L,
    val openWeekendEvening: Long = 80000L,
    val openSundayDay: Long = 30000L,
    val openSundayEvening: Long = 40000L,

    // MULTIPURPOSE: Weekday 35k/60k · Weekend 50k/60k · Sunday Family 25k/35k
    val multipurposeWeekdayDay: Long = 35000L,
    val multipurposeWeekdayEvening: Long = 60000L,
    val multipurposeWeekendDay: Long = 50000L,
    val multipurposeWeekendEvening: Long = 60000L,
    val multipurposeSundayDay: Long = 25000L,
    val multipurposeSundayEvening: Long = 35000L,

    // Add-ons (Padel only)
    val racketRentalPrice: Long = 5000L,
    val wilsonBallCanPrice: Long = 50000L,

    val eveningSplitHour: Int = 17,
    val openingHour: Int = 0,
    val closingHour: Int = 24
)
