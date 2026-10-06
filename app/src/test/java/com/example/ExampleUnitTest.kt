package com.example

import com.example.data.model.*
import com.example.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun testCoveredWeekdayPricingWithSplit() {
        val rateCard = RateCard()
        val startDecimal = 16.0 // 16:00
        val durationHours = 2.0 // until 18:00
        val splitPoint = 17.0

        val dayHours = splitPoint - startDecimal // 1.0h
        val eveningHours = (startDecimal + durationHours) - splitPoint // 1.0h

        val daySubtotal = (dayHours * rateCard.coveredWeekdayDay).toLong() // 50,000
        val eveningSubtotal = (eveningHours * rateCard.coveredWeekdayEvening).toLong() // 80,000
        val courtTotal = daySubtotal + eveningSubtotal

        assertEquals(130000L, courtTotal)
    }

    @Test
    fun testClubMembershipDiscount() {
        val courtTotal = 130000L
        val discountPercent = MembershipLevel.CLUB.discountPercent // 15%
        val discountAmount = (courtTotal * discountPercent) / 100 // 19,500
        val netTotal = courtTotal - discountAmount

        assertEquals(19500L, discountAmount)
        assertEquals(110500L, netTotal)
        assertTrue(MembershipLevel.CLUB.freeRackets)
    }

    @Test
    fun testEliteProMembershipPerks() {
        val courtTotal = 130000L
        val discountPercent = MembershipLevel.ELITE_PRO.discountPercent // 20%
        val discountAmount = (courtTotal * discountPercent) / 100 // 26,000
        val netTotal = courtTotal - discountAmount

        assertEquals(26000L, discountAmount)
        assertEquals(104000L, netTotal)
        assertTrue(MembershipLevel.ELITE_PRO.freeRackets)
        assertTrue(MembershipLevel.ELITE_PRO.freeWilsonBalls)
    }

    @Test
    fun testCourtEntityMoshiParsing() {
        val json = """
            {
                "id": "court-1",
                "name": "Court 1 - Covered Pro",
                "type": "COVERED",
                "subtitle": "Championship Canopy",
                "description": "Mondo Supercourt XN turf",
                "is_active": true,
                "display_order": 1
            }
        """.trimIndent()

        val adapter = moshi.adapter(CourtEntity::class.java)
        val court = adapter.fromJson(json)

        assertNotNull(court)
        assertEquals("court-1", court?.id)
        assertEquals("Court 1 - Covered Pro", court?.name)
        assertTrue(court?.isCovered == true)
        assertEquals(1, court?.displayOrder)
    }

    @Test
    fun testBookingEntityMoshiParsing() {
        val json = """
            {
                "id": "TS-260930-1001",
                "court_id": "court-1",
                "customer_name": "Chimwemwe Phiri",
                "customer_phone": "+265998765432",
                "date": "2026-10-02",
                "start_time": "16:00",
                "end_time": "18:00",
                "duration_hours": 2.0,
                "court_gross_amount": 130000,
                "membership_discount_amount": 19500,
                "total_net_amount": 110500,
                "racket_rentals": 2,
                "wilson_ball_cans": 0,
                "payment_method": "ONLINE",
                "status": "PAID",
                "membership_tier_applied": "Club Member"
            }
        """.trimIndent()

        val adapter = moshi.adapter(BookingEntity::class.java)
        val booking = adapter.fromJson(json)

        assertNotNull(booking)
        assertEquals("TS-260930-1001", booking?.id)
        assertEquals("court-1", booking?.courtId)
        assertEquals(2.0, booking?.durationHours ?: 0.0, 0.001)
        assertEquals(110500L, booking?.totalNetAmount)
        assertEquals("PAID", booking?.status)
        assertEquals("Club Member", booking?.membershipTierApplied)
    }

    @Test
    fun testPackageEntitiesMoshiParsing() {
        val productJson = """
            {
                "id": "club-10",
                "name": "Club 10-Pack",
                "sessions": 10,
                "price_mwk": 360000,
                "discount_badge": "Save 15%",
                "validity_days": 90,
                "is_active": true
            }
        """.trimIndent()

        val productAdapter = moshi.adapter(PackageProductEntity::class.java)
        val product = productAdapter.fromJson(productJson)

        assertNotNull(product)
        assertEquals("club-10", product?.id)
        assertEquals(10, product?.sessions)
        assertEquals(360000L, product?.priceMWK)

        val customerPkgJson = """
            {
                "id": "CP-123456",
                "customer_phone": "+265998765432",
                "customer_name": "Chimwemwe Phiri",
                "product_id": "club-10",
                "tier_name": "Club 10-Pack",
                "sessions_total": 10.0,
                "sessions_used": 2.5,
                "sessions_remaining": 7.5,
                "expires_at": "2026-12-31T23:59:59Z",
                "status": "ACTIVE"
            }
        """.trimIndent()

        val cpAdapter = moshi.adapter(CustomerPackageEntity::class.java)
        val cp = cpAdapter.fromJson(customerPkgJson)

        assertNotNull(cp)
        assertEquals(7.5, cp?.sessionsRemaining ?: 0.0, 0.001)
        assertEquals("ACTIVE", cp?.status)
    }

    @Test
    fun testMembershipEntitiesMoshiParsing() {
        val tierJson = """
            {
                "id": "club",
                "name": "Club Member",
                "discount_percent": 15,
                "free_rackets": true,
                "free_balls": false,
                "included_sessions_per_month": 1,
                "early_booking_days": 10,
                "member_only_events": true,
                "monthly_price_mwk": 75000,
                "annual_price_mwk": 750000,
                "is_active": true
            }
        """.trimIndent()

        val tierAdapter = moshi.adapter(MembershipProductEntity::class.java)
        val tier = tierAdapter.fromJson(tierJson)

        assertNotNull(tier)
        assertEquals("club", tier?.id)
        assertEquals(15, tier?.discountPercent)
        assertTrue(tier?.freeRackets == true)
        assertFalse(tier?.freeBalls == true)
        assertEquals(75000L, tier?.monthlyPriceMWK)

        val memberSubJson = """
            {
                "id": "CM-789012",
                "customer_id": "cust-01",
                "product_id": "club",
                "tier_name": "Club Member",
                "status": "ACTIVE",
                "starts_at": "2026-10-01T00:00:00Z",
                "expires_at": "2026-10-31T23:59:59Z",
                "free_sessions_remaining": 1
            }
        """.trimIndent()

        val subAdapter = moshi.adapter(CustomerMembershipEntity::class.java)
        val sub = subAdapter.fromJson(memberSubJson)

        assertNotNull(sub)
        assertEquals("ACTIVE", sub?.status)
        assertEquals(1, sub?.freeSessionsRemaining)
    }

    @Test
    fun testCancelBookingMoreThan24HoursFree() {
        val bookingFee = 100000L // 100,000 MWK
        val bookingDateTime = "2026-10-05 18:00"

        // Cancelled 26 hours before (2026-10-04 16:00)
        val cancelRequestTime = "2026-10-04 16:00"
        val charge = cancelBooking(bookingDateTime, cancelRequestTime, bookingFee)

        assertEquals(0L, charge)
    }

    @Test
    fun testCancelBookingExact24HoursFree() {
        val bookingFee = 80000L
        val bookingDateTime = "2026-10-05 18:00"

        // Cancelled exactly 24 hours before (2026-10-04 18:00)
        val cancelRequestTime = "2026-10-04 18:00"
        val charge = cancelBooking(bookingDateTime, cancelRequestTime, bookingFee)

        assertEquals(0L, charge)
    }

    @Test
    fun testCancelBookingLessThan24HoursChargesThirtyPercent() {
        val bookingFee = 100000L // 100,000 MWK
        val bookingDateTime = "2026-10-05 18:00"

        // Cancelled 23 hours and 59 minutes before (2026-10-04 18:01)
        val cancelRequestTime = "2026-10-04 18:01"
        val charge = cancelBooking(bookingDateTime, cancelRequestTime, bookingFee)

        // 30% of 100,000 = 30,000 MWK
        assertEquals(30000L, charge)
    }

    @Test
    fun testCancelBookingTwoHoursBeforeChargesThirtyPercent() {
        val bookingFee = 50000L // 50,000 MWK
        val bookingDateTime = "2026-10-05 18:00"

        // Cancelled 2 hours before (2026-10-05 16:00)
        val cancelRequestTime = "2026-10-05 16:00"
        val charge = cancelBooking(bookingDateTime, cancelRequestTime, bookingFee)

        // 30% of 50,000 = 15,000 MWK
        assertEquals(15000L, charge)
    }
}
