package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BookingScreen(
    viewModel: TigerSportViewModel,
    onNavigateToMembership: () -> Unit = {},
    onNavigateToMyBookings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedFacility by viewModel.selectedFacility.collectAsState()
    val courtsForFacility by viewModel.courtsForFacility.collectAsState()
    val selectedCourt by viewModel.selectedCourt.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedStartTime by viewModel.selectedStartTime.collectAsState()
    val selectedDuration by viewModel.selectedDurationHours.collectAsState()
    val timeSlots by viewModel.timeSlots.collectAsState()
    val addOns by viewModel.addOns.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val guestName by viewModel.guestName.collectAsState()
    val guestPhone by viewModel.guestPhone.collectAsState()
    val guestEmail by viewModel.guestEmail.collectAsState()
    val paymentMethod by viewModel.selectedPaymentMethod.collectAsState()
    val currentPricing by viewModel.currentPricing.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val lastCreatedBooking by viewModel.lastCreatedBooking.collectAsState()
    val activePackage by viewModel.customerActivePackage.collectAsState()

    var showPaymentProofDialog by remember { mutableStateOf(false) }
    var activeBookingForProof by remember { mutableStateOf<Booking?>(null) }

    // Generate upcoming 14 days
    val upcomingDays = remember {
        val list = mutableListOf<Triple<String, String, String>>()
        val cal = Calendar.getInstance()
        val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sdfDay = SimpleDateFormat("EEE", Locale.US)
        val sdfNum = SimpleDateFormat("dd MMM", Locale.US)
        for (i in 0..13) {
            val date = cal.time
            list.add(Triple(sdfIso.format(date), if (i == 0) "Today" else sdfDay.format(date), sdfNum.format(date)))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    // End time preview (e.g. 07:30 + 1.5h -> 09:00)
    val calculatedEndTime = remember(selectedStartTime, selectedDuration) {
        val parts = selectedStartTime.split(":").map { it.toInt() }
        val startMins = parts[0] * 60 + parts[1]
        val endMins = startMins + Math.round(selectedDuration * 60).toInt()
        val normalized = endMins % (24 * 60)
        String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .testTag("booking_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 120.dp) // Room for sticky bottom bar
        ) {
            Text(
                text = "Book a Court (24/7)",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                color = TigerWhite
            )
            Text(
                text = "Courts open 24 hours Monday to Sunday • Select facility, court, and time",
                style = MaterialTheme.typography.bodySmall,
                color = TigerTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // =================================================================
            // 1. FACILITY SELECTOR: Padel | Multipurpose
            // =================================================================
            Text(
                text = "1. Facility",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Padel Tab
                val isPadelSelected = (selectedFacility == FacilityType.PADEL)
                Card(
                    onClick = { viewModel.selectFacility(FacilityType.PADEL) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPadelSelected) TigerRedContainer else TigerDarkCard
                    ),
                    border = BorderStroke(1.5.dp, if (isPadelSelected) TigerRed else TigerBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("facility_padel_button")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SportsTennis,
                                contentDescription = null,
                                tint = if (isPadelSelected) TigerRed else TigerWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Padel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = TigerWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "3 Courts (Covered & Open)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPadelSelected) TigerRedLight else TigerTextSecondary
                        )
                    }
                }

                // Multipurpose Tab
                val isMultiSelected = (selectedFacility == FacilityType.MULTIPURPOSE)
                Card(
                    onClick = { viewModel.selectFacility(FacilityType.MULTIPURPOSE) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isMultiSelected) TigerRedContainer else TigerDarkCard
                    ),
                    border = BorderStroke(1.5.dp, if (isMultiSelected) TigerRed else TigerBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("facility_multipurpose_button")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SportsSoccer,
                                contentDescription = null,
                                tint = if (isMultiSelected) TigerRed else TigerWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Multipurpose",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = TigerWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Futsal, Basketball, Tennis",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isMultiSelected) TigerRedLight else TigerTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 2. COURT SELECTION
            // =================================================================
            Text(
                text = "2. Court",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            courtsForFacility.forEach { court ->
                val isSelected = (court.id == selectedCourt.id)
                Card(
                    onClick = { viewModel.selectCourt(court) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) TigerRedContainer else TigerDarkCard
                    ),
                    border = BorderStroke(1.5.dp, if (isSelected) TigerRed else TigerBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("court_card_${court.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = court.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TigerWhite
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val badgeColor = when {
                                    court.isCovered -> CourtCyan
                                    court.isMultipurpose -> CourtBlue
                                    else -> CourtOrange
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(badgeColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            court.isCovered -> "Covered"
                                            court.isMultipurpose -> "Arena"
                                            else -> "Open Sky"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeColor
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = court.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TigerTextSecondary
                            )
                        }

                        RadioButton(
                            selected = isSelected,
                            onClick = { viewModel.selectCourt(court) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = TigerRed,
                                unselectedColor = TigerBorder
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 3. DATE SELECTION
            // =================================================================
            Text(
                text = "3. Date",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(upcomingDays) { (iso, dayLabel, numLabel) ->
                    val isSelected = (iso == selectedDate)
                    Card(
                        onClick = { viewModel.selectDate(iso) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) TigerRed else TigerDarkCard
                        ),
                        border = BorderStroke(1.dp, if (isSelected) TigerRed else TigerBorder),
                        modifier = Modifier
                            .width(78.dp)
                            .height(68.dp)
                            .testTag("date_chip_$iso")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal
                                ),
                                color = if (isSelected) TigerWhite else TigerTextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = numLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = TigerWhite
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 4. START TIME (HALF-HOUR INTERVALS)
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "4. Start Time",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite
                )
                Text(
                    text = "Selected: $selectedStartTime  →  End: $calculatedEndTime",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerRedLight
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(timeSlots) { slot ->
                    val isSelected = (slot.startTime == selectedStartTime)
                    val isAvailable = slot.isAvailable

                    Card(
                        onClick = {
                            if (isAvailable) {
                                viewModel.selectStartTime(slot.startTime)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isSelected -> TigerRed
                                !isAvailable -> TigerDarkSurface
                                else -> TigerDarkCard
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isSelected -> TigerRed
                                !isAvailable -> TigerBorder.copy(alpha = 0.5f)
                                slot.isPeak -> StatusAmberDark
                                else -> TigerBorder
                            }
                        ),
                        modifier = Modifier
                            .width(84.dp)
                            .height(56.dp)
                            .testTag("slot_${slot.startTime}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = slot.startTime,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isSelected -> TigerWhite
                                    !isAvailable -> TigerTextMuted
                                    else -> TigerWhite
                                }
                            )
                            Text(
                                text = when {
                                    !isAvailable -> "Booked"
                                    slot.isPeak -> "Floodlit"
                                    else -> "Day"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = when {
                                    isSelected -> TigerWhite
                                    !isAvailable -> TigerTextMuted
                                    slot.isPeak -> StatusAmber
                                    else -> StatusGreen
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 5. DURATION (30-min intervals • Minimum 1 hour)
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "5. Duration (min 1 hour)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite
                )
                val selH = selectedDuration.toInt()
                val selM = ((selectedDuration - selH) * 60).toInt()
                val selFormatted = if (selM > 0) "${selH}H${selM}" else "${selH}H"
                Text(
                    text = "Selected: $selFormatted (${(selectedDuration * 60).toInt()} min)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerRedLight
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            val durationOptions = listOf(1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0, 6.0)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(durationOptions) { dur ->
                    val isSelected = (selectedDuration == dur)
                    val hours = dur.toInt()
                    val mins = ((dur - hours) * 60).toInt()
                    val label = if (mins > 0) "${hours}H${mins}" else "${hours}H"
                    val minutesTotal = (dur * 60).toInt()

                    Card(
                        onClick = { viewModel.selectDuration(dur) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) TigerRed else TigerDarkCard
                        ),
                        border = BorderStroke(1.dp, if (isSelected) TigerRed else TigerBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("duration_${dur}h")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold
                                ),
                                color = if (isSelected) TigerWhite else TigerTextSecondary
                            )
                            Text(
                                text = "${minutesTotal} min",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isSelected) TigerWhite.copy(alpha = 0.85f) else TigerTextSecondary.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 6. ADD-ONS (PADEL ONLY)
            // =================================================================
            Text(
                text = "6. Equipment Add-Ons (Padel Only)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (selectedFacility == FacilityType.MULTIPURPOSE) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                    border = BorderStroke(1.dp, TigerBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = CourtBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "No equipment add-ons needed for Multipurpose court reservations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TigerTextSecondary
                        )
                    }
                }
            } else {
                val freeRackets = currentUser?.membershipLevel?.freeRackets == true
                val freeBalls = currentUser?.membershipLevel?.freeWilsonBalls == true

                AddOnCounterRow(
                    title = "Pro Padel Rackets",
                    subtitle = if (freeRackets) "Free with ${currentUser?.membershipLevel?.title}" else "MWK 5,000 per racket per booking",
                    count = addOns.racketRentals,
                    max = 4,
                    isFree = freeRackets,
                    onCountChange = { viewModel.updateAddOns(it, addOns.wilsonBallCans) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                AddOnCounterRow(
                    title = "Wilson Pro Padel Balls (3-ball can)",
                    subtitle = if (freeBalls) "Free with ${currentUser?.membershipLevel?.title}" else "MWK 50,000 per can",
                    count = addOns.wilsonBallCans,
                    max = 3,
                    isFree = freeBalls,
                    onCountChange = { viewModel.updateAddOns(addOns.racketRentals, it) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 7. PLAYER DETAILS (Prefilled if logged in)
            // =================================================================
            Text(
                text = "7. Player Contact",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (currentUser != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                    border = BorderStroke(1.dp, TigerBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(TigerRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = TigerRedLight, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = currentUser?.fullName ?: "Player",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TigerWhite
                            )
                            Text(
                                text = "${currentUser?.phone} • ${currentUser?.membershipLevel?.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TigerRedLight
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { viewModel.updateGuestDetails(it, guestPhone, guestEmail) },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g. Kondwani Tembo") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_guest_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TigerWhite,
                        unfocusedTextColor = TigerWhite,
                        focusedBorderColor = TigerRed,
                        unfocusedBorderColor = TigerBorder
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = guestPhone,
                    onValueChange = { viewModel.updateGuestDetails(guestName, it, guestEmail) },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("+265 99 123 4567") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_guest_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TigerWhite,
                        unfocusedTextColor = TigerWhite,
                        focusedBorderColor = TigerRed,
                        unfocusedBorderColor = TigerBorder
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // =================================================================
            // 8. PAYMENT METHOD
            // =================================================================
            Text(
                text = "8. Payment Option",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TigerWhite
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethodOption(
                    title = "Airtel Money (Online)",
                    subtitle = "Hold slot for 30 minutes • Upload proof after transfer",
                    selected = (paymentMethod == PaymentMethod.ONLINE_AIRTEL),
                    onClick = { viewModel.selectPaymentMethod(PaymentMethod.ONLINE_AIRTEL) }
                )

                PaymentMethodOption(
                    title = "TNM Mpamba (Online)",
                    subtitle = "Hold slot for 30 minutes • Upload proof after transfer",
                    selected = (paymentMethod == PaymentMethod.ONLINE_MPAMBA),
                    onClick = { viewModel.selectPaymentMethod(PaymentMethod.ONLINE_MPAMBA) }
                )

                PaymentMethodOption(
                    title = "Pay at Venue",
                    subtitle = "Cash or card at Tiger Sports reception upon arrival",
                    selected = (paymentMethod == PaymentMethod.VENUE),
                    onClick = { viewModel.selectPaymentMethod(PaymentMethod.VENUE) }
                )

                if (activePackage != null && (activePackage?.remainingSessions ?: 0.0) >= selectedDuration) {
                    PaymentMethodOption(
                        title = "Package Sessions (${activePackage?.remainingSessions} left)",
                        subtitle = "Deduct ${selectedDuration} sessions from ${activePackage?.tierName}",
                        selected = (paymentMethod == PaymentMethod.PACKAGE),
                        onClick = { viewModel.selectPaymentMethod(PaymentMethod.PACKAGE) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // =================================================================
            // 9. LIVE PRICE BREAKDOWN DETAILS
            // =================================================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Booking Price Summary",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Court (${selectedCourt.name})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TigerTextSecondary
                        )
                        Text(
                            text = formatMWK(currentPricing.courtGrossTotal),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = TigerWhite
                        )
                    }

                    if (currentPricing.membershipDiscountAmount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Member Discount (-${currentPricing.membershipDiscountPercent}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusGreen
                            )
                            Text(
                                text = "-${formatMWK(currentPricing.membershipDiscountAmount)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusGreen
                            )
                        }
                    }

                    if (currentPricing.addOnsNetTotal > 0 || currentPricing.addOnsWaiverAmount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Equipment Add-Ons",
                                style = MaterialTheme.typography.bodySmall,
                                color = TigerTextSecondary
                            )
                            Text(
                                text = formatMWK(currentPricing.addOnsNetTotal),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = TigerWhite
                            )
                        }
                    }

                    Divider(
                        color = TigerBorder,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Payable",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TigerWhite
                        )
                        Text(
                            text = if (paymentMethod == PaymentMethod.PACKAGE) "${selectedDuration} Sessions" else formatMWK(currentPricing.grandTotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = TigerRedLight
                        )
                    }
                }
            }
        }

        // =====================================================================
        // STICKY BOTTOM BAR (Total + Confirm Button)
        // =====================================================================
        Surface(
            color = TigerDarkSurface,
            border = BorderStroke(1.dp, TigerBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (paymentMethod == PaymentMethod.PACKAGE) "PACKAGE PAYMENT" else "TOTAL AMOUNT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = TigerTextSecondary
                    )
                    Text(
                        text = if (paymentMethod == PaymentMethod.PACKAGE) "${selectedDuration} Sessions" else formatMWK(currentPricing.grandTotal),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                }

                Button(
                    onClick = { viewModel.submitBooking() },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("sticky_confirm_booking_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = TigerWhite, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "CONFIRM BOOKING",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = TigerWhite
                        )
                    }
                }
            }
        }
    }

    // Success Receipt Dialog
    lastCreatedBooking?.let { b ->
        BookingSuccessReceiptDialog(
            booking = b,
            onDismiss = { viewModel.dismissLastCreatedBooking() },
            onOpenPaymentProof = {
                activeBookingForProof = b
                showPaymentProofDialog = true
            },
            onNavigateToMy = {
                viewModel.dismissLastCreatedBooking()
                onNavigateToMyBookings()
            }
        )
    }

    // Online Payment Proof Upload Dialog
    if (showPaymentProofDialog && activeBookingForProof != null) {
        OnlinePaymentInstructionsDialog(
            booking = activeBookingForProof!!,
            onDismiss = { showPaymentProofDialog = false },
            onProofUploaded = { uri ->
                viewModel.uploadProof(activeBookingForProof!!.id, uri.toString())
                showPaymentProofDialog = false
            }
        )
    }
}

@Composable
fun AddOnCounterRow(
    title: String,
    subtitle: String,
    count: Int,
    max: Int,
    isFree: Boolean = false,
    onCountChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, if (isFree && count > 0) StatusGreen else TigerBorder)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                    if (isFree) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(StatusGreenDark)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("FREE PERK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = StatusGreen)
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFree) StatusGreen else TigerTextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (count > 0) onCountChange(count - 1) },
                    enabled = count > 0,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease", tint = if (count > 0) TigerWhite else TigerTextMuted)
                }

                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = if (count > 0) TigerRedLight else TigerWhite,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                IconButton(
                    onClick = { if (count < max) onCountChange(count + 1) },
                    enabled = count < max,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase", tint = if (count < max) TigerRed else TigerTextMuted)
                }
            }
        }
    }
}

@Composable
fun PaymentMethodOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TigerRedContainer else TigerDarkCard
        ),
        border = BorderStroke(1.5.dp, if (selected) TigerRed else TigerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = TigerRed,
                    unselectedColor = TigerBorder
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) TigerRedLight else TigerTextSecondary
                )
            }
        }
    }
}
