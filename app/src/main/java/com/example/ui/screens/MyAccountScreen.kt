package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel

@Composable
fun MyAccountScreen(
    viewModel: TigerSportViewModel,
    onNavigateToBooking: () -> Unit,
    onNavigateToMembership: () -> Unit,
    onNavigateToPackages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val bookings by viewModel.myBookings.collectAsState()
    val activePackage by viewModel.customerActivePackage.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAuthModal by remember { mutableStateOf(false) }
    var selectedBookingForProof by remember { mutableStateOf<Booking?>(null) }
    var selectedBookingForReceipt by remember { mutableStateOf<Booking?>(null) }
    var bookingTab by remember { mutableIntStateOf(0) } // 0 = Upcoming, 1 = Past

    val todayStr = viewModel.repository.getTodayDateString()
    val upcomingBookings = bookings.filter { it.date >= todayStr && it.paymentStatus != PaymentStatus.CANCELLED }
    val pastBookings = bookings.filter { it.date < todayStr || it.paymentStatus == PaymentStatus.CANCELLED }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("my_account_screen")
    ) {
        // User Profile Header
        if (currentUser != null) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("profile_card"),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(TigerRedContainer)
                                    .border(1.5.dp, TigerRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUser!!.fullName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                    color = TigerRedLight
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = currentUser!!.fullName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = TigerWhite
                                )
                                Text(
                                    text = currentUser!!.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TigerTextSecondary
                                )
                                if (!currentUser!!.email.isNullOrBlank()) {
                                    Text(
                                        text = currentUser!!.email!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TigerTextSecondary
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = TigerTextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAuthModal = true },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Switch Account", fontSize = 12.sp, color = TigerWhite)
                        }

                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.weight(0.8f).height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Log Out", fontSize = 12.sp, color = StatusRed)
                        }
                    }
                }
            }
        } else {
            // Guest Card with Login / Register prompt
            Card(
                modifier = Modifier.fillMaxWidth().testTag("guest_auth_banner"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.5.dp, TigerRed)
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = TigerRed, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Player Account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = TigerWhite)
                    Text("Sign in or create an account to view your bookings and membership perks", style = MaterialTheme.typography.bodySmall, color = TigerTextSecondary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.signInWithGoogle(context) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerWhite),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("google_sign_in_button")
                    ) {
                        Text("Sign in with Google", color = TigerDark, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showAuthModal = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TigerBorder),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("sign_in_button")
                    ) {
                        Text("Phone / Manual Login", color = TigerWhite, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Membership Summary Card
        Card(
            onClick = onNavigateToMembership,
            modifier = Modifier.fillMaxWidth().testTag("account_membership_summary"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (currentUser?.membershipLevel != MembershipLevel.GUEST && currentUser != null) TigerRedContainer else TigerDarkCard
            ),
            border = BorderStroke(1.dp, if (currentUser?.membershipLevel != MembershipLevel.GUEST && currentUser != null) TigerRed else TigerBorder)
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MEMBERSHIP STATUS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                        color = if (currentUser?.membershipLevel != MembershipLevel.GUEST && currentUser != null) TigerRedLight else TigerTextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = currentUser?.membershipLevel?.title ?: "Guest Player",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text(
                        text = if (currentUser?.membershipLevel != MembershipLevel.GUEST && currentUser != null)
                            "Active • -${currentUser!!.membershipLevel.discountPercent}% court rate • ${currentUser!!.freeSessionsRemainingThisMonth}h free sessions"
                        else
                            "Standard court rates • Tap to join Play, Club, or Elite Pro",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TigerRedLight)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Package Balance Summary Card
        Card(
            onClick = onNavigateToPackages,
            modifier = Modifier.fillMaxWidth().testTag("account_package_summary"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
            border = BorderStroke(1.dp, TigerBorder)
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PREPAID PACKAGE HOURS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp), color = TigerTextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (activePackage != null)
                            "${activePackage?.remainingSessions}h remaining of ${activePackage?.totalSessions}h"
                        else
                            "No active prepaid package",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = if (activePackage != null) CourtCyan else TigerWhite
                    )
                    Text(
                        text = if (activePackage != null) "Tier: ${activePackage?.tierName} • Valid 90 days" else "Buy 5, 10, 20 or 30 court hours to save up to 25%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TigerTextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Bookings Header & Tabs
        Text(
            text = "My Court Bookings",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = TigerWhite
        )
        Spacer(modifier = Modifier.height(8.dp))

        TabRow(
            selectedTabIndex = bookingTab,
            containerColor = TigerDarkCard,
            contentColor = TigerRed,
            indicator = {},
            divider = {},
            modifier = Modifier.clip(RoundedCornerShape(10.dp))
        ) {
            Tab(
                selected = bookingTab == 0,
                onClick = { bookingTab = 0 },
                text = { Text("Upcoming (${upcomingBookings.size})", fontWeight = FontWeight.Bold, color = if (bookingTab == 0) TigerWhite else TigerTextSecondary) },
                modifier = Modifier.background(if (bookingTab == 0) TigerRed else Color.Transparent)
            )
            Tab(
                selected = bookingTab == 1,
                onClick = { bookingTab = 1 },
                text = { Text("Past History (${pastBookings.size})", fontWeight = FontWeight.Bold, color = if (bookingTab == 1) TigerWhite else TigerTextSecondary) },
                modifier = Modifier.background(if (bookingTab == 1) TigerRed else Color.Transparent)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val currentList = if (bookingTab == 0) upcomingBookings else pastBookings
        if (currentList.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.SportsTennis, contentDescription = null, tint = TigerTextMuted, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No bookings found in this view", style = MaterialTheme.typography.bodyMedium, color = TigerTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onNavigateToBooking, colors = ButtonDefaults.buttonColors(containerColor = TigerRed)) {
                        Text("Book a Court")
                    }
                }
            }
        } else {
            currentList.forEach { booking ->
                CustomerBookingCard(
                    booking = booking,
                    onViewReceipt = { selectedBookingForReceipt = booking },
                    onUploadProof = { selectedBookingForProof = booking },
                    onCancelBooking = { viewModel.cancelBooking(booking.id) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Edit Profile Dialog
    if (showEditProfileDialog && currentUser != null) {
        var name by remember { mutableStateOf(currentUser!!.fullName) }
        var email by remember { mutableStateOf(currentUser!!.email ?: "") }

        Dialog(onDismissRequest = { showEditProfileDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkSurface),
                border = BorderStroke(1.dp, TigerRed)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Edit Profile", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = TigerWhite)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            viewModel.updateProfile(name, email)
                            showEditProfileDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }

    // Login / Register Modal
    if (showAuthModal) {
        var isRegisterTab by remember { mutableStateOf(false) }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("+265 ") }
        var email by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAuthModal = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkSurface),
                border = BorderStroke(1.5.dp, TigerRed)
            ) {
                Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        text = if (isRegisterTab) "Create Tiger Sports Account" else "Welcome Back",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = TigerWhite
                    )
                    Text("Access member pricing & session history", style = MaterialTheme.typography.bodySmall, color = TigerTextSecondary)

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isRegisterTab) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number (+265) *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                    if (isRegisterTab) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (isRegisterTab) {
                                viewModel.register(name, phone, email)
                            } else {
                                viewModel.login(phone)
                            }
                            showAuthModal = false
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                    ) {
                        Text(if (isRegisterTab) "Create Account" else "Log In", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(onClick = { isRegisterTab = !isRegisterTab }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(if (isRegisterTab) "Already registered? Log in" else "Need an account? Register here", color = TigerRedLight)
                    }
                }
            }
        }
    }

    // Receipts and Proof upload dialogs
    selectedBookingForProof?.let { b ->
        OnlinePaymentInstructionsDialog(
            booking = b,
            onDismiss = { selectedBookingForProof = null },
            onProofUploaded = { uri ->
                viewModel.uploadProof(b.id, uri.toString())
                selectedBookingForProof = null
            }
        )
    }

    selectedBookingForReceipt?.let { b ->
        BookingSuccessReceiptDialog(
            booking = b,
            onDismiss = { selectedBookingForReceipt = null },
            onOpenPaymentProof = {
                selectedBookingForReceipt = null
                selectedBookingForProof = b
            }
        )
    }
}
