package com.example.data

import android.content.Context
import android.net.Uri
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

data class RechargePackage(
    val id: String,
    val baseCoins: Int,
    val bonusCoins: Int,
    val amountInr: Int,
    val badge: String = "",
    val shortLabel: String = ""
) {
    val totalCoins: Int get() = baseCoins + bonusCoins
}

val OFFICIAL_RECHARGE_PACKAGES: List<RechargePackage> = listOf(
    RechargePackage(id = "diamond_10l", baseCoins = 1_000_000, bonusCoins = 0, amountInr = 110, shortLabel = "10L"),
    RechargePackage(id = "diamond_20l", baseCoins = 2_000_000, bonusCoins = 0, amountInr = 220, shortLabel = "20L"),
    RechargePackage(id = "diamond_30l", baseCoins = 3_000_000, bonusCoins = 0, amountInr = 330, shortLabel = "30L"),
    RechargePackage(id = "diamond_40l", baseCoins = 4_000_000, bonusCoins = 0, amountInr = 440, shortLabel = "40L"),
    RechargePackage(id = "diamond_50l", baseCoins = 5_000_000, bonusCoins = 0, amountInr = 550, badge = "Popular", shortLabel = "50L"),
    RechargePackage(id = "diamond_60l", baseCoins = 6_000_000, bonusCoins = 0, amountInr = 660, shortLabel = "60L"),
    RechargePackage(id = "diamond_70l", baseCoins = 7_000_000, bonusCoins = 0, amountInr = 770, shortLabel = "70L"),
    RechargePackage(id = "diamond_80l", baseCoins = 8_000_000, bonusCoins = 0, amountInr = 880, shortLabel = "80L"),
    RechargePackage(id = "diamond_90l", baseCoins = 9_000_000, bonusCoins = 0, amountInr = 990, shortLabel = "90L"),
    RechargePackage(id = "diamond_1cr", baseCoins = 10_000_000, bonusCoins = 0, amountInr = 1100, badge = "Best Value", shortLabel = "1Cr")
)

@Keep
@IgnoreExtraProperties
data class PaymentConfigRecord(
    val upiId: String = CoinRechargeRepository.DEFAULT_UPI_ID,
    val merchantName: String = CoinRechargeRepository.DEFAULT_MERCHANT_NAME,
    val defaultLink: String = CoinRechargeRepository.DEFAULT_PAYU_LINK,
    val universalPaymentUrl: String = CoinRechargeRepository.DEFAULT_PAYU_LINK,
    val pack100Url: String = "",
    val pack250Url: String = "",
    val pack500Url: String = "",
    val pack1000Url: String = "",
    val pack5000Url: String = "",
    val pack10000Url: String = "",
    val updatedByUid: String = "",
    val updatedAtMs: Long = 0L
) {
    fun resolveUrlForPackage(packageId: String): String {
        val specific = when (packageId) {
            "pack_100" -> pack100Url
            "pack_250" -> pack250Url
            "pack_500" -> pack500Url
            "pack_1000" -> pack1000Url
            "pack_5000" -> pack5000Url
            "pack_10000" -> pack10000Url
            else -> ""
        }.trim()
        if (CoinRechargeRepository.isValidHttpsPaymentUrl(specific)) return specific
        val primary = defaultLink.trim()
        if (CoinRechargeRepository.isValidHttpsPaymentUrl(primary)) return primary
        val universal = universalPaymentUrl.trim()
        if (CoinRechargeRepository.isValidHttpsPaymentUrl(universal)) return universal
        return CoinRechargeRepository.DEFAULT_PAYU_LINK
    }
}

