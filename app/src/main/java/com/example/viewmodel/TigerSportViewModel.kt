package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TigerSportRepository
import com.example.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class TigerSportViewModel(application: Application) : AndroidViewModel(application) {
    val repository = TigerSportRepository(application)
    val sessionManager = com.example.data.local.SessionManager(application)

    val courts = repository.courts
    val packageTiers = repository.packageTiers
    val rateCard = repository.rateCard

    // Facility Selection: Padel vs Multipurpose
    private val _selectedFacility = MutableStateFlow(FacilityType.PADEL)
    val selectedFacility: StateFlow<FacilityType> = _selectedFacility.asStateFlow()

    val courtsForFacility: StateFlow<List<Court>> = _selectedFacility.map { facility ->
        courts.filter { it.facility == facility }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), courts.filter { it.facility == FacilityType.PADEL })

    // Contact hotline config from backend
    val contactConfig: StateFlow<ContactConfig> = repository.contactConfig

    // Active customer user account - persisted via SessionManager
    private val _userPhone = MutableStateFlow(sessionManager.getLoggedInPhone() ?: "")
    val userPhone: StateFlow<String> = _userPhone.asStateFlow()

    val currentUser: StateFlow<UserAccount?> = _userPhone
        .flatMapLatest { phone ->
            if (phone.isBlank()) flowOf(null)
            else repository.getUserAccountFlow(phone)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isUserLoggedIn: StateFlow<Boolean> = _userPhone
        .map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), sessionManager.isLoggedIn())

    // Booking form state
    private val _selectedDate = MutableStateFlow(repository.getTodayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedCourt = MutableStateFlow(courts.first())
    val selectedCourt: StateFlow<Court> = _selectedCourt.asStateFlow()

    private val _selectedStartTime = MutableStateFlow(getNextAvailableStartTime(repository.getTodayDateString()))
    val selectedStartTime: StateFlow<String> = _selectedStartTime.asStateFlow()

    private val _selectedDurationHours = MutableStateFlow(1.0)
    val selectedDurationHours: StateFlow<Double> = _selectedDurationHours.asStateFlow()

    private val _addOns = MutableStateFlow(AddOns())
    val addOns: StateFlow<AddOns> = _addOns.asStateFlow()

    private val _guestName = MutableStateFlow("")
    val guestName: StateFlow<String> = _guestName.asStateFlow()

    private val _guestPhone = MutableStateFlow("+265 ")
    val guestPhone: StateFlow<String> = _guestPhone.asStateFlow()

    private val _guestEmail = MutableStateFlow("")
    val guestEmail: StateFlow<String> = _guestEmail.asStateFlow()

    private val _selectedPaymentMethod = MutableStateFlow(PaymentMethod.ONLINE_AIRTEL)
    val selectedPaymentMethod: StateFlow<PaymentMethod> = _selectedPaymentMethod.asStateFlow()

    // All bookings from Room (reactive)
    val allBookings: StateFlow<List<Booking>> = repository.getAllBookingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Slots for selected court & date
    val timeSlots: StateFlow<List<TimeSlot>> = combine(
        _selectedCourt,
        _selectedDate,
        allBookings
    ) { court, date, bookings ->
        repository.generateDailyTimeSlots(court.id, date, bookings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class BookingSlotSelection(
        val court: Court,
        val date: String,
        val startTime: String,
        val duration: Double
    )

    private val _slotSelection = combine(
        _selectedCourt,
        _selectedDate,
        _selectedStartTime,
        _selectedDurationHours
    ) { court, date, startTime, duration ->
        BookingSlotSelection(court, date, startTime, duration)
    }

    // Current price calculation with dynamic membership discount
    val currentPricing: StateFlow<PriceBreakdown> = combine(
        _slotSelection,
        _addOns,
        currentUser
    ) { selection, addons, user ->
        repository.calculatePricing(selection.court, selection.date, selection.startTime, selection.duration, addons, user)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        repository.calculatePricing(courts.first(), repository.getTodayDateString(), "17:00", 1.5, AddOns(), null)
    )

    // User's bookings
    val myBookings: StateFlow<List<Booking>> = _userPhone
        .flatMapLatest { phone ->
            repository.getCustomerBookingsFlow(phone)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User's active package
    val customerActivePackage: StateFlow<CustomerPackage?> = _userPhone
        .flatMapLatest { phone ->
            repository.getCustomerPackageFlow(phone)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Club events
    private val _clubEvents = MutableStateFlow(repository.clubEvents)
    val clubEvents: StateFlow<List<ClubEvent>> = _clubEvents.asStateFlow()

    // UI Feedback
    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _lastCreatedBooking = MutableStateFlow<Booking?>(null)
    val lastCreatedBooking: StateFlow<Booking?> = _lastCreatedBooking.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            repository.refreshContactConfig()
        }
    }

    fun selectFacility(facility: FacilityType) {
        _selectedFacility.value = facility
        val facilityCourts = courts.filter { it.facility == facility }
        if (facilityCourts.isNotEmpty()) {
            _selectedCourt.value = facilityCourts.first()
        }
        if (facility == FacilityType.MULTIPURPOSE) {
            _addOns.value = AddOns() // Padel only add-ons
        }
    }

    fun dialHotline(context: Context) {
        try {
            val phone = contactConfig.value.hotlinePhone.replace(" ", "")
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            _uiMessage.value = "Unable to open phone dialer."
        }
    }

    fun openWhatsApp(context: Context, customMessage: String? = null) {
        try {
            val rawNumber = contactConfig.value.whatsappNumber.replace("+", "").replace(" ", "").replace("-", "")
            val msg = customMessage ?: contactConfig.value.whatsappPrefillMessage
            val encoded = Uri.encode(msg)
            val url = "https://wa.me/$rawNumber?text=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            _uiMessage.value = "Unable to open WhatsApp."
        }
    }

    fun getNextAvailableStartTime(date: String): String {
        val todayStr = repository.getTodayDateString()
        if (date == todayStr) {
            val cal = java.util.Calendar.getInstance()
            val nowMinutes = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
            val nextSlotMinutes = ((nowMinutes + 29) / 30) * 30
            val opening = repository.rateCard.openingHour * 60
            val closing = repository.rateCard.closingHour * 60
            val clamped = nextSlotMinutes.coerceAtLeast(opening)
            if (clamped < closing) {
                return String.format(java.util.Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
            }
        }
        return "08:00"
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        val todayStr = repository.getTodayDateString()
        if (date == todayStr) {
            val cal = java.util.Calendar.getInstance()
            val nowMinutes = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
            val parts = _selectedStartTime.value.split(":").map { it.toInt() }
            val selMin = parts[0] * 60 + parts[1]
            if (selMin < nowMinutes) {
                _selectedStartTime.value = getNextAvailableStartTime(date)
            }
        }
    }

    fun selectCourt(court: Court) {
        _selectedCourt.value = court
    }

    fun selectStartTime(time: String) {
        _selectedStartTime.value = time
    }

    fun selectDuration(hours: Double) {
        _selectedDurationHours.value = hours
    }

    fun updateAddOns(rackets: Int, wilsonBalls: Int) {
        if (_selectedFacility.value == FacilityType.MULTIPURPOSE) {
            _addOns.value = AddOns() // Padel only
            return
        }
        _addOns.value = AddOns(
            racketRentals = rackets.coerceIn(0, 4),
            wilsonBallCans = wilsonBalls.coerceIn(0, 3)
        )
    }

    fun updateGuestDetails(name: String, phone: String, email: String) {
        _guestName.value = name
        _guestPhone.value = phone
        _guestEmail.value = email
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _selectedPaymentMethod.value = method
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun dismissLastCreatedBooking() {
        _lastCreatedBooking.value = null
    }

    // Customer Account Actions
    fun login(phone: String, onSuccess: () -> Unit = {}) {
        val clean = repository.cleanPhoneNumber(phone)
        if (clean.length < 9) {
            _uiMessage.value = "Please enter a valid phone number"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val user = repository.getUserAccountSync(clean)
            _isSubmitting.value = false
            sessionManager.saveSession(clean)
            _userPhone.value = clean
            if (user != null) {
                _uiMessage.value = "Welcome back, ${user.fullName}!"
            } else {
                repository.registerOrUpdateAccount("Tiger Player", clean, null, MembershipLevel.GUEST)
                _uiMessage.value = "Account created for $clean"
            }
            onSuccess()
        }
    }

    fun register(fullName: String, phone: String, email: String?, onSuccess: () -> Unit = {}) {
        val trimmedName = fullName.trim()
        val trimmedPhone = phone.trim()
        val trimmedEmail = email?.trim()?.ifBlank { null }

        if (trimmedName.isBlank() || trimmedName.length < 2) {
            _uiMessage.value = "Full Name is required"
            return
        }
        val clean = repository.cleanPhoneNumber(trimmedPhone)
        if (clean.length < 9) {
            _uiMessage.value = "Please enter a valid phone number"
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.registerOrUpdateAccount(trimmedName, clean, trimmedEmail, MembershipLevel.GUEST)
            _isSubmitting.value = false
            result.onSuccess {
                sessionManager.saveSession(clean)
                _userPhone.value = clean
                _uiMessage.value = "Welcome to Tiger Sports, $trimmedName!"
                onSuccess()
            }.onFailure {
                _uiMessage.value = it.message ?: "Registration failed"
            }
        }
    }

    fun updateProfile(fullName: String, email: String?) {
        val phone = _userPhone.value
        viewModelScope.launch {
            val current = currentUser.value
            val level = current?.membershipLevel ?: MembershipLevel.GUEST
            repository.registerOrUpdateAccount(fullName, phone, email, level)
            _uiMessage.value = "Profile updated successfully!"
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            try {
                _isSubmitting.value = true
                val credentialManager = androidx.credentials.CredentialManager.create(context)
                val webClientId = context.getString(com.example.R.string.default_web_client_id)
                val googleIdOption = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(webClientId)
                    .build()

                val request = androidx.credentials.GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is androidx.credentials.CustomCredential &&
                    credential.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(credential.data)
                    val authCredential = com.google.firebase.auth.GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                    val authResult = com.google.firebase.auth.FirebaseAuth.getInstance().signInWithCredential(authCredential).await()
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        val displayName = firebaseUser.displayName ?: "Google Player"
                        val phone = if (!firebaseUser.phoneNumber.isNullOrBlank()) firebaseUser.phoneNumber!! else "+26599" + (1000000..9999999).random()
                        val email = firebaseUser.email
                        repository.registerOrUpdateAccount(
                            fullName = displayName,
                            phone = phone,
                            email = email,
                            membershipLevel = MembershipLevel.GUEST
                        )
                        sessionManager.saveSession(phone)
                        _userPhone.value = phone
                        _uiMessage.value = "Welcome to Tiger Sports, $displayName!"
                    }
                }
            } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
                Log.d("TigerSportViewModel", "Google sign-in was cancelled by user")
            } catch (e: Exception) {
                Log.e("TigerSportViewModel", "Google sign-in error", e)
                _uiMessage.value = "Google sign-in failed: ${e.message}"
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun logout() {
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
        sessionManager.clearSession()
        _userPhone.value = ""
        _uiMessage.value = "Logged out"
    }

    // Membership Actions
    fun subscribeMembership(tier: MembershipLevel, paymentMethod: PaymentMethod, onSuccess: () -> Unit) {
        val phone = _userPhone.value
        if (phone.isBlank()) {
            _uiMessage.value = "Please log in or register before joining a membership."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.subscribeMembership(phone, tier, paymentMethod)
            _isSubmitting.value = false
            result.onSuccess {
                _uiMessage.value = "Welcome to ${tier.title}! Your membership is now ACTIVE."
                onSuccess()
            }.onFailure {
                _uiMessage.value = "Membership activation failed: ${it.message}"
            }
        }
    }

    // Submit Booking
    fun submitBooking(
        proofImageUri: String? = null,
        onSuccess: (Booking) -> Unit = {}
    ) {
        val user = currentUser.value
        val name = if (user != null) user.fullName else _guestName.value.trim()
        val phone = if (user != null) user.phone else _guestPhone.value.trim()
        val email = if (user != null) user.email else _guestEmail.value.trim()

        if (name.isBlank()) {
            _uiMessage.value = "Please enter your full name"
            return
        }
        if (phone.length < 9) {
            _uiMessage.value = "Please enter a valid phone number"
            return
        }

        // Validate time slot availability
        val isFree = repository.isRangeAvailable(
            courtId = _selectedCourt.value.id,
            date = _selectedDate.value,
            startTime = _selectedStartTime.value,
            durationHours = _selectedDurationHours.value,
            existingBookings = allBookings.value
        )
        if (!isFree) {
            _uiMessage.value = "Selected time is no longer available. Please select another slot."
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createBooking(
                court = _selectedCourt.value,
                date = _selectedDate.value,
                startTime = _selectedStartTime.value,
                durationHours = _selectedDurationHours.value,
                customerName = name,
                customerPhone = phone,
                customerEmail = email,
                paymentMethod = _selectedPaymentMethod.value,
                addOns = _addOns.value,
                userAccount = user,
                proofImageUri = proofImageUri
            )
            _isSubmitting.value = false

            result.onSuccess { booking ->
                _lastCreatedBooking.value = booking
                _userPhone.value = phone
                _uiMessage.value = "Booking confirmed! Ref: ${booking.id}"
                onSuccess(booking)
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "Booking failed. Please try again."
            }
        }
    }

    fun uploadProof(bookingId: String, imageUri: String) {
        viewModelScope.launch {
            val result = repository.uploadProof(bookingId, imageUri)
            result.onSuccess {
                _uiMessage.value = "Payment proof uploaded! Pending verification."
            }.onFailure {
                _uiMessage.value = "Proof upload failed: ${it.message}"
            }
        }
    }

    fun purchasePackage(
        tier: PackageTier,
        name: String,
        phone: String,
        paymentMethod: PaymentMethod,
        onSuccess: () -> Unit
    ) {
        if (name.isBlank() || phone.length < 8) {
            _uiMessage.value = "Please enter your name and phone number."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.purchasePackage(tier, name, phone, paymentMethod)
            _isSubmitting.value = false
            result.onSuccess { pkg ->
                _userPhone.value = phone
                _uiMessage.value = "Purchased ${pkg.tierName}! ${pkg.totalSessions} hours credited."
                onSuccess()
            }.onFailure {
                _uiMessage.value = "Package purchase error: ${it.message}"
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            val result = repository.cancelBooking(bookingId)
            result.onSuccess {
                _uiMessage.value = "Booking cancelled (package hours restored if applicable)."
            }.onFailure {
                _uiMessage.value = "Failed to cancel booking."
            }
        }
    }

    fun toggleEventRegistration(eventId: String) {
        val user = currentUser.value
        if (user == null) {
            _uiMessage.value = "Please log in to register for events."
            return
        }
        _clubEvents.value = _clubEvents.value.map { event ->
            if (event.id == eventId) {
                if (event.isMembersOnly && (user.membershipLevel == MembershipLevel.GUEST || user.membershipStatus != MembershipStatus.ACTIVE)) {
                    _uiMessage.value = "This event is exclusive to Club & Elite Pro members. Upgrade to join!"
                    event
                } else {
                    val newRegistered = !event.isUserRegistered
                    val countDelta = if (newRegistered) 1 else -1
                    _uiMessage.value = if (newRegistered) "Registered for ${event.title}!" else "Registration cancelled."
                    event.copy(
                        isUserRegistered = newRegistered,
                        currentParticipants = (event.currentParticipants + countDelta).coerceAtLeast(0)
                    )
                }
            } else {
                event
            }
        }
    }
}
