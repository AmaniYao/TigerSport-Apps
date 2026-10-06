package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.viewmodel.TigerSportViewModel

@Composable
fun AuthScreen(
    viewModel: TigerSportViewModel,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val isSubmitting by viewModel.isSubmitting.collectAsState()

    var isRegisterTab by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+265 ") }
    var email by remember { mutableStateOf("") }

    var fullNameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TigerDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Club Emblem / Branding
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(TigerDarkCardElevated)
                    .border(2.dp, TigerRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.tiger_sport_icon_emblem),
                    contentDescription = "Tiger Sports Emblem",
                    modifier = Modifier.size(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "TIGER SPORTS",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                ),
                color = TigerWhite
            )

            Text(
                text = "24/7 PADEL CLUB • MALAWI",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = TigerRedLight
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Auth Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TigerDarkCard),
                border = BorderStroke(1.dp, TigerBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Segmented Switch: Log In vs Create Account
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(TigerDarkCardElevated, RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!isRegisterTab) TigerRed else TigerDarkCardElevated)
                                .clickable {
                                    isRegisterTab = false
                                    fullNameError = null
                                    phoneError = null
                                }
                                .testTag("auth_tab_login"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Log In",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (!isRegisterTab) FontWeight.Black else FontWeight.Medium
                                ),
                                color = if (!isRegisterTab) TigerWhite else TigerTextSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isRegisterTab) TigerRed else TigerDarkCardElevated)
                                .clickable {
                                    isRegisterTab = true
                                    fullNameError = null
                                    phoneError = null
                                }
                                .testTag("auth_tab_register"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create Account",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isRegisterTab) FontWeight.Black else FontWeight.Medium
                                ),
                                color = if (isRegisterTab) TigerWhite else TigerTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (isRegisterTab) "Create Your Player Account" else "Welcome Back",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TigerWhite
                    )

                    Text(
                        text = if (isRegisterTab)
                            "Full name and phone are mandatory. Email is optional."
                        else
                            "Log in with your mobile number to access your bookings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TigerTextSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )

                    // REGISTRATION FIELDS
                    AnimatedVisibility(visible = isRegisterTab) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    if (it.isNotBlank()) fullNameError = null
                                },
                                label = { Text("Full Name (Mandatory) *") },
                                placeholder = { Text("e.g. Kondwani Banda") },
                                isError = fullNameError != null,
                                supportingText = {
                                    fullNameError?.let { Text(it, color = TigerRed) }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = TigerRedLight)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_fullname_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TigerWhite,
                                    unfocusedTextColor = TigerWhite,
                                    focusedBorderColor = TigerRed,
                                    unfocusedBorderColor = TigerBorder
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // PHONE NUMBER (Mandatory for both)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            if (it.length >= 8) phoneError = null
                        },
                        label = { Text("Phone Number (+265) *") },
                        placeholder = { Text("+265 99 123 4567") },
                        isError = phoneError != null,
                        supportingText = {
                            phoneError?.let { Text(it, color = TigerRed) }
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = TigerRedLight)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_phone_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TigerWhite,
                            unfocusedTextColor = TigerWhite,
                            focusedBorderColor = TigerRed,
                            unfocusedBorderColor = TigerBorder
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = if (isRegisterTab) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            onDone = {
                                focusManager.clearFocus()
                                submitAuth(
                                    isRegisterTab = isRegisterTab,
                                    fullName = fullName,
                                    phone = phone,
                                    email = email,
                                    viewModel = viewModel,
                                    onFullNameError = { fullNameError = it },
                                    onPhoneError = { phoneError = it },
                                    onSuccess = onAuthSuccess
                                )
                            }
                        )
                    )

                    // EMAIL FIELD (Optional for registration)
                    AnimatedVisibility(visible = isRegisterTab) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email (Optional)") },
                                placeholder = { Text("Optional for e-receipts") },
                                leadingIcon = {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = TigerTextSecondary)
                                },
                                supportingText = {
                                    Text("Optional • You can leave this blank", color = TigerTextSecondary)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_email_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TigerWhite,
                                    unfocusedTextColor = TigerWhite,
                                    focusedBorderColor = TigerRed,
                                    unfocusedBorderColor = TigerBorder
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        submitAuth(
                                            isRegisterTab = true,
                                            fullName = fullName,
                                            phone = phone,
                                            email = email,
                                            viewModel = viewModel,
                                            onFullNameError = { fullNameError = it },
                                            onPhoneError = { phoneError = it },
                                            onSuccess = onAuthSuccess
                                        )
                                    }
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // PRIMARY SUBMIT BUTTON
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            submitAuth(
                                isRegisterTab = isRegisterTab,
                                fullName = fullName,
                                phone = phone,
                                email = email,
                                viewModel = viewModel,
                                onFullNameError = { fullNameError = it },
                                onPhoneError = { phoneError = it },
                                onSuccess = onAuthSuccess
                            )
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_submit_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TigerRed)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = TigerWhite, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (isRegisterTab) "CREATE ACCOUNT" else "LOG IN",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = TigerWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Google Sign-In Option
                    OutlinedButton(
                        onClick = { viewModel.signInWithGoogle(context) },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_google_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TigerBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TigerWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = TigerWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Switch Mode Text Button
                    TextButton(
                        onClick = {
                            isRegisterTab = !isRegisterTab
                            fullNameError = null
                            phoneError = null
                        }
                    ) {
                        Text(
                            text = if (isRegisterTab)
                                "Already registered? Log in here"
                            else
                                "New player? Create an account",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TigerRedLight
                        )
                    }
                }
            }
        }
    }
}

private fun submitAuth(
    isRegisterTab: Boolean,
    fullName: String,
    phone: String,
    email: String,
    viewModel: TigerSportViewModel,
    onFullNameError: (String?) -> Unit,
    onPhoneError: (String?) -> Unit,
    onSuccess: () -> Unit
) {
    var hasError = false

    if (isRegisterTab) {
        if (fullName.trim().isBlank()) {
            onFullNameError("Full Name is required")
            hasError = true
        } else if (fullName.trim().length < 2) {
            onFullNameError("Full Name must be at least 2 characters")
            hasError = true
        } else {
            onFullNameError(null)
        }
    }

    val cleanPhone = viewModel.repository.cleanPhoneNumber(phone)
    if (cleanPhone.length < 8) {
        onPhoneError("Please enter a valid phone number")
        hasError = true
    } else {
        onPhoneError(null)
    }

    if (hasError) return

    if (isRegisterTab) {
        viewModel.register(
            fullName = fullName.trim(),
            phone = cleanPhone,
            email = email.trim().ifBlank { null },
            onSuccess = onSuccess
        )
    } else {
        viewModel.login(
            phone = cleanPhone,
            onSuccess = onSuccess
        )
    }
}