@Keep
@IgnoreExtraProperties
data class RechargeOrderRecord(
    val orderId: String = "",
    val uid: String = "",
    val authUid: String = "",
    val userNumericId: String = "",
    val userEmail: String = "",
    val username: String = "",
    val packageId: String = "",
    val baseCoins: Int = 0,
    val bonusCoins: Int = 0,
    val packageCoins: Int = 0,
    val packageDiamonds: Int = 0,
    val amountINR: Int = 0,
    val paymentRef: String = "",
    val status: String = "pending",
    val reviewedByUid: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

class CoinRechargeRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to continue.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true && user.isEmailVerified
    }

    companion object {
        const val ADMIN_EMAIL = "taufikahamad2005@gmail.com"
        const val DEFAULT_UPI_ID = "paytm.s27wxi1@pty"
        const val DEFAULT_MERCHANT_NAME = "Taufik Ahamad"
        const val UPI_TRANSACTION_NOTE = "VoiceClubDiamonds"
        const val DEFAULT_PAYU_LINK = "https://u.payu.in/PAYUMN/Drn2WYQtyMaA"
        private const val MAX_WALLET_COINS = 1_000_000_000L
        private val UTR_REGEX = Regex("^[0-9]{12}$")
        private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,32}$")

        fun isValidUtr(input: String): Boolean = UTR_REGEX.matches(input.trim())

        fun isValidUpiId(input: String): Boolean = UPI_REGEX.matches(input.trim())

        /** Formats numbers in Indian numbering style (e.g. 1,00,000 .. 10,00,000) consistently across all JVM/Android locales. */
        fun formatIndianNumber(value: Long): String {
            val isNegative = value < 0
            val digits = kotlin.math.abs(value).toString()
            if (digits.length <= 3) return if (isNegative) "-$digits" else digits
            val lastThree = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            return (if (isNegative) "-" else "") + "$groupedRest,$lastThree"
        }

        fun formatIndianNumber(value: Int): String = formatIndianNumber(value.toLong())

        fun buildUpiPaymentUri(
            upiId: String,
            merchantName: String,
            amountInr: Int,
            note: String = UPI_TRANSACTION_NOTE
        ): String {
            val safeUpi = upiId.trim().ifBlank { DEFAULT_UPI_ID }
            val safeName = merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME }
            val encodedName = URLEncoder.encode(safeName, "UTF-8").replace("+", "%20")
            val encodedNote = URLEncoder.encode(note.trim().ifBlank { UPI_TRANSACTION_NOTE }, "UTF-8").replace("+", "%20")
            return "upi://pay?pa=$safeUpi&pn=$encodedName&am=$amountInr&cu=INR&tn=$encodedNote"
        }

        fun isValidHttpsPaymentUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.length > 512 || trimmed.any { it.isWhitespace() }) return false
            if (!trimmed.startsWith("https://")) return false
            val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
            return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
        }

        fun isOptionalHttpsPaymentUrl(url: String): Boolean {
            val trimmed = url.trim()
            return trimmed.isEmpty() || isValidHttpsPaymentUrl(trimmed)
        }
    }

    fun observePaymentConfig(): Flow<PaymentConfigRecord> {
        val path = "settings/paymentConfig"
        return firestore.collection("settings").document("paymentConfig")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    PaymentConfigRecord()
                } else {
                    val savedUpi = snap.getString("upiId").orEmpty().trim()
                    val savedMerchantName = snap.getString("merchantName").orEmpty().trim()
                    val effectiveUpi = if (isValidUpiId(savedUpi)) savedUpi else DEFAULT_UPI_ID
                    val effectiveMerchantName = savedMerchantName.ifBlank { DEFAULT_MERCHANT_NAME }
                    val savedDefault = snap.getString("defaultLink").orEmpty().trim()
                    val savedUniversal = snap.getString("universalPaymentUrl").orEmpty().trim()
                    val effectivePrimary = when {
                        isValidHttpsPaymentUrl(savedDefault) -> savedDefault
                        isValidHttpsPaymentUrl(savedUniversal) -> savedUniversal
                        else -> DEFAULT_PAYU_LINK
                    }
                    PaymentConfigRecord(
                        upiId = effectiveUpi,
                        merchantName = effectiveMerchantName,
                        defaultLink = effectivePrimary,
                        universalPaymentUrl = effectivePrimary,
                        pack100Url = snap.getString("pack100Url").orEmpty(),
                        pack250Url = snap.getString("pack250Url").orEmpty(),
                        pack500Url = snap.getString("pack500Url").orEmpty(),
                        pack1000Url = snap.getString("pack1000Url").orEmpty(),
                        pack5000Url = snap.getString("pack5000Url").orEmpty(),
                        pack10000Url = snap.getString("pack10000Url").orEmpty(),
                        updatedByUid = snap.getString("updatedByUid").orEmpty(),
                        updatedAtMs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDate()?.time ?: 0L
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path)
                emit(PaymentConfigRecord())
            }
    }

    /**
     * Seeds /settings/paymentConfig with default Merchant UPI & PayU link on admin login,
     * and backfills missing upiId/merchantName on legacy documents.
     */
    suspend fun ensureDefaultPaymentConfigExists() {
        if (!isCurrentUserAdmin()) return
        val path = "settings/paymentConfig"
        try {
            val uid = requireUserId()
            val ref = firestore.collection("settings").document("paymentConfig")
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "upiId" to DEFAULT_UPI_ID,
                    "merchantName" to DEFAULT_MERCHANT_NAME,
                    "defaultLink" to DEFAULT_PAYU_LINK,
                    "universalPaymentUrl" to DEFAULT_PAYU_LINK,
                    "pack100Url" to "",
                    "pack250Url" to "",
                    "pack500Url" to "",
                    "pack1000Url" to "",
                    "pack5000Url" to "",
                    "pack10000Url" to "",
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val missingUpi = snap.getString("upiId").isNullOrBlank()
                val missingName = snap.getString("merchantName").isNullOrBlank()
                if (missingUpi || missingName) {
                    val patch = mutableMapOf<String, Any>(
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (missingUpi) patch["upiId"] = DEFAULT_UPI_ID
                    if (missingName) patch["merchantName"] = DEFAULT_MERCHANT_NAME
                    ref.set(patch, SetOptions.merge()).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun saveUpiConfig(
        upiId: String,
        merchantName: String
    ): Result<Unit> {
        val path = "settings/paymentConfig"
        return try {
            val uid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can update Merchant UPI settings."))
            }
            val cleanedUpi = upiId.trim()
            val cleanedName = merchantName.trim().take(60)
            if (!isValidUpiId(cleanedUpi)) {
                return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. paytm.s27wxi1@pty)."))
            }
            if (cleanedName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter a valid merchant payee name."))
            }
            val ref = firestore.collection("settings").document("paymentConfig")
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "upiId" to cleanedUpi,
                    "merchantName" to cleanedName,
                    "defaultLink" to DEFAULT_PAYU_LINK,
                    "universalPaymentUrl" to DEFAULT_PAYU_LINK,
                    "pack100Url" to "",
                    "pack250Url" to "",
                    "pack500Url" to "",
                    "pack1000Url" to "",
                    "pack5000Url" to "",
                    "pack10000Url" to "",
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.set(
                    mapOf(
                        "upiId" to cleanedUpi,
                        "merchantName" to cleanedName,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentConfig(
        universalUrl: String,
        pack100Url: String,
        pack250Url: String,
        pack500Url: String,
        pack1000Url: String,
        pack5000Url: String,
        pack10000Url: String
    ): Result<Unit> {
        val path = "settings/paymentConfig"
        return try {
            val uid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can update payment links."))
            }
            val cleanedUniversal = universalUrl.trim()
            val all = listOf(
                cleanedUniversal, pack100Url, pack250Url, pack500Url,
                pack1000Url, pack5000Url, pack10000Url
            )
            if (all.any { !isOptionalHttpsPaymentUrl(it) }) {
                return Result.failure(IllegalArgumentException("All payment links must start with https:// or be left blank."))
            }
            val ref = firestore.collection("settings").document("paymentConfig")
            val existing = ref.get().await()
            val currentUpi = existing.getString("upiId")?.trim()?.takeIf { isValidUpiId(it) } ?: DEFAULT_UPI_ID
            val currentMerchant = existing.getString("merchantName")?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_MERCHANT_NAME
            val effectiveDefault = if (cleanedUniversal.isEmpty()) DEFAULT_PAYU_LINK else cleanedUniversal
            val payload = mapOf(
                "upiId" to currentUpi,
                "merchantName" to currentMerchant,
                "defaultLink" to effectiveDefault,
                "universalPaymentUrl" to effectiveDefault,
                "pack100Url" to pack100Url.trim(),
                "pack250Url" to pack250Url.trim(),
                "pack500Url" to pack500Url.trim(),
                "pack1000Url" to pack1000Url.trim(),
                "pack5000Url" to pack5000Url.trim(),
                "pack10000Url" to pack10000Url.trim(),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyOrders(uid: String): Flow<List<RechargeOrderRecord>> {
        val path = "rechargeOrders"
        return firestore.collection("rechargeOrders")
            .whereEqualTo("uid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseOrder)
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeAllPendingOrders(): Flow<List<RechargeOrderRecord>> {
        val path = "rechargeOrders"
        return firestore.collection("rechargeOrders")
            .whereEqualTo("status", "pending")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseOrder)
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun submitRechargeOrder(
        pkg: RechargePackage,
        username: String,
        paymentRefRaw: String,
        userNumericId: String = ""
    ): Result<String> {
        val orderId = "ord_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "rechargeOrders/$orderId"
        return try {
            val uid = requireUserId()
            val utr = paymentRefRaw.trim()
            if (!isValidUtr(utr)) {
                return Result.failure(IllegalArgumentException("Enter a valid 12-digit UTR / Payment Reference ID."))
            }
            val safeEmail = auth.currentUser?.email?.trim()?.lowercase(Locale.ROOT).orEmpty().take(120)
            val safeUsername = username.trim().take(40).ifBlank { "Player ${uid.take(4).uppercase()}" }
            val safeNumericId = userNumericId.trim().takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
            val payload = mapOf(
                "orderId" to orderId,
                "uid" to uid,
                "authUid" to uid,
                "userNumericId" to safeNumericId,
                "userEmail" to safeEmail,
                "username" to safeUsername,
                "packageId" to pkg.id,
                "baseCoins" to pkg.baseCoins,
                "bonusCoins" to pkg.bonusCoins,
                "packageCoins" to pkg.totalCoins,
                "packageDiamonds" to pkg.totalCoins,
                "amountINR" to pkg.amountInr,
                "paymentRef" to utr,
                "utr" to utr,
                "status" to "pending",
                "reviewedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "timestamp" to FieldValue.serverTimestamp()
            )
            firestore.collection("rechargeOrders").document(orderId).set(payload).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveRechargeOrder(orderId: String): Result<Int> {
        val path = "rechargeOrders/$orderId"
        return try {
            val adminUid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can approve orders."))
            }
            val orderRef = firestore.collection("rechargeOrders").document(orderId)
            val creditedCoins = firestore.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
                val status = orderSnap.getString("status").orEmpty()
                if (status != "pending") throw IllegalStateException("Order has already been reviewed.")
                val targetUid = orderSnap.getString("uid").orEmpty()
                if (targetUid.isBlank()) throw IllegalStateException("Order is missing user ID.")
                val diamondsToCredit = (orderSnap.getLong("packageDiamonds")
                    ?: orderSnap.getLong("packageCoins") ?: 0L).toInt()
                if (diamondsToCredit <= 0) throw IllegalStateException("Invalid diamond amount on order.")

                val userRef = firestore.collection("users").document(targetUid)
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("User profile not found for UID: $targetUid")
                val currentDiamonds = userSnap.getLong("diamonds") ?: 0L
                val nextDiamonds = (currentDiamonds + diamondsToCredit.toLong()).coerceAtMost(MAX_WALLET_COINS).toInt()

                tx.update(
                    userRef,
                    mapOf(
                        "diamonds" to nextDiamonds,
                        "coins" to nextDiamonds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "approved",
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                diamondsToCredit
            }.await()
            Result.success(creditedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectRechargeOrder(orderId: String): Result<Unit> {
        val path = "rechargeOrders/$orderId"
        return try {
            val adminUid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can reject orders."))
            }
            val orderRef = firestore.collection("rechargeOrders").document(orderId)
            firestore.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
                if (orderSnap.getString("status") != "pending") {
                    throw IllegalStateException("Order has already been reviewed.")
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "rejected",
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Supports direct seller top-up by either exact User ID (UID) or Email address.
     */
    suspend fun directSellerTopUp(targetIdentifierRaw: String, coinAmount: Int): Result<Int> {
        val identifier = targetIdentifierRaw.trim()
        val initialPath = "users/$identifier"
        return try {
            requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can perform seller top-ups."))
            }
            if (identifier.isBlank()) {
                return Result.failure(IllegalArgumentException("Enter a valid User ID or Email."))
            }
            if (coinAmount !in 1..100_000_000) {
                return Result.failure(IllegalArgumentException("Enter a diamond amount between 1 and 100,000,000."))
            }

            val resolvedUid = when {
                VoiceClubFirestoreRepository.isValidNumericUserId(identifier) -> {
                    val idxSnap = firestore.collection("userIds").document(identifier).get().await()
                    if (!idxSnap.exists()) {
                        return Result.failure(IllegalStateException("No player found with User ID: $identifier"))
                    }
                    idxSnap.getString("authUid")?.takeIf { it.isNotBlank() }
                        ?: return Result.failure(IllegalStateException("Invalid index entry for User ID: $identifier"))
                }
                identifier.contains("@") -> {
                    val querySnap = firestore.collection("users")
                        .whereEqualTo("email", identifier.lowercase(Locale.ROOT))
                        .limit(1)
                        .get()
                        .await()
                    val doc = querySnap.documents.firstOrNull()
                        ?: return Result.failure(IllegalStateException("No user found with email: $identifier"))
                    doc.id
                }
                else -> identifier
            }

            val userRef = firestore.collection("users").document(resolvedUid)
            val updatedBalance = firestore.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("No user found with ID: $resolvedUid")
                val current = snap.getLong("diamonds") ?: 0L
                val next = (current + coinAmount.toLong()).coerceAtMost(MAX_WALLET_COINS).toInt()
                tx.update(
                    userRef,
                    mapOf(
                        "diamonds" to next,
                        "coins" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                next
            }.await()
            Result.success(updatedBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, initialPath)
            Result.failure(e)
        }
    }

    private fun parseOrder(snap: DocumentSnapshot): RechargeOrderRecord? {
        val orderId = snap.getString("orderId") ?: snap.id
        if (orderId.isBlank()) return null
        val ref = snap.getString("utr")?.takeIf { it.isNotBlank() }
            ?: snap.getString("paymentRef").orEmpty()
        val uid = snap.getString("uid").orEmpty()
        return RechargeOrderRecord(
            orderId = orderId,
            uid = uid,
            authUid = snap.getString("authUid")?.takeIf { it.isNotBlank() } ?: uid,
            userNumericId = snap.getString("userNumericId").orEmpty(),
            userEmail = snap.getString("userEmail").orEmpty(),
            username = snap.getString("username").orEmpty(),
            packageId = snap.getString("packageId").orEmpty(),
            baseCoins = (snap.getLong("baseCoins") ?: 0L).toInt(),
            bonusCoins = (snap.getLong("bonusCoins") ?: 0L).toInt(),
            packageCoins = (snap.getLong("packageCoins") ?: 0L).toInt(),
            packageDiamonds = (snap.getLong("packageDiamonds") ?: snap.getLong("packageCoins") ?: 0L).toInt(),
            amountINR = (snap.getLong("amountINR") ?: 0L).toInt(),
            paymentRef = ref,
            status = snap.getString("status") ?: "pending",
            reviewedByUid = snap.getString("reviewedByUid").orEmpty(),
            createdAtMs = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L,
            updatedAtMs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }
}
