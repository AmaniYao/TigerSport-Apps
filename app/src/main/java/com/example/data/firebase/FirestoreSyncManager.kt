package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "FirestoreSyncManager"

class FirestoreSyncManager(private val context: Context) {
    // CRITICAL: Always pass the named database ID from firebase_applet_config.xml
    private val databaseId: String = context.getString(R.string.firestore_database_id)
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    private var bookingsListener: ListenerRegistration? = null

    /**
     * Listens in real-time to the shared Cloud Firestore "bookings" collection.
     * When the Staff/Admin app creates, confirms, or modifies a booking,
     * this callback is triggered immediately to synchronize local state.
     */
    fun startListeningToBookings(
        onBookingReceived: (Booking) -> Unit,
        onError: (Exception) -> Unit = {}
    ) {
        if (bookingsListener != null) return

        Log.d(TAG, "Starting real-time listener on Cloud Firestore bookings (DB: $databaseId)")

        bookingsListener = firestore.collection("bookings")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Firestore bookings listener encountered an error: ${error.message}", error)
                    onError(error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    for (doc in snapshot.documents) {
                        try {
                            val id = doc.getString("id") ?: doc.id
                            val courtId = doc.getString("courtId") ?: "court-1"
                            val courtName = doc.getString("courtName") ?: "Court 1"
                            val date = doc.getString("date") ?: ""
                            val startTime = doc.getString("startTime") ?: "08:00"
                            val endTime = doc.getString("endTime") ?: "09:00"
                            val durationHours = doc.getDouble("durationHours") ?: 1.0
                            val customerName = doc.getString("customerName") ?: "Guest"
                            val customerPhone = doc.getString("customerPhone") ?: ""
                            val customerEmail = doc.getString("customerEmail")

                            val totalPrice = doc.getLong("totalPrice")
                                ?: doc.getLong("totalAmountMWK")
                                ?: 0L

                            val paymentMethodStr = doc.getString("paymentMethod") ?: "ONLINE_AIRTEL"
                            val paymentMethod = try {
                                PaymentMethod.valueOf(paymentMethodStr)
                            } catch (_: Exception) {
                                when (paymentMethodStr.uppercase()) {
                                    "ONLINE" -> PaymentMethod.ONLINE_AIRTEL
                                    "VENUE" -> PaymentMethod.VENUE
                                    "PACKAGE" -> PaymentMethod.PACKAGE
                                    else -> PaymentMethod.ONLINE_AIRTEL
                                }
                            }

                            val statusStr = (doc.getString("status") ?: doc.getString("paymentStatus") ?: "PENDING").uppercase()
                            val paymentStatus = when (statusStr) {
                                "CONFIRMED", "PAID" -> PaymentStatus.PAID
                                "PENDING_VERIFICATION", "PENDING" -> PaymentStatus.PENDING_VERIFICATION
                                "PENDING_VENUE_PAYMENT", "VENUE" -> PaymentStatus.PENDING_VENUE_PAYMENT
                                "CANCELLED", "EXPIRED" -> PaymentStatus.CANCELLED
                                "REJECTED" -> PaymentStatus.REJECTED
                                else -> PaymentStatus.PENDING_VERIFICATION
                            }

                            val rackets = (doc.getLong("racketsCount") ?: doc.getLong("racketRentals") ?: 0L).toInt()
                            val balls = (doc.getLong("ballsCount") ?: doc.getLong("wilsonBallCans") ?: 0L).toInt()
                            val proofUrl = doc.getString("proofImageUrl") ?: doc.getString("proofImageUri")

                            val booking = Booking(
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
                                paymentMethod = paymentMethod,
                                paymentStatus = paymentStatus,
                                totalAmountMWK = totalPrice,
                                addOns = AddOns(racketRentals = rackets, wilsonBallCans = balls),
                                membershipTierApplied = doc.getString("membershipTierApplied"),
                                membershipDiscountMWK = doc.getLong("membershipDiscountMWK") ?: 0L,
                                proofImageUri = proofUrl,
                                createdAt = System.currentTimeMillis(),
                                packageSessionsDeducted = if (paymentMethod == PaymentMethod.PACKAGE) durationHours else 0.0
                            )

                            onBookingReceived(booking)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error parsing Firestore booking doc ${doc.id}", e)
                        }
                    }
                }
            }
    }

    fun stopListening() {
        bookingsListener?.remove()
        bookingsListener = null
    }

    /**
     * Pushes a booking created by the client into Cloud Firestore.
     * The Staff/Admin app will immediately see this new booking in real time.
     */
    suspend fun saveBookingToFirestore(booking: Booking): Result<Unit> {
        return try {
            val isoDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(booking.createdAt))

            val statusString = when (booking.paymentStatus) {
                PaymentStatus.PAID -> "CONFIRMED"
                PaymentStatus.PENDING_VERIFICATION -> "PENDING"
                PaymentStatus.PENDING_VENUE_PAYMENT -> "PENDING"
                PaymentStatus.CANCELLED -> "CANCELLED"
                PaymentStatus.REJECTED -> "REJECTED"
            }

            val docData = hashMapOf(
                "id" to booking.id,
                "courtId" to booking.courtId,
                "courtName" to booking.courtName,
                "facilityType" to if (booking.courtId.contains("mp")) "MULTIPURPOSE" else "PADEL",
                "date" to booking.date,
                "startTime" to booking.startTime,
                "endTime" to booking.endTime,
                "durationHours" to booking.durationHours,
                "customerName" to booking.customerName,
                "customerPhone" to booking.customerPhone,
                "customerEmail" to (booking.customerEmail ?: ""),
                "totalPrice" to booking.totalAmountMWK,
                "totalAmountMWK" to booking.totalAmountMWK,
                "paymentMethod" to booking.paymentMethod.name,
                "status" to statusString,
                "paymentStatus" to booking.paymentStatus.name,
                "racketsCount" to booking.addOns.racketRentals,
                "racketRentals" to booking.addOns.racketRentals,
                "ballsCount" to booking.addOns.wilsonBallCans,
                "wilsonBallCans" to booking.addOns.wilsonBallCans,
                "proofImageUrl" to (booking.proofImageUri ?: ""),
                "proofImageUri" to (booking.proofImageUri ?: ""),
                "cancellationFee" to 0L,
                "membershipTierApplied" to (booking.membershipTierApplied ?: ""),
                "membershipDiscountMWK" to booking.membershipDiscountMWK,
                "createdAt" to isoDate,
                "updatedAt" to isoDate
            )

            firestore.collection("bookings")
                .document(booking.id)
                .set(docData, SetOptions.merge())
                .await()

            Log.d(TAG, "Successfully synced booking ${booking.id} to Cloud Firestore")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync booking ${booking.id} to Cloud Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Updates payment proof in Cloud Firestore so Tiger Sports Staff can verify the payment screenshot.
     */
    suspend fun updatePaymentProof(bookingId: String, proofUri: String): Result<Unit> {
        return try {
            val updateData = mapOf(
                "proofImageUrl" to proofUri,
                "proofImageUri" to proofUri,
                "status" to "PENDING",
                "paymentStatus" to "PENDING_VERIFICATION",
                "updatedAt" to SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date())
            )
            firestore.collection("bookings")
                .document(bookingId)
                .update(updateData)
                .await()
            Log.d(TAG, "Payment proof updated for $bookingId in Cloud Firestore")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update payment proof for $bookingId in Cloud Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Updates cancellation status and charges the cancellation fee according to policy in Cloud Firestore.
     */
    suspend fun cancelBookingInFirestore(bookingId: String, fee: Long): Result<Unit> {
        return try {
            val updateData = mapOf(
                "status" to "CANCELLED",
                "paymentStatus" to "CANCELLED",
                "cancellationFee" to fee,
                "updatedAt" to SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date())
            )
            firestore.collection("bookings")
                .document(bookingId)
                .update(updateData)
                .await()
            Log.d(TAG, "Booking $bookingId marked CANCELLED in Cloud Firestore")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel booking $bookingId in Cloud Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Pushes purchased package details to Firestore for staff tracking.
     */
    suspend fun saveCustomerPackage(
        id: String,
        phone: String,
        packageName: String,
        sessions: Double,
        expiryDate: String
    ): Result<Unit> {
        return try {
            val data = hashMapOf(
                "id" to id,
                "customerPhone" to phone,
                "packageName" to packageName,
                "totalSessions" to sessions,
                "remainingSessions" to sessions,
                "expiresAt" to expiryDate,
                "status" to "ACTIVE"
            )
            firestore.collection("customer_packages")
                .document(id)
                .set(data, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Pushes membership subscription to Firestore for staff verification.
     */
    suspend fun saveCustomerMembership(
        id: String,
        phone: String,
        tier: String,
        validUntil: String
    ): Result<Unit> {
        return try {
            val data = hashMapOf(
                "id" to id,
                "customerPhone" to phone,
                "tier" to tier,
                "status" to "ACTIVE",
                "validUntil" to validUntil
            )
            firestore.collection("customer_memberships")
                .document(id)
                .set(data, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Seeds initial court and config documents in Cloud Firestore if they do not exist yet.
     */
    suspend fun ensureInitialDataSeeded(courts: List<Court>) {
        try {
            for (court in courts) {
                val courtDoc = hashMapOf(
                    "id" to court.id,
                    "name" to court.name,
                    "type" to if (court.isCovered) "COVERED" else "OPEN",
                    "facilityType" to court.facility.name,
                    "subtitle" to court.subtitle,
                    "isActive" to true
                )
                firestore.collection("courts")
                    .document(court.id)
                    .set(courtDoc, SetOptions.merge())
                    .await()
            }

            val hotlineConfig = hashMapOf(
                "key" to "hotline_phone",
                "value" to "+265981150000",
                "description" to "Tiger Sports Hotline Phone"
            )
            val whatsappConfig = hashMapOf(
                "key" to "whatsapp_number",
                "value" to "+265981150000",
                "description" to "Tiger Sports WhatsApp Number"
            )
            val prefillConfig = hashMapOf(
                "key" to "whatsapp_prefill_message",
                "value" to "Hi Tiger Sports, I want to book a court.",
                "description" to "WhatsApp message prefill"
            )
            firestore.collection("config").document("hotline_phone").set(hotlineConfig, SetOptions.merge()).await()
            firestore.collection("config").document("whatsapp_number").set(whatsappConfig, SetOptions.merge()).await()
            firestore.collection("config").document("whatsapp_prefill_message").set(prefillConfig, SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.w(TAG, "Non-fatal error seeding Firestore initial metadata: ${e.message}")
        }
    }
}
