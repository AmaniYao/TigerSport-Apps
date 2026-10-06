package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun EventsScreen(
    viewModel: TigerSportViewModel,
    onNavigateToBooking: () -> Unit,
    onNavigateToMembership: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clubEvents by viewModel.clubEvents.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val courts = viewModel.courts
    val allBookings by viewModel.allBookings.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf(viewModel.repository.getTodayDateString()) }

    val upcomingDays = remember {
        val list = mutableListOf<Pair<String, String>>()
        val cal = Calendar.getInstance()
        val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sdfLabel = SimpleDateFormat("EEE, dd MMM", Locale.US)
        for (i in 0..6) {
            val date = cal.time
            list.add(Pair(sdfIso.format(date), if (i == 0) "Today" else sdfLabel.format(date)))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .padding(16.dp)
            .testTag("events_screen")
    ) {
        Text(
            text = "Events & Availability",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite
        )
        Text(
            text = "Tournaments, clinics, socials and 24/7 court availability schedules",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = TigerDarkCard,
            contentColor = TigerRed,
            indicator = {},
            divider = {},
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        "Club Events (${clubEvents.size})",
                        fontWeight = if (selectedTab == 0) FontWeight.Black else FontWeight.Normal,
                        color = if (selectedTab == 0) TigerWhite else TigerTextSecondary
                    )
                },
                modifier = Modifier.background(if (selectedTab == 0) TigerRed else Color.Transparent)
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        "Court Availability",
                        fontWeight = if (selectedTab == 1) FontWeight.Black else FontWeight.Normal,
                        color = if (selectedTab == 1) TigerWhite else TigerTextSecondary
                    )
                },
                modifier = Modifier.background(if (selectedTab == 1) TigerRed else Color.Transparent)
            )
        }

        var facilityFilter by remember { mutableStateOf("ALL") }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            listOf("ALL" to "All Facilities", "PADEL" to "Padel", "MULTIPURPOSE" to "Multipurpose").forEach { (key, label) ->
                val isSelected = (facilityFilter == key)
                FilterChip(
                    selected = isSelected,
                    onClick = { facilityFilter = key },
                    label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TigerRed,
                        selectedLabelColor = TigerWhite,
                        containerColor = TigerDarkCard,
                        labelColor = TigerTextSecondary
                    )
                )
            }
        }

        if (selectedTab == 0) {
            val filteredEvents = remember(clubEvents, facilityFilter) {
                if (facilityFilter == "ALL") clubEvents
                else clubEvents.filter { it.facility.name.equals(facilityFilter, ignoreCase = true) }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredEvents.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No events found for this facility.", color = TigerTextSecondary)
                    }
                } else {
                    filteredEvents.forEach { event ->
                        ClubEventCard(
                            event = event,
                            currentUser = currentUser,
                            onRegisterClick = { viewModel.toggleEventRegistration(event.id) },
                            onUpgradeClick = onNavigateToMembership
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(upcomingDays) { (iso, label) ->
                        val isSelected = (iso == selectedDate)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedDate = iso },
                            label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TigerRed,
                                selectedLabelColor = TigerWhite,
                                containerColor = TigerDarkCard,
                                labelColor = TigerTextSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val dayBookings = allBookings.filter { it.date == selectedDate && it.paymentStatus != PaymentStatus.CANCELLED }

                courts.forEach { court ->
                    val courtBookings = dayBookings.filter { it.courtId == court.id }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                        border = BorderStroke(1.dp, TigerBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = court.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = TigerWhite
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (court.isCovered) CourtCyan.copy(alpha = 0.2f) else CourtOrange.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (court.isCovered) "Covered" else "Open Sky",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (court.isCovered) CourtCyan else CourtOrange
                                        )
                                    }
                                }

                                Text(
                                    text = if (courtBookings.isEmpty()) "Open 24h" else "${courtBookings.size} Bookings",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (courtBookings.isEmpty()) StatusGreen else TigerRedLight
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (courtBookings.isEmpty()) {
                                Text(
                                    text = "All hours available on this date. Ready for booking!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusGreen
                                )
                            } else {
                                courtBookings.forEach { b ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "• ${b.startTime} – ${b.endTime} (${b.durationHours}h)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TigerWhite
                                        )
                                        Text(
                                            text = "Reserved",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TigerTextSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    viewModel.selectDate(selectedDate)
                                    viewModel.selectCourt(court)
                                    onNavigateToBooking()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                                modifier = Modifier.fillMaxWidth().height(40.dp)
                            ) {
                                Text("Book This Court", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClubEventCard(
    event: ClubEvent,
    currentUser: UserAccount?,
    onRegisterClick: () -> Unit,
    onUpgradeClick: () -> Unit
) {
    val isMember = currentUser != null && currentUser.membershipLevel != MembershipLevel.GUEST
    val canRegister = !event.isMembersOnly || isMember

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, if (event.isUserRegistered) StatusGreen else TigerBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = "${event.date} • ${event.time}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerRedLight
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (event.isMembersOnly) CourtOrange.copy(alpha = 0.2f) else StatusGreenDark)
                        .border(1.dp, if (event.isMembersOnly) CourtOrange else StatusGreen, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (event.isMembersOnly) "Members Only" else "All Welcome",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (event.isMembersOnly) CourtOrange else StatusGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = event.description,
                style = MaterialTheme.typography.bodySmall,
                color = TigerTextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = TigerRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(event.courtName, style = MaterialTheme.typography.labelSmall, color = TigerWhite)
                }

                Text(
                    text = if (event.priceMWK > 0) formatMWK(event.priceMWK) else "Free Entry",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (event.priceMWK > 0) TigerWhite else StatusGreen
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Participants: ${event.currentParticipants} / ${event.maxParticipants}",
                style = MaterialTheme.typography.labelSmall,
                color = TigerTextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (canRegister) {
                Button(
                    onClick = onRegisterClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (event.isUserRegistered) StatusGreenDark else TigerRed
                    ),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(
                        imageVector = if (event.isUserRegistered) Icons.Default.Check else Icons.Default.Event,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (event.isUserRegistered) "Registered (Tap to cancel)" else "Register for Event",
                        fontWeight = FontWeight.Bold,
                        color = if (event.isUserRegistered) StatusGreen else TigerWhite
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onUpgradeClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CourtOrange),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = CourtOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Join Membership to Attend", color = CourtOrange, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
