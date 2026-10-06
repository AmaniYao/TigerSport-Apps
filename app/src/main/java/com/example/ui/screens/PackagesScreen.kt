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
fun PackagesScreen(
    viewModel: TigerSportViewModel,
    onNavigateToBooking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val packageTiers = viewModel.packageTiers
    val currentUser by viewModel.currentUser.collectAsState()
    val activePackage by viewModel.customerActivePackage.collectAsState()

    var selectedTierForPurchase by remember { mutableStateOf<PackageTier?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("packages_screen")
    ) {
        Text(
            text = "Prepaid Court Packages",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite
        )
        Text(
            text = "Prepay court hours and save up to 25% across Covered & Open courts • 90-day validity",
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Active Package Banner if present
        if (activePackage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_package_banner"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TigerRedContainer),
                border = BorderStroke(1.5.dp, TigerRed)
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CardMembership, contentDescription = null, tint = TigerRedLight, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Your Active Package",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TigerRedLight
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activePackage!!.tierName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = TigerWhite
                        )
                        Text(
                            text = "Remaining: ${activePackage!!.remainingSessions}h of ${activePackage!!.totalSessions}h • Expires ${activePackage!!.expiryDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TigerWhite
                        )
                    }

                    Button(
                        onClick = onNavigateToBooking,
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Use Hours", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Rule Note
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
            border = BorderStroke(1.dp, TigerBorder)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = CourtCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "1 session = 1 hour court time. 1.5h booking uses 1.5 sessions. Valid for 90 days from purchase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TigerTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4 Package Tiers
        packageTiers.forEach { tier ->
            PackageTierCard(
                tier = tier,
                onBuyClick = { selectedTierForPurchase = tier }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Purchase Dialog
    selectedTierForPurchase?.let { tier ->
        PurchasePackageDialog(
            tier = tier,
            initialName = currentUser?.fullName ?: "",
            initialPhone = currentUser?.phone ?: "+265 ",
            onDismiss = { selectedTierForPurchase = null },
            onConfirmPurchase = { name, phone, method ->
                viewModel.purchasePackage(tier, name, phone, method) {
                    selectedTierForPurchase = null
                }
            }
        )
    }
}

@Composable
fun PackageTierCard(
    tier: PackageTier,
    onBuyClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("package_card_${tier.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, TigerBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tier.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = "${tier.sessionsCount} Court Hours • 90 Days Validity",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TigerRedContainer)
                        .border(1.dp, TigerRed, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tier.discountBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = TigerRedLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = tier.description,
                style = MaterialTheme.typography.bodySmall,
                color = TigerTextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Perks list
            tier.perks.forEach { perk ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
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
                        text = perk,
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerWhite
                    )
                }
            }

            HorizontalDivider(color = TigerBorder, modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Price",
                        style = MaterialTheme.typography.labelSmall,
                        color = TigerTextSecondary
                    )
                    Text(
                        text = formatMWK(tier.priceMWK),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = TigerWhite
                        )
                    )
                }

                Button(
                    onClick = onBuyClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                    modifier = Modifier.testTag("buy_package_${tier.id}")
                ) {
                    Text(
                        text = "Buy Package",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun PurchasePackageDialog(
    tier: PackageTier,
    initialName: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onConfirmPurchase: (String, String, PaymentMethod) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.ONLINE_AIRTEL) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("purchase_package_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkSurface),
            border = BorderStroke(1.5.dp, TigerRed)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Purchase ${tier.name}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = TigerWhite
                )
                Text(
                    text = "${tier.sessionsCount} Hours • ${formatMWK(tier.priceMWK)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TigerRedLight
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name", color = TigerTextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TigerRed,
                        unfocusedBorderColor = TigerBorder,
                        focusedTextColor = TigerWhite,
                        unfocusedTextColor = TigerWhite,
                        focusedContainerColor = TigerDarkCard,
                        unfocusedContainerColor = TigerDarkCard
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (+265)", color = TigerTextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TigerRed,
                        unfocusedBorderColor = TigerBorder,
                        focusedTextColor = TigerWhite,
                        unfocusedTextColor = TigerWhite,
                        focusedContainerColor = TigerDarkCard,
                        unfocusedContainerColor = TigerDarkCard
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Select Payment Option:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    onClick = { onConfirmPurchase(name, phone, selectedMethod) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_package_purchase"),
                    colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirm Purchase", fontWeight = FontWeight.Black)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TigerTextSecondary)
                }
            }
        }
    }
}
