package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun TigerSportTopBar(
    title: String,
    subtitle: String? = null,
    membershipBadge: String? = null,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    onMembershipClick: () -> Unit = {}
) {
    Surface(
        color = TigerDark,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, TigerBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (canNavigateBack) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TigerWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Official Tiger Sports Brand Logo Emblem
                Image(
                    painter = painterResource(id = com.example.R.drawable.tiger_sport_icon_emblem),
                    contentDescription = "Tiger Sports Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, TigerRed.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            ),
                            color = TigerWhite
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(TigerRed)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "24H",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = TigerWhite
                            )
                        }
                    }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TigerRed
                        )
                    }
                }
            }

            // Customer Membership Pill (No Staff Buttons)
            Button(
                onClick = onMembershipClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (membershipBadge != null && membershipBadge != "Guest Player") TigerRedContainer else TigerDarkCardElevated,
                    contentColor = if (membershipBadge != null && membershipBadge != "Guest Player") TigerRedLight else TigerWhite
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (membershipBadge != null && membershipBadge != "Guest Player") TigerRed else TigerBorder),
                modifier = Modifier.testTag("membership_top_pill")
            ) {
                Icon(
                    imageVector = Icons.Default.CardMembership,
                    contentDescription = "Membership",
                    modifier = Modifier.size(16.dp),
                    tint = if (membershipBadge != null && membershipBadge != "Guest Player") TigerRedLight else TigerTextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = membershipBadge ?: "Member Perks",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun StatusBadge(status: PaymentStatus) {
    val (bgColor, textColor, label) = when (status) {
        PaymentStatus.PAID -> Triple(StatusGreenDark, StatusGreen, "PAID")
        PaymentStatus.PENDING_VERIFICATION -> Triple(StatusAmberDark, StatusAmber, "VERIFYING")
        PaymentStatus.PENDING_VENUE_PAYMENT -> Triple(TigerRedContainer, TigerRedLight, "VENUE PAY")
        PaymentStatus.CANCELLED -> Triple(StatusRedDark, StatusRed, "CANCELLED")
        PaymentStatus.REJECTED -> Triple(StatusRedDark, StatusRed, "REJECTED")
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
        )
    }
}

@Composable
fun CustomerBookingCard(
    booking: Booking,
    onViewReceipt: () -> Unit,
    onUploadProof: () -> Unit,
    onCancelBooking: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_item_${booking.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, TigerBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = booking.courtName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = "Ref: ${booking.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TigerRedLight
                    )
                }
                StatusBadge(status = booking.paymentStatus)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Date & Time", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                    Text(
                        text = "${booking.date} • ${booking.startTime} - ${booking.endTime}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Amount", style = MaterialTheme.typography.labelSmall, color = TigerTextSecondary)
                    Text(
                        text = formatMWK(booking.totalAmountMWK),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )
                }
            }

            if (booking.addOns.racketRentals > 0 || booking.addOns.wilsonBallCans > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                val addonsText = buildList {
                    if (booking.addOns.racketRentals > 0) add("${booking.addOns.racketRentals}x Rackets")
                    if (booking.addOns.wilsonBallCans > 0) add("${booking.addOns.wilsonBallCans}x Wilson Balls")
                }.joinToString(" • ")
                Text(
                    text = "Add-ons: $addonsText",
                    style = MaterialTheme.typography.labelSmall,
                    color = CourtCyan
                )
            }

            HorizontalDivider(color = TigerBorder, modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewReceipt,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Text("Receipt", style = MaterialTheme.typography.labelMedium, color = TigerWhite)
                }

                if (booking.paymentStatus == PaymentStatus.PENDING_VERIFICATION || booking.paymentMethod == PaymentMethod.ONLINE_AIRTEL || booking.paymentMethod == PaymentMethod.ONLINE_MPAMBA) {
                    Button(
                        onClick = onUploadProof,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (booking.proofImageUri != null) "Re-upload Proof" else "Upload Proof",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (booking.paymentStatus != PaymentStatus.CANCELLED) {
                    IconButton(
                        onClick = onCancelBooking,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = "Cancel", tint = StatusRed)
                    }
                }
            }
        }
    }
}

@Composable
fun PriceBreakdownCard(
    pricing: PriceBreakdown,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("price_breakdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, TigerBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Price Calculation",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (pricing.isCovered) CourtCyan.copy(alpha = 0.2f) else CourtOrange.copy(alpha = 0.2f))
                            .border(1.dp, if (pricing.isCovered) CourtCyan else CourtOrange, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (pricing.isCovered) "Covered" else "Open Sky",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (pricing.isCovered) CourtCyan else CourtOrange
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TigerRedContainer)
                            .border(1.dp, TigerRed, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = pricing.dayType.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TigerRedLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daytime component
            if (pricing.dayHours > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Daytime (${pricing.dayHours}h @ ${formatMWK(pricing.dayRateHourly)}/h)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary
                    )
                    Text(
                        text = formatMWK(pricing.daySubtotal),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TigerWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Evening floodlights component (17:00 onwards)
            if (pricing.peakHours > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = "Evening floodlights",
                            tint = CourtOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Evening 17:00+ (${pricing.peakHours}h @ ${formatMWK(pricing.peakRateHourly)}/h)",
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtOrange
                        )
                    }
                    Text(
                        text = formatMWK(pricing.peakSubtotal),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TigerWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Membership discount row
            if (pricing.membershipDiscountAmount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${pricing.membershipApplied} (-${pricing.membershipDiscountPercent}%)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusGreen
                        )
                    }
                    Text(
                        text = "-${formatMWK(pricing.membershipDiscountAmount)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusGreen
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Add-ons component
            if (pricing.addOnsGrossTotal > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Add-ons (Rackets / Wilson Balls)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary
                    )
                    Text(
                        text = if (pricing.addOnsWaiverAmount > 0)
                            "${formatMWK(pricing.addOnsNetTotal)} (Saved ${formatMWK(pricing.addOnsWaiverAmount)})"
                        else
                            formatMWK(pricing.addOnsGrossTotal),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (pricing.addOnsWaiverAmount > 0) StatusGreen else TigerWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(
                color = TigerBorder,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Grand Total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Payable",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = "All fees in Malawian Kwacha",
                        style = MaterialTheme.typography.labelSmall,
                        color = TigerTextSecondary
                    )
                }

                Text(
                    text = formatMWK(pricing.grandTotal),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = TigerRedLight
                    )
                )
            }
        }
    }
}

