package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.api.*
import com.example.data.firebase.FirestoreSyncManager
import com.example.data.local.*
import com.example.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class TigerSportRepository(
    private val context: Context,
    private val database: TigerSportDatabase = TigerSportDatabase.getDatabase(context)
) {
    val firestoreSyncManager = FirestoreSyncManager(context)
    private var apiBaseUrl: String = ApiClientProvider.DEFAULT_BASE_URL
    private var apiService: TigerSportApiService = ApiClientProvider.createService(apiBaseUrl)

    val rateCard = RateCard()

    val courts: List<Court> = listOf(
        Court(
            id = "court-1",
            name = "Court 1 - Covered Pro",
            facility = FacilityType.PADEL,
            subtitle = "Covered • Championship Panoramic",
            description = "Protected against direct weather with architectural membrane canopy, 12mm panoramic glass, Mondo Supercourt XN turf, and full evening competition floodlighting.",
            isCovered = true
        ),
        Court(
            id = "court-2",
            name = "Court 2 - Covered Standard",
            facility = FacilityType.PADEL,
            subtitle = "Covered • All-Weather Glass",
            description = "High-grade covered padel court with textured turf, excellent bounce absorption, zero wind/rain interference, and tournament-grade LED fixtures.",
            isCovered = true
        ),
        Court(
            id = "court-3",
            name = "Court 3 - Open Sky",
            facility = FacilityType.PADEL,
            subtitle = "Open • Outdoor Panorama",
            description = "Open-air panoramic court for authentic outdoor play under the sun and evening stars, with competition wire mesh perimeter and 8-lamp floodlighting.",
            isCovered = false
        ),
        Court(
            id = "court-mp-1",
            name = "Multipurpose Court 1",
            facility = FacilityType.MULTIPURPOSE,
            subtitle = "Multipurpose • Floodlit Arena",
            description = "Professional multi-sport hardcourt suitable for Futsal, Basketball, Tennis, Volleyball, and Group Fitness with high-lumen floodlights.",
            isCovered = false
        )
    )

    init {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                firestoreSyncManager.ensureInitialDataSeeded(courts)
                firestoreSyncManager.startListeningToBookings(
                    onBookingReceived = { booking ->
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val prevBooking = database.bookingDao().getBookingById(booking.id)
                                database.bookingDao().insertBooking(booking.toEntity())
                                if (prevBooking != null && prevBooking.paymentStatus != booking.paymentStatus.name) {
                                    if (booking.paymentStatus == PaymentStatus.PAID) {
                                        com.example.util.TigerSportNotificationManager.showBookingConfirmedNotification(context, booking)
                                    } else if (booking.paymentStatus == PaymentStatus.CANCELLED) {
                                        com.example.util.TigerSportNotificationManager.showBookingCancelledNotification(context, booking)
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("TigerSportRepository", "Error storing synced booking: ${e.message}")
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                Log.w("TigerSportRepository", "Firestore initialization non-fatal warning: ${e.message}")
            }
        }
    }

    private val _contactConfig = MutableStateFlow(ContactConfig())
    val contactConfig: StateFlow<ContactConfig> = _contactConfig.asStateFlow()

    suspend fun refreshContactConfig() {
        try {
            val response = apiService.getContactConfig()
            _contactConfig.value = ContactConfig(
                hotlinePhone = response.hotlinePhone,
                whatsappNumber = response.whatsappNumber,
                whatsappPrefillMessage = response.whatsappPrefillMessage
            )
        } catch (_: Exception) {
            // Keep default seed config
        }
    }

    val packageTiers: List<PackageTier> = listOf(
        PackageTier(
            id = "starter-5",
            name = "Starter 5-Pack",
            sessionsCount = 5,
            priceMWK = 190000L,
            discountBadge = "Save 10%",
            description = "5 court sessions valid 90 days across all courts. 1 session = 1 hour.",
            validityDays = 90,
            perks = listOf("5 x 1-hour court sessions", "Valid Covered & Open courts", "Peak & daytime valid", "90-day validity")
        ),
        PackageTier(
            id = "club-10",
            name = "Club 10-Pack",
            sessionsCount = 10,
            priceMWK = 360000L,
            discountBadge = "Save 15%",
            description = "10 court sessions for regular doubles players and teams.",
            validityDays = 90,
            perks = listOf("10 x 1-hour court sessions", "Priority booking", "Sharable with friends", "90-day validity")
        ),
        PackageTier(
            id = "pro-20",
            name = "Pro 20-Pack",
            sessionsCount = 20,
            priceMWK = 680000L,
            discountBadge = "Save 20%",
            description = "20 court sessions for avid players and frequent weekly matches.",
            validityDays = 90,
            perks = listOf("20 x 1-hour court sessions", "Peak hours guaranteed", "1 Free racket rental", "90-day validity")
        ),
        PackageTier(
            id = "vip-30",
            name = "VIP 30-Pack",
            sessionsCount = 30,
            priceMWK = 950000L,
            discountBadge = "Save 25%",
            description = "30 court sessions offering maximum value for tournament training and clinics.",
            validityDays = 90,
            perks = listOf("30 x 1-hour court sessions", "VIP tournament entry waiver", "1 Free Wilson ball can", "90-day validity")
        )
    )

    val clubEvents: List<ClubEvent> = listOf(
        ClubEvent(
            id = "event-1",
            title = "Friday Night Americano Social",
            date = "2026-10-02",
            time = "18:00 – 21:00",
            courtName = "Courts 1 & 2 (Covered)",
            description = "Fast-paced, fun round-robin social tournament. Meet new padel partners, play multiple mini-matches, drinks & DJ on the terrace.",
            isMembersOnly = false,
            priceMWK = 15000L,
            maxParticipants = 16,
            currentParticipants = 12
        ),
        ClubEvent(
            id = "event-2",
            title = "Sunday Family Padel & Brunch",
            date = "2026-10-04",
            time = "09:00 – 12:00",
            courtName = "Court 3 (Open)",
            description = "Family-friendly clinic and games. Kids and beginners play with coach supervision while parents enjoy court play and club refreshments.",
            isMembersOnly = false,
            priceMWK = 10000L,
            maxParticipants = 12,
            currentParticipants = 8
        ),
        ClubEvent(
            id = "event-3",
            title = "Tiger Sports Club Members Championship",
            date = "2026-10-10",
            time = "14:00 – 20:00",
            courtName = "All 3 Courts",
            description = "Exclusive tournament for Club and Elite Pro members. Trophies, pro-shop vouchers, and ranking points.",
            isMembersOnly = true,
            priceMWK = 0L,
            maxParticipants = 24,
            currentParticipants = 18
        ),
        ClubEvent(
            id = "event-4",
            title = "Elite Pro Masterclass: Bandeja & Vibora",
            date = "2026-10-14",
            time = "17:30 – 19:30",
            courtName = "Court 1 (Covered)",
            description = "Advanced tactical workshop focusing on overheads and glass transitions with certified head coach.",
            isMembersOnly = true,
            priceMWK = 25000L,
            maxParticipants = 8,
            currentParticipants = 5
        )
    )

    // Pre-seed demo user account & sample bookings if database is empty
    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val todayStr = getTodayDateString()

        // Seed demo member account
        val demoUser = database.userAccountDao().getUserSync("+265 99 876 5432")
        if (demoUser == null) {
            database.userAccountDao().insertUser(
                UserAccountEntity(
                    phone = "+265 99 876 5432",
                    fullName = "Chimwemwe Phiri",
                    email = "chimwemwe@gmail.com",
                    membershipLevel = MembershipLevel.CLUB.name,
                    membershipStatus = MembershipStatus.ACTIVE.name,
                    membershipExpiryDate = "2026-12-31",
                    freeSessionsRemaining = 1,
                    createdAt = System.currentTimeMillis() - 86400000L * 15
                )
            )

            // Seed active package
            database.customerPackageDao().insertPackage(
                CustomerPackageEntity(
                    id = "PKG-SEED-01",
                    customerPhone = "+265 99 876 5432",
                    customerName = "Chimwemwe Phiri",
                    tierId = "club-10",
                    tierName = "Club 10-Pack",
                    totalSessions = 10.0,
                    remainingSessions = 7.5,
                    expiryDate = "2026-12-31",
                    purchasedAt = System.currentTimeMillis() - 86400000L * 10
                )
            )

            // Seed sample bookings
            database.bookingDao().insertBooking(
                BookingEntity(
                    id = "TS-2609-1021",
                    courtId = "court-1",
                    courtName = "Court 1 - Covered Pro",
                    date = todayStr,
                    startTime = "17:00",
                    endTime = "18:30",
                    durationHours = 1.5,
                    customerName = "Chimwemwe Phiri",
                    customerPhone = "+265 99 876 5432",
                    customerEmail = "chimwemwe@gmail.com",
                    paymentMethod = PaymentMethod.ONLINE_AIRTEL.name,
                    paymentStatus = PaymentStatus.PAID.name,
                    totalAmountMWK = 102000L,
                    racketRentals = 0,
                    wilsonBallCans = 0,
                    membershipTierApplied = MembershipLevel.CLUB.title,
                    membershipDiscountMWK = 18000L,
                    proofImageUri = null,
                    createdAt = System.currentTimeMillis() - 3600000L,
                    packageSessionsDeducted = 0.0,
                    rejectionReason = null
                )
            )

            database.bookingDao().insertBooking(
                BookingEntity(
                    id = "TS-2609-1022",
                    courtId = "court-3",
                    courtName = "Court 3 - Open Sky",
                    date = todayStr,
                    startTime = "09:00",
                    endTime = "10:30",
                    durationHours = 1.5,
                    customerName = "Thoko Banda",
                    customerPhone = "+265 88 123 4567",
                    customerEmail = "thoko@gmail.com",
                    paymentMethod = PaymentMethod.ONLINE_MPAMBA.name,
                    paymentStatus = PaymentStatus.PENDING_VERIFICATION.name,
                    totalAmountMWK = 60000L,
                    racketRentals = 2,
                    wilsonBallCans = 0,
                    membershipTierApplied = null,
                    membershipDiscountMWK = 0L,
                    proofImageUri = "android.resource://${context.packageName}/drawable/ic_tiger_sport",
                    createdAt = System.currentTimeMillis() - 1800000L,
                    packageSessionsDeducted = 0.0,
                    rejectionReason = null
                )
            )
        }
    }

    // Determine DayType: Mon-Fri Weekday, Sat Weekend, Sun Sunday Family
    fun getDayType(dateStr: String): DayType {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = sdf.parse(dateStr) ?: return DayType.WEEKDAY
            val cal = Calendar.getInstance().apply { time = d }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SATURDAY -> DayType.WEEKEND
                Calendar.SUNDAY -> DayType.SUNDAY_FAMILY
                else -> DayType.WEEKDAY
            }
        } catch (e: Exception) {
            DayType.WEEKDAY
        }
    }

    // Rate resolution for a court and day type
    private fun getRatesForCourt(court: Court, dayType: DayType): Pair<Long, Long> {
        return if (court.facility == FacilityType.MULTIPURPOSE || court.isMultipurpose) {
            when (dayType) {
                DayType.WEEKDAY -> Pair(rateCard.multipurposeWeekdayDay, rateCard.multipurposeWeekdayEvening)
                DayType.WEEKEND -> Pair(rateCard.multipurposeWeekendDay, rateCard.multipurposeWeekendEvening)
                DayType.SUNDAY_FAMILY -> Pair(rateCard.multipurposeSundayDay, rateCard.multipurposeSundayEvening)
            }
        } else if (court.isCovered) {
            when (dayType) {
                DayType.WEEKDAY -> Pair(rateCard.coveredWeekdayDay, rateCard.coveredWeekdayEvening)
                DayType.WEEKEND -> Pair(rateCard.coveredWeekendDay, rateCard.coveredWeekendEvening)
                DayType.SUNDAY_FAMILY -> Pair(rateCard.coveredSundayDay, rateCard.coveredSundayEvening)
            }
        } else {
            when (dayType) {
                DayType.WEEKDAY -> Pair(rateCard.openWeekdayDay, rateCard.openWeekdayEvening)
                DayType.WEEKEND -> Pair(rateCard.openWeekendDay, rateCard.openWeekendEvening)
                DayType.SUNDAY_FAMILY -> Pair(rateCard.openSundayDay, rateCard.openSundayEvening)
            }
        }
    }

    // Pricing calculation incorporating:
    // - Padel Covered vs Padel Open vs Multipurpose court
    // - Weekday vs Weekend vs Sunday Family
    // - 17:00 Split pricing (Day vs Evening)
    // - Active Membership discount % & free add-ons
    // - Add-ons strictly Padel only (Rackets, Wilson balls)
    fun calculatePricing(
        court: Court,
        date: String,
        startTime: String,
        durationHours: Double,
        addOns: AddOns,
        userAccount: UserAccount?
    ): PriceBreakdown {
        val dayType = getDayType(date)
        val (dayRate, eveningRate) = getRatesForCourt(court, dayType)

        val startParts = startTime.split(":").map { it.toInt() }
        val startDecimal = startParts[0] + (startParts[1] / 60.0)
        val endDecimal = startDecimal + durationHours
        val splitPoint = rateCard.eveningSplitHour.toDouble() // 17:00

        var dayHours = 0.0
        var peakHours = 0.0

        if (endDecimal <= splitPoint) {
            dayHours = durationHours
        } else if (startDecimal >= splitPoint) {
            peakHours = durationHours
        } else {
            dayHours = splitPoint - startDecimal
            peakHours = endDecimal - splitPoint
        }

        val daySubtotal = (dayHours * dayRate).toLong()
        val peakSubtotal = (peakHours * eveningRate).toLong()
        val courtGrossTotal = daySubtotal + peakSubtotal

        // Membership benefit application
        val isMemberActive = userAccount != null &&
                userAccount.membershipStatus == MembershipStatus.ACTIVE &&
                userAccount.membershipLevel != MembershipLevel.GUEST

        val discountPercent = if (isMemberActive) userAccount.membershipLevel.discountPercent else 0
        val discountAmount = (courtGrossTotal * discountPercent) / 100
        val courtNetTotal = courtGrossTotal - discountAmount

        // Add-ons calculation (strictly Padel only)
        val isPadel = court.facility == FacilityType.PADEL && !court.isMultipurpose
        val racketsGross = if (isPadel && addOns.racketRentals > 0) rateCard.racketRentalPrice * addOns.racketRentals else 0L
        val ballsGross = if (isPadel && addOns.wilsonBallCans > 0) rateCard.wilsonBallCanPrice * addOns.wilsonBallCans else 0L
        val addOnsGross = racketsGross + ballsGross

        var addOnsWaiver = 0L
        if (isMemberActive && isPadel) {
            if (userAccount.membershipLevel.freeRackets) {
                addOnsWaiver += racketsGross
            }
            if (userAccount.membershipLevel.freeWilsonBalls) {
                addOnsWaiver += ballsGross
            }
        }
        val addOnsNet = (addOnsGross - addOnsWaiver).coerceAtLeast(0L)
        val grandTotal = courtNetTotal + addOnsNet

        return PriceBreakdown(
            dayHours = dayHours,
            dayRateHourly = dayRate,
            daySubtotal = daySubtotal,
            peakHours = peakHours,
            peakRateHourly = eveningRate,
            peakSubtotal = peakSubtotal,
            courtGrossTotal = courtGrossTotal,
            membershipDiscountPercent = discountPercent,
            membershipDiscountAmount = discountAmount,
            courtNetTotal = courtNetTotal,
            addOnsGrossTotal = addOnsGross,
            addOnsWaiverAmount = addOnsWaiver,
            addOnsNetTotal = addOnsNet,
            grandTotal = grandTotal,
            dayType = dayType,
            isCovered = court.isCovered,
            courtType = if (court.facility == FacilityType.MULTIPURPOSE) "MULTIPURPOSE" else if (court.isCovered) "COVERED" else "OPEN",
            membershipApplied = if (isMemberActive) userAccount.membershipLevel.title else null
        )
    }

    // Time slot generation: 07:00 to 21:00 (last start allows finish by 22:00)
    fun generateDailyTimeSlots(
        courtId: String,
        date: String,
        existingBookings: List<Booking>
    ): List<TimeSlot> {
        val slots = mutableListOf<TimeSlot>()
        val bookingsOnCourt = existingBookings.filter {
            it.courtId == courtId && it.date == date && it.paymentStatus != PaymentStatus.CANCELLED && it.paymentStatus != PaymentStatus.REJECTED
        }

        val isToday = (date == getTodayDateString())
        val calendarNow = Calendar.getInstance()
        val currentTotalMinutes = calendarNow.get(Calendar.HOUR_OF_DAY) * 60 + calendarNow.get(Calendar.MINUTE)

        var currentMinutes = rateCard.openingHour * 60 // 07:00
        val endMinutes = rateCard.closingHour * 60    // 21:30 (finishes by 22:00)

        while (currentMinutes < endMinutes) {
            // When booking for today, filter out times that have already passed (e.g. at 13:30, show only from 13:30 onwards)
            if (isToday && currentMinutes < currentTotalMinutes) {
                currentMinutes += 30
                continue
            }

            val startH = currentMinutes / 60
            val startM = currentMinutes % 60
            val nextMinutes = currentMinutes + 30
            val endH = nextMinutes / 60
            val endM = nextMinutes % 60

            val startStr = String.format(Locale.US, "%02d:%02d", startH, startM)
            val endStr = String.format(Locale.US, "%02d:%02d", endH, endM)
            val isPeak = startH >= rateCard.eveningSplitHour

            val conflictingBooking = bookingsOnCourt.find { b ->
                val bStart = timeToMinutes(b.startTime)
                val bEnd = timeToMinutes(b.endTime)
                currentMinutes >= bStart && currentMinutes < bEnd
            }

            slots.add(
                TimeSlot(
                    startTime = startStr,
                    endTime = endStr,
                    isPeak = isPeak,
                    isAvailable = (conflictingBooking == null),
                    bookedBy = conflictingBooking?.customerName
                )
            )
            currentMinutes += 30
        }
        return slots
    }

    fun isRangeAvailable(
        courtId: String,
        date: String,
        startTime: String,
        durationHours: Double,
        existingBookings: List<Booking>
    ): Boolean {
        val startMin = timeToMinutes(startTime)
        val endMin = startMin + (durationHours * 60).toInt()

        val isToday = (date == getTodayDateString())
        if (isToday) {
            val calendarNow = Calendar.getInstance()
            val currentTotalMinutes = calendarNow.get(Calendar.HOUR_OF_DAY) * 60 + calendarNow.get(Calendar.MINUTE)
            if (startMin < currentTotalMinutes) {
                return false
            }
        }

        val courtBookings = existingBookings.filter {
            it.courtId == courtId && it.date == date && it.paymentStatus != PaymentStatus.CANCELLED && it.paymentStatus != PaymentStatus.REJECTED
        }

        return courtBookings.none { b ->
            val bStart = timeToMinutes(b.startTime)
            val bEnd = timeToMinutes(b.endTime)
            startMin < bEnd && endMin > bStart
        }
    }

    // Flows
    fun getAllBookingsFlow(): Flow<List<Booking>> {
        return database.bookingDao().getAllBookings().map { list ->
            list.map { it.toDomain() }
        }
    }

    fun getCustomerBookingsFlow(phone: String): Flow<List<Booking>> {
        val clean = cleanPhoneNumber(phone)
        return database.bookingDao().getBookingsForCustomer(clean).map { list ->
            list.map { it.toDomain() }
        }
    }

    fun getCustomerPackageFlow(phone: String): Flow<CustomerPackage?> {
        val clean = cleanPhoneNumber(phone)
        return database.customerPackageDao().getActivePackage(clean).map { it?.toDomain() }
    }

    fun getUserAccountFlow(phone: String): Flow<UserAccount?> {
        val clean = cleanPhoneNumber(phone)
        return database.userAccountDao().getUserFlow(clean).map { it?.toDomain() }
    }

    suspend fun getUserAccountSync(phone: String): UserAccount? = withContext(Dispatchers.IO) {
        val clean = cleanPhoneNumber(phone)
        database.userAccountDao().getUserSync(clean)?.toDomain()
    }

    // Register / Login customer account
    suspend fun registerOrUpdateAccount(
        fullName: String,
        phone: String,
        email: String? = null,
        membershipLevel: MembershipLevel = MembershipLevel.GUEST
    ): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            val clean = cleanPhoneNumber(phone)
            val existing = database.userAccountDao().getUserSync(clean)
            val entity = if (existing != null) {
                existing.copy(
                    fullName = fullName.trim(),
                    email = email?.trim() ?: existing.email
                )
            } else {
                UserAccountEntity(
                    phone = clean,
                    fullName = fullName.trim(),
                    email = email?.trim(),
                    membershipLevel = membershipLevel.name,
                    membershipStatus = MembershipStatus.ACTIVE.name,
                    membershipExpiryDate = if (membershipLevel != MembershipLevel.GUEST) "2026-12-31" else null,
                    freeSessionsRemaining = membershipLevel.freeSessionsPerMonth,
                    createdAt = System.currentTimeMillis()
                )
            }
            database.userAccountDao().insertUser(entity)

            try {
                apiService.register(
                    RegisterRequestDto(fullName = fullName, phone = clean, email = email)
                )
            } catch (ignored: Exception) {}

            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Subscribe / Renew Membership
    suspend fun subscribeMembership(
        phone: String,
        tier: MembershipLevel,
        paymentMethod: PaymentMethod
    ): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            val clean = cleanPhoneNumber(phone)
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, 30) // 1 month validity
            val expiryDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

            database.userAccountDao().updateMembership(
                phone = clean,
                level = tier.name,
                expiry = expiryDate,
                freeSessions = tier.freeSessionsPerMonth
            )

            try {
                firestoreSyncManager.saveCustomerMembership(
                    id = "mem-$clean",
                    phone = clean,
                    tier = tier.title,
                    validUntil = expiryDate
                )
            } catch (e: Exception) {
                Log.e("TigerSportRepository", "Error syncing membership to Firestore: ${e.message}")
            }

            try {
                apiService.subscribeMembership(
                    SubscribeMembershipRequestDto(
                        phone = clean,
                        tierId = tier.id,
                        paymentMethod = paymentMethod.name
                    )
                )
            } catch (ignored: Exception) {}

            val updated = database.userAccountDao().getUserSync(clean)
            if (updated != null) {
                Result.success(updated.toDomain())
            } else {
                Result.failure(Exception("Account not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Create booking
    suspend fun createBooking(
        court: Court,
        date: String,
        startTime: String,
        durationHours: Double,
        customerName: String,
        customerPhone: String,
        customerEmail: String? = null,
        paymentMethod: PaymentMethod,
        addOns: AddOns,
        userAccount: UserAccount?,
        proofImageUri: String? = null
    ): Result<Booking> = withContext(Dispatchers.IO) {
        try {
            val pricing = calculatePricing(court, date, startTime, durationHours, addOns, userAccount)
            val startMin = timeToMinutes(startTime)
            val endMin = startMin + (durationHours * 60).toInt()
            val endH = endMin / 60
            val endM = endMin % 60
            val endTime = String.format(Locale.US, "%02d:%02d", endH, endM)

            val bookingId = "TS-${SimpleDateFormat("yyMMdd", Locale.US).format(Date())}-${(1000..9999).random()}"
            val cleanPhone = cleanPhoneNumber(customerPhone)

            var sessionsDeducted = 0.0
            val initialStatus = when (paymentMethod) {
                PaymentMethod.ONLINE_AIRTEL, PaymentMethod.ONLINE_MPAMBA -> PaymentStatus.PENDING_VERIFICATION
                PaymentMethod.VENUE -> PaymentStatus.PENDING_VENUE_PAYMENT
                PaymentMethod.PACKAGE -> {
                    // Check package balance
                    val activePkg = database.customerPackageDao().getActivePackageSync(cleanPhone)
                    if (activePkg == null || activePkg.remainingSessions < durationHours) {
                        return@withContext Result.failure(
                            Exception("Insufficient package balance. Available: ${activePkg?.remainingSessions ?: 0} hours, Required: $durationHours hours.")
                        )
                    }
                    sessionsDeducted = durationHours
                    database.customerPackageDao().deductSessions(activePkg.id, durationHours)
                    PaymentStatus.PAID
                }
            }

            val newBooking = Booking(
                id = bookingId,
                courtId = court.id,
                courtName = court.name,
                date = date,
                startTime = startTime,
                endTime = endTime,
                durationHours = durationHours,
                customerName = customerName.trim(),
                customerPhone = cleanPhone,
                customerEmail = customerEmail?.trim(),
                paymentMethod = paymentMethod,
                paymentStatus = initialStatus,
                totalAmountMWK = if (paymentMethod == PaymentMethod.PACKAGE) pricing.addOnsNetTotal else pricing.grandTotal,
                addOns = addOns,
                membershipTierApplied = pricing.membershipApplied,
                membershipDiscountMWK = pricing.membershipDiscountAmount,
                proofImageUri = proofImageUri,
                createdAt = System.currentTimeMillis(),
                packageSessionsDeducted = sessionsDeducted
            )

            database.bookingDao().insertBooking(newBooking.toEntity())

            // Non-blocking background sync with Firestore and backend API for instant UI response
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    kotlinx.coroutines.withTimeoutOrNull(4000L) {
                        firestoreSyncManager.saveBookingToFirestore(newBooking)
                    }
                } catch (e: Exception) {
                    Log.w("TigerSportRepository", "Firestore background sync warning: ${e.message}")
                }

                try {
                    kotlinx.coroutines.withTimeoutOrNull(4000L) {
                        apiService.createBooking(
                            BookingRequestDto(
                                courtId = court.id,
                                date = date,
                                startTime = startTime,
                                endTime = endTime,
                                durationHours = durationHours,
                                customerName = customerName,
                                customerPhone = cleanPhone,
                                customerEmail = customerEmail,
                                paymentMethod = paymentMethod.name,
                                racketRentals = addOns.racketRentals,
                                wilsonBallCans = addOns.wilsonBallCans,
                                totalAmountMWK = newBooking.totalAmountMWK,
                                membershipTierApplied = pricing.membershipApplied,
                                membershipDiscountMWK = pricing.membershipDiscountAmount
                            )
                        )
                    }
                } catch (_: Exception) {}
            }

            // Immediately send notification for booking
            if (newBooking.paymentStatus == PaymentStatus.PAID) {
                com.example.util.TigerSportNotificationManager.showBookingConfirmedNotification(context, newBooking)
            } else if (newBooking.paymentStatus == PaymentStatus.PENDING_VERIFICATION) {
                com.example.util.TigerSportNotificationManager.showBookingPendingNotification(context, newBooking)
            }

            Result.success(newBooking)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadProof(bookingId: String, imageUri: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            database.bookingDao().updateProof(bookingId, imageUri)
            firestoreSyncManager.updatePaymentProof(bookingId, imageUri)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun purchasePackage(
        tier: PackageTier,
        customerName: String,
        customerPhone: String,
        paymentMethod: PaymentMethod
    ): Result<CustomerPackage> = withContext(Dispatchers.IO) {
        try {
            val cleanPhone = cleanPhoneNumber(customerPhone)
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, tier.validityDays) }
            val expiryDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

            val packageId = "PKG-${System.currentTimeMillis() % 1000000}"
            val entity = CustomerPackageEntity(
                id = packageId,
                customerPhone = cleanPhone,
                customerName = customerName.trim(),
                tierId = tier.id,
                tierName = tier.name,
                totalSessions = tier.sessionsCount.toDouble(),
                remainingSessions = tier.sessionsCount.toDouble(),
                expiryDate = expiryDate,
                purchasedAt = System.currentTimeMillis()
            )
            database.customerPackageDao().insertPackage(entity)

            try {
                firestoreSyncManager.saveCustomerPackage(
                    id = entity.id,
                    phone = cleanPhone,
                    packageName = tier.name,
                    sessions = tier.sessionsCount.toDouble(),
                    expiryDate = entity.expiryDate
                )
            } catch (e: Exception) {
                Log.e("TigerSportRepository", "Error syncing package to Firestore: ${e.message}")
            }

            try {
                apiService.purchasePackage(
                    PurchasePackageRequestDto(
                        customerPhone = cleanPhone,
                        customerName = customerName,
                        tierId = tier.id,
                        paymentMethod = paymentMethod.name
                    )
                )
            } catch (ignored: Exception) {}

            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val booking = database.bookingDao().getBookingById(bookingId)
            if (booking != null) {
                val fee = cancelBooking(
                    bookingDateTime = booking.date + " " + booking.startTime,
                    cancelRequestTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    bookingFee = booking.totalAmountMWK
                )
                if (booking.packageSessionsDeducted > 0) {
                    val activePkg = database.customerPackageDao().getActivePackageSync(booking.customerPhone)
                    if (activePkg != null) {
                        database.customerPackageDao().restoreSessions(activePkg.id, booking.packageSessionsDeducted)
                    }
                }
                database.bookingDao().updateStatus(bookingId, PaymentStatus.CANCELLED.name)
                
                // Immediately show system notification for cancellation
                com.example.util.TigerSportNotificationManager.showBookingCancelledNotification(
                    context,
                    booking.toDomain().copy(paymentStatus = PaymentStatus.CANCELLED)
                )

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        kotlinx.coroutines.withTimeoutOrNull(4000L) {
                            firestoreSyncManager.cancelBookingInFirestore(bookingId, fee)
                        }
                    } catch (e: Exception) {
                        Log.w("TigerSportRepository", "Error syncing cancellation to Firestore: ${e.message}")
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun timeToMinutes(time: String): Int {
        val parts = time.split(":").map { it.toInt() }
        return parts[0] * 60 + parts[1]
    }

    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun cleanPhoneNumber(phone: String): String {
        var p = phone.trim()
        if (!p.startsWith("+") && p.startsWith("0")) {
            p = "+265" + p.substring(1)
        } else if (!p.startsWith("+") && !p.startsWith("265")) {
            p = "+265$p"
        }
        return p
    }

    // Mapping extensions
    private fun BookingEntity.toDomain(): Booking {
        return Booking(
            id = id,
            courtId = courtId,
            courtName = courtName,
            date = date,
            startTime = startTime,
            endTime = endTime,
            durationHours = durationHours,
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            paymentMethod = try { PaymentMethod.valueOf(paymentMethod) } catch (e: Exception) { PaymentMethod.ONLINE_AIRTEL },
            paymentStatus = try { PaymentStatus.valueOf(paymentStatus) } catch (e: Exception) { PaymentStatus.PENDING_VERIFICATION },
            totalAmountMWK = totalAmountMWK,
            addOns = AddOns(racketRentals = racketRentals, wilsonBallCans = wilsonBallCans),
            membershipTierApplied = membershipTierApplied,
            membershipDiscountMWK = membershipDiscountMWK,
            proofImageUri = proofImageUri,
            createdAt = createdAt,
            packageSessionsDeducted = packageSessionsDeducted,
            rejectionReason = rejectionReason
        )
    }

    private fun Booking.toEntity(): BookingEntity {
        return BookingEntity(
            id = id,
            courtId = courtId,
            courtName = courtName,
            date = date,
            startTime = startTime,
            endTime = endTime,
            durationHours = durationHours,
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            totalAmountMWK = totalAmountMWK,
            racketRentals = addOns.racketRentals,
            wilsonBallCans = addOns.wilsonBallCans,
            membershipTierApplied = membershipTierApplied,
            membershipDiscountMWK = membershipDiscountMWK,
            proofImageUri = proofImageUri,
            createdAt = createdAt,
            packageSessionsDeducted = packageSessionsDeducted,
            rejectionReason = rejectionReason
        )
    }

    private fun CustomerPackageEntity.toDomain(): CustomerPackage {
        return CustomerPackage(
            id = id,
            customerPhone = customerPhone,
            customerName = customerName,
            tierId = tierId,
            tierName = tierName,
            totalSessions = totalSessions,
            remainingSessions = remainingSessions,
            expiryDate = expiryDate,
            purchasedAt = purchasedAt
        )
    }

    private fun UserAccountEntity.toDomain(): UserAccount {
        return UserAccount(
            id = phone,
            fullName = fullName,
            phone = phone,
            email = email,
            membershipLevel = try { MembershipLevel.valueOf(membershipLevel) } catch (e: Exception) { MembershipLevel.GUEST },
            membershipStatus = try { MembershipStatus.valueOf(membershipStatus) } catch (e: Exception) { MembershipStatus.ACTIVE },
            membershipExpiryDate = membershipExpiryDate,
            freeSessionsRemainingThisMonth = freeSessionsRemaining
        )
    }
}
