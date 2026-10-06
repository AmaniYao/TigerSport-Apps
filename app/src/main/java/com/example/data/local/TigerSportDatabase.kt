package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val phone: String,
    val fullName: String,
    val email: String?,
    val membershipLevel: String, // GUEST, PLAY, CLUB, ELITE_PRO
    val membershipStatus: String, // ACTIVE, EXPIRED, CANCELLED
    val membershipExpiryDate: String?,
    val freeSessionsRemaining: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val courtId: String,
    val courtName: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val durationHours: Double,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String?,
    val paymentMethod: String,
    val paymentStatus: String,
    val totalAmountMWK: Long,
    val racketRentals: Int,
    val wilsonBallCans: Int,
    val membershipTierApplied: String?,
    val membershipDiscountMWK: Long,
    val proofImageUri: String?,
    val createdAt: Long,
    val packageSessionsDeducted: Double,
    val rejectionReason: String?
)

@Entity(tableName = "customer_packages")
data class CustomerPackageEntity(
    @PrimaryKey val id: String,
    val customerPhone: String,
    val customerName: String,
    val tierId: String,
    val tierName: String,
    val totalSessions: Double,
    val remainingSessions: Double,
    val expiryDate: String,
    val purchasedAt: Long
)

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE phone = :phone LIMIT 1")
    fun getUserFlow(phone: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE phone = :phone LIMIT 1")
    suspend fun getUserSync(phone: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccountEntity)

    @Update
    suspend fun updateUser(user: UserAccountEntity)

    @Query("UPDATE user_accounts SET membershipLevel = :level, membershipStatus = 'ACTIVE', membershipExpiryDate = :expiry, freeSessionsRemaining = :freeSessions WHERE phone = :phone")
    suspend fun updateMembership(phone: String, level: String, expiry: String, freeSessions: Int)
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY date DESC, startTime ASC")
    fun getAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE date = :date ORDER BY startTime ASC")
    fun getBookingsForDate(date: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE customerPhone = :phone ORDER BY date DESC, startTime DESC")
    fun getBookingsForCustomer(phone: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun getBookingById(id: String): BookingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("UPDATE bookings SET paymentStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE bookings SET proofImageUri = :uri, paymentStatus = 'PENDING_VERIFICATION' WHERE id = :id")
    suspend fun updateProof(id: String, uri: String)
}

@Dao
interface CustomerPackageDao {
    @Query("SELECT * FROM customer_packages WHERE customerPhone = :phone ORDER BY purchasedAt DESC LIMIT 1")
    fun getActivePackage(phone: String): Flow<CustomerPackageEntity?>

    @Query("SELECT * FROM customer_packages WHERE customerPhone = :phone ORDER BY purchasedAt DESC LIMIT 1")
    suspend fun getActivePackageSync(phone: String): CustomerPackageEntity?

    @Query("SELECT * FROM customer_packages ORDER BY purchasedAt DESC")
    fun getAllPackages(): Flow<List<CustomerPackageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackage(pkg: CustomerPackageEntity)

    @Query("UPDATE customer_packages SET remainingSessions = remainingSessions - :sessions WHERE id = :packageId")
    suspend fun deductSessions(packageId: String, sessions: Double)

    @Query("UPDATE customer_packages SET remainingSessions = remainingSessions + :sessions WHERE id = :packageId")
    suspend fun restoreSessions(packageId: String, sessions: Double)
}

@Database(
    entities = [BookingEntity::class, CustomerPackageEntity::class, UserAccountEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TigerSportDatabase : RoomDatabase() {
    abstract fun bookingDao(): BookingDao
    abstract fun customerPackageDao(): CustomerPackageDao
    abstract fun userAccountDao(): UserAccountDao

    companion object {
        @Volatile
        private var INSTANCE: TigerSportDatabase? = null

        fun getDatabase(context: Context): TigerSportDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TigerSportDatabase::class.java,
                    "tiger_sport_padel_customer.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
