package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel

@Composable
fun HomeScreen(
    viewModel: TigerSportViewModel,
    onNavigateToBooking: () -> Unit,
    onNavigateToPackages: () -> Unit,
    onNavigateToMembership: () -> Unit,
    onNavigateToEvents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val rateCard = viewModel.rateCard
    val clubEvents by viewModel.clubEvents.collectAsState()
    val contactConfig by viewModel.contactConfig.collectAsState()
    val courts = viewModel.courts

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
            .testTag("home_screen")
    ) {
        // =====================================================================
        // HERO HEADER & OFFICIAL LOGO
        // =====================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = com.example.R.drawable.hero_padel_court),
                contentDescription = "Tiger Sports Arena",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradient Shadow Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                TigerDark.copy(alpha = 0.5f),
                                TigerDark
                            )
                        )
                    )
            )

            // 24/7 Hours Badge & Welcome
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(TigerRedContainer)
                        .border(1.dp, TigerRed, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(StatusGreen)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OPEN 24/7 • ROUND-THE-CLOCK PLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = TigerWhite
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Tiger Sports",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    ),
                    color = TigerWhite
                )

                Text(
                    text = "Malawi's Premier Club • Padel & Multipurpose Courts",
                    style = MaterialTheme.typography.bodySmall,
                    color = TigerTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Official Brand Logo Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
            border = BorderStroke(1.dp, TigerBorder)
        ) {
            Image(
                painter = painterResource(id = com.example.R.drawable.tiger_sport_brand_logo),
                contentDescription = "Tiger Sports Official Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // =====================================================================
        // MAIN CTA: BOOK A COURT
        // =====================================================================
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            Button(
                onClick = onNavigateToBooking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("home_book_now_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "BOOK A COURT (24/7)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = TigerWhite
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // =====================================================================
        // ENTRY POINTS: PACKAGES, MEMBERSHIP, EVENTS
        // =====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Packages shortcut
            Card(
                onClick = onNavigateToPackages,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Loyalty, contentDescription = null, tint = TigerRedLight, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Packages",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                    Text(
                        text = "Save up to 25%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = StatusGreen
                    )
                }
            }

            // Membership shortcut
            Card(
                onClick = onNavigateToMembership,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CardMembership, contentDescription = null, tint = CourtOrange, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Membership",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                    Text(
                        text = "Club & Elite",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CourtOrange
                    )
                }
            }

            // Events shortcut
            Card(
                onClick = onNavigateToEvents,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Event, contentDescription = null, tint = CourtCyan, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Events",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                    Text(
                        text = "Tournaments",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CourtCyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // =====================================================================
        // SOFT MEMBERSHIP PROMO (IF NOT ACTIVE MEMBER)
        // =====================================================================
        val isGuestOrNull = currentUser == null || currentUser?.membershipLevel == MembershipLevel.GUEST
        if (isGuestOrNull) {
            Card(
                onClick = onNavigateToMembership,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_membership_promo_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerRedContainer),
                border = BorderStroke(1.5.dp, TigerRed)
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
                            Icon(Icons.Default.Verified, contentDescription = null, tint = TigerRedLight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MEMBER PERKS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                                color = TigerRedLight
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Join Club — Get 15% Off All Courts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = TigerWhite
                        )
                        Text(
                            text = "Free racket rentals • 1 free monthly court session • Priority booking",
                            style = MaterialTheme.typography.bodySmall,
                            color = TigerTextSecondary
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Memberships",
                        tint = TigerRedLight
                    )
                }
            }
        } else {
            // Active member status card
            val member = currentUser!!
            Card(
                onClick = onNavigateToMembership,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.5.dp, CourtOrange)
            ) {
                Row(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ACTIVE: ${member.membershipLevel.title}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = CourtOrange
                        )
                        Text(
                            text = "-${member.membershipLevel.discountPercent}% Court Discount Active",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = TigerWhite
                        )
                        Text(
                            text = "${member.freeSessionsRemainingThisMonth} free sessions remaining this month",
                            style = MaterialTheme.typography.bodySmall,
                            color = TigerTextSecondary
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CourtOrange)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // =====================================================================
        // TODAY AVAILABILITY SNAPSHOT (Padel + Multipurpose)
        // =====================================================================
        Text(
            text = "Today's Court Availability",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            text = "Live status across our 4 championship facilities",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            courts.forEach { court ->
                Card(
                    onClick = onNavigateToBooking,
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                    border = BorderStroke(1.dp, TigerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = court.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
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
                                        text = court.facility.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                        color = badgeColor
                                    )
                                }
                            }
                            Text(
                                text = court.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TigerTextSecondary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Slots Free",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusGreen
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // =====================================================================
        // HOTLINE & WHATSAPP SUPPORT
        // =====================================================================
        Text(
            text = "Need Assistance? Contact Us",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            text = "Direct hotline and WhatsApp support available 24/7",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.dialHotline(context) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("home_hotline_call_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Icon(Icons.Default.Phone, contentDescription = "Call", tint = TigerRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Call Club", color = TigerWhite, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.openWhatsApp(context) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("home_hotline_whatsapp_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusGreenDark),
                border = BorderStroke(1.dp, StatusGreen)
            ) {
                Icon(Icons.Default.Chat, contentDescription = "WhatsApp", tint = StatusGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("WhatsApp", color = TigerWhite, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "Hotline & WhatsApp: ${contactConfig.hotlinePhone}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = TigerTextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // =====================================================================
        // OFFICIAL RATE CARD (PADEL + MULTIPURPOSE)
        // =====================================================================
        Text(
            text = "Official Rate Card (MWK/Hour)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            text = "Daytime (before 17:00) vs Evening Floodlit (17:00+)",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
            border = BorderStroke(1.dp, TigerBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "PADEL COVERED COURTS (1 & 2)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = CourtCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                RateRow("Mon – Fri Weekday", "${formatMWK(rateCard.coveredWeekdayDay)} / ${formatMWK(rateCard.coveredWeekdayEvening)}")
                RateRow("Saturday Weekend", "${formatMWK(rateCard.coveredWeekendDay)} / ${formatMWK(rateCard.coveredWeekendEvening)}")
                RateRow("Sunday Family", "${formatMWK(rateCard.coveredSundayDay)} / ${formatMWK(rateCard.coveredSundayEvening)}")

                HorizontalDivider(color = TigerBorder, modifier = Modifier.padding(vertical = 10.dp))

                Text(
                    text = "PADEL OPEN SKY (COURT 3)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = CourtOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                RateRow("Mon – Fri Weekday", "${formatMWK(rateCard.openWeekdayDay)} / ${formatMWK(rateCard.openWeekdayEvening)}")
                RateRow("Saturday Weekend", "${formatMWK(rateCard.openWeekendDay)} / ${formatMWK(rateCard.openWeekendEvening)}")
                RateRow("Sunday Family", "${formatMWK(rateCard.openSundayDay)} / ${formatMWK(rateCard.openSundayEvening)}")

                HorizontalDivider(color = TigerBorder, modifier = Modifier.padding(vertical = 10.dp))

                Text(
                    text = "MULTIPURPOSE ARENA",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = CourtBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                RateRow("Mon – Fri Weekday", "${formatMWK(rateCard.multipurposeWeekdayDay)} / ${formatMWK(rateCard.multipurposeWeekdayEvening)}")
                RateRow("Saturday Weekend", "${formatMWK(rateCard.multipurposeWeekendDay)} / ${formatMWK(rateCard.multipurposeWeekendEvening)}")
                RateRow("Sunday Family", "${formatMWK(rateCard.multipurposeSundayDay)} / ${formatMWK(rateCard.multipurposeSundayEvening)}")
            }
        }
    }
}

@Composable
fun RateRow(label: String, price: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TigerTextSecondary)
        Text(text = price, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TigerWhite)
    }
}
