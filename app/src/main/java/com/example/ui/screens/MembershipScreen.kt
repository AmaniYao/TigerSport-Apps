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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel

@Composable
fun MembershipScreen(
    viewModel: TigerSportViewModel,
    onNavigateToBooking: () -> Unit,
    onNavigateToAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    var selectedTierForJoin by remember { mutableStateOf<MembershipLevel?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("membership_screen")
    ) {
        Text(
            text = "Tiger Sports Memberships",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite
        )
        Text(
            text = "Join an official tier to unlock court discounts, free equipment, and monthly hours",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Active Membership Status Card if user is active member
        val activeMember = currentUser != null && currentUser?.membershipLevel != MembershipLevel.GUEST
        if (activeMember) {
            val member = currentUser!!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_membership_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TigerRedContainer),
                border = BorderStroke(1.5.dp, TigerRed)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(TigerRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = TigerWhite, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = member.membershipLevel.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                    color = TigerWhite
                                )
                                Text(
                                    text = "Status: ${member.membershipStatus.displayName} • Renews ${member.membershipExpiryDate ?: "Monthly"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TigerRedLight
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TigerRed)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = TigerWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Court Discount", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                            Text(
                                "-${member.membershipLevel.discountPercent}% Off",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = TigerWhite)
                            )
                        }
                        Column {
                            Text("Free Hours Left", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                            Text(
                                "${member.freeSessionsRemainingThisMonth}h this month",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = TigerRedLight)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Advance Booking", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                            Text(
                                "${member.membershipLevel.advanceBookingDays} Days Ahead",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = TigerWhite)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onNavigateToBooking,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                        ) {
                            Text("Book with Discount", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { selectedTierForJoin = member.membershipLevel },
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TigerRed)
                        ) {
                            Text("Renew", color = TigerWhite)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        Text(
            text = "Choose Your Membership Tier",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Compare Tiers
        val tiers = listOf(
            MembershipLevel.PLAY,
            MembershipLevel.CLUB,
            MembershipLevel.ELITE_PRO
        )

        tiers.forEach { tier ->
            val isCurrentTier = currentUser?.membershipLevel == tier
            MembershipTierCard(
                tier = tier,
                isCurrentTier = isCurrentTier,
                onSelectTier = {
                    if (currentUser == null) {
                        onNavigateToAccount()
                    } else {
                        selectedTierForJoin = tier
                    }
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Guest tier note
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
            border = BorderStroke(1.dp, TigerBorder)
        ) {
            Row(
                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Guest Player", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TigerWhite)
                    Text("No recurring fee • Standard court rates • 3-day advance booking", style = MaterialTheme.typography.bodySmall, color = TigerTextSecondary)
                }
                if (currentUser?.membershipLevel == MembershipLevel.GUEST || currentUser == null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TigerDarkSurface)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Current", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                    }
                }
            }
        }
    }

    // Join / Upgrade Dialog
    selectedTierForJoin?.let { tier ->
        SubscribeMembershipDialog(
            tier = tier,
            userPhone = currentUser?.phone ?: "",
            onDismiss = { selectedTierForJoin = null },
            onConfirm = { method ->
                viewModel.subscribeMembership(tier, method) {
                    selectedTierForJoin = null
                }
            }
        )
    }
}

@Composable
fun MembershipTierCard(
    tier: MembershipLevel,
    isCurrentTier: Boolean,
    onSelectTier: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier_card_${tier.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isCurrentTier) TigerDarkCardElevated else TigerDarkCard),
        border = BorderStroke(1.5.dp, if (isCurrentTier) TigerRed else TigerBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tier.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = "${formatMWK(tier.monthlyPriceMWK)} / month",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = TigerRedLight)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TigerRedContainer)
                        .border(1.dp, TigerRed, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "-${tier.discountPercent}% OFF COURTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = TigerRedLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Benefits list
            BenefitItem("Automatic ${tier.discountPercent}% discount on all court bookings")
            BenefitItem("${tier.advanceBookingDays}-day advance booking window (vs 3 days for guests)")
            if (tier.freeRackets) {
                BenefitItem("Free racket rentals included on every booking")
            }
            if (tier.freeWilsonBalls) {
                BenefitItem("Free Wilson Pro Padel 3-ball can each month")
            }
            if (tier.freeSessionsPerMonth > 0) {
                BenefitItem("${tier.freeSessionsPerMonth} Free 1-hour court session per month")
            }
            if (tier.memberOnlyEvents) {
                BenefitItem("Exclusive entry to Member Championships & Masterclasses")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onSelectTier,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCurrentTier) StatusGreenDark else TigerRed
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (isCurrentTier) "Renew Plan" else "Join ${tier.title}",
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentTier) StatusGreen else TigerWhite
                )
            }
        }
    }
}

@Composable
fun BenefitItem(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = StatusGreen,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TigerWhite
        )
    }
}

@Composable
fun SubscribeMembershipDialog(
    tier: MembershipLevel,
    userPhone: String,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.ONLINE_AIRTEL) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("subscribe_membership_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkSurface),
            border = BorderStroke(1.5.dp, TigerRed)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(50.dp).clip(CircleShape).background(TigerRedContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CardMembership, contentDescription = null, tint = TigerRed, modifier = Modifier.size(28.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Join ${tier.title}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = TigerWhite)
                Text("${formatMWK(tier.monthlyPriceMWK)} for 30 Days", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TigerRedLight)

                Spacer(modifier = Modifier.height(16.dp))

                Text("Select Payment Method:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TigerWhite)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedMethod == PaymentMethod.ONLINE_AIRTEL) TigerRed else TigerDarkCard)
                            .clickable { selectedMethod = PaymentMethod.ONLINE_AIRTEL },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Airtel", color = TigerWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedMethod == PaymentMethod.ONLINE_MPAMBA) TigerRed else TigerDarkCard)
                            .clickable { selectedMethod = PaymentMethod.ONLINE_MPAMBA },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Mpamba", color = TigerWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedMethod == PaymentMethod.VENUE) TigerRed else TigerDarkCard)
                            .clickable { selectedMethod = PaymentMethod.VENUE },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Venue", color = TigerWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onConfirm(selectedMethod) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_membership_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                ) {
                    Text("Confirm Membership", fontWeight = FontWeight.Black)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TigerTextSecondary)
                }
            }
        }
    }
}