@Composable
fun OnlinePaymentInstructionsDialog(
    booking: Booking,
    onDismiss: () -> Unit,
    onProofUploaded: (Uri) -> Unit
) {
    val context = LocalContext.current
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            onProofUploaded(uri)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("online_payment_instructions_dialog"),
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
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(TigerRedContainer)
                        .border(1.5.dp, TigerRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = "Mobile Money",
                        tint = TigerRed,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Transfer & Upload Proof",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = TigerWhite,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Reference: ${booking.id} • ${formatMWK(booking.totalAmountMWK)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerRedLight
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Airtel Money Account Box
                MobileMoneyAccountRow(
                    carrierName = "Airtel Money",
                    carrierColor = Color(0xFFE50914),
                    accountNumber = "+265 99 123 4567",
                    accountHolder = "Tiger Sports Club Padel",
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Airtel Number", "+265991234567"))
                        Toast.makeText(context, "Airtel number copied!", Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // TNM Mpamba Account Box
                MobileMoneyAccountRow(
                    carrierName = "TNM Mpamba",
                    carrierColor = Color(0xFF00A859),
                    accountNumber = "+265 88 765 4321",
                    accountHolder = "Tiger Sports Operations",
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Mpamba Number", "+265887654321"))
                        Toast.makeText(context, "Mpamba number copied!", Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Please transfer the exact amount and upload your SMS or app receipt screenshot below. Unverified slots release after 30 minutes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TigerTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (selectedImageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, StatusGreen, RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Uploaded Proof",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Proof Attached! Tap done to save.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusGreen
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Button(
                    onClick = { photoPickerLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("upload_screenshot_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedImageUri != null) "Change Screenshot" else "Upload Screenshot",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_proof_dialog_button")
                ) {
                    Text(
                        text = if (selectedImageUri != null) "Done" else "I'll Upload Later",
                        color = TigerTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun MobileMoneyAccountRow(
    carrierName: String,
    carrierColor: Color,
    accountNumber: String,
    accountHolder: String,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
        border = BorderStroke(1.dp, carrierColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = carrierName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = carrierColor
                )
                Text(
                    text = accountNumber,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = TigerWhite
                )
                Text(
                    text = accountHolder,
                    style = MaterialTheme.typography.labelSmall,
                    color = TigerTextSecondary
                )
            }

            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(TigerDarkSurface)
                    .border(1.dp, TigerBorder, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy number",
                    tint = TigerWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BookingSuccessReceiptDialog(
    booking: Booking,
    onDismiss: () -> Unit,
    onOpenPaymentProof: () -> Unit,
    onNavigateToMy: () -> Unit = onDismiss
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("booking_success_receipt_dialog"),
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
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(StatusGreenDark)
                        .border(1.5.dp, StatusGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success",
                        tint = StatusGreen,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Court Reserved!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = TigerWhite
                )

                Text(
                    text = "Ref: ${booking.id}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TigerRedLight
                )

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                    border = BorderStroke(1.dp, TigerBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ReceiptRow(label = "Court", value = booking.courtName)
                        ReceiptRow(label = "Date", value = booking.date)
                        ReceiptRow(label = "Time", value = "${booking.startTime} – ${booking.endTime} (${booking.durationHours}h)")
                        ReceiptRow(label = "Player", value = booking.customerName)
                        ReceiptRow(label = "Payment", value = booking.paymentMethod.displayName)
                        if (booking.membershipTierApplied != null) {
                            ReceiptRow(
                                label = "Membership",
                                value = "${booking.membershipTierApplied} (-${formatMWK(booking.membershipDiscountMWK)})"
                            )
                        }
                        ReceiptRow(label = "Status", value = booking.paymentStatus.displayName)
                        HorizontalDivider(color = TigerBorder, modifier = Modifier.padding(vertical = 6.dp))
                        ReceiptRow(label = "Total Amount", value = formatMWK(booking.totalAmountMWK), isBold = true)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (booking.paymentMethod == PaymentMethod.ONLINE_AIRTEL || booking.paymentMethod == PaymentMethod.ONLINE_MPAMBA) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenPaymentProof()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("receipt_upload_proof_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Upload Mobile Money Proof",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                TextButton(
                    onClick = onNavigateToMy,
                    modifier = Modifier.testTag("dismiss_receipt_button")
                ) {
                    Text(
                        text = "View My Bookings",
                        color = TigerWhite,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TigerTextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (isBold) FontWeight.Black else FontWeight.SemiBold,
                color = if (isBold) TigerRedLight else TigerWhite
            )
        )
    }
}
