package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data class UpToDate(val currentVersion: String) : AppUpdateStatus
    data class UpdateAvailable(
        val latestVersionName: String,
        val latestVersionCode: Long,
        val updateUrl: String,
        val releaseNotes: String
    ) : AppUpdateStatus
    data class Error(val message: String) : AppUpdateStatus
}

class FirestoreRailRelayRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun requireUserDisplayName(fallback: String = "Traveler"): String {
        val raw = auth.currentUser?.displayName?.trim().orEmpty()
        return raw.ifBlank { fallback }.take(60)
    }

    fun observeAvailableTickets(): Flow<List<FirestoreTrainTicket>> = flow {
        val uid = requireUserId()
        val path = "tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", TicketStatus.AVAILABLE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreTrainTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.minutesUntilDeparture }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyReleasedTickets(userId: String): Flow<List<FirestoreTrainTicket>> = flow {
        val path = "tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreTrainTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyBookedTickets(userId: String): Flow<List<FirestoreTrainTicket>> = flow {
        val path = "tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreTrainTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyPasses(userId: String): Flow<List<FirestoreBookingPassPrivate>> = flow {
        val path = "users/$userId/passes"
        emitAll(
            db.collection("users").document(userId).collection("passes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreBookingPassPrivate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyAlerts(userId: String): Flow<List<FirestoreRouteAlert>> = flow {
        val path = "users/$userId/alerts"
        emitAll(
            db.collection("users").document(userId).collection("alerts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreRouteAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to requireUserDisplayName(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleTicketsIfEmpty(): Result<Int> {
        return try {
            val uid = requireUserId()
            val legacyUsaRoutes = setOf(
                "2150:NYC:BOS",
                "182:WAS:PHL",
                "508:SEA:PDX",
                "352:CHI:DET",
                "774:LAX:SAN",
                "68:TOR:MTL",
                "54:NYC:CHI",
                "532:SFO:SAC"
            )
            val legacyUsaAlertRoutes = setOf("NYC:BOS", "SEA:PDX")

            val cleanupBatch = db.batch()
            var cleanupCount = 0

            val myTickets = db.collection("tickets")
                .whereEqualTo("sellerUid", uid)
                .get()
                .await()
            val existingKeys = mutableSetOf<String>()
            myTickets.documents.forEach { doc ->
                val status = doc.getString("status").orEmpty()
                val key = "${doc.getString("trainNumber")}:${doc.getString("fromCode")}:${doc.getString("toCode")}"
                if (status == TicketStatus.AVAILABLE.name && key in legacyUsaRoutes) {
                    cleanupBatch.delete(doc.reference)
                    cleanupCount++
                } else {
                    existingKeys.add(key)
                }
            }

            val myAlerts = db.collection("users").document(uid)
                .collection("alerts")
                .get()
                .await()
            myAlerts.documents.forEach { doc ->
                val alertKey = "${doc.getString("fromCode")}:${doc.getString("toCode")}"
                if (alertKey in legacyUsaAlertRoutes) {
                    cleanupBatch.delete(doc.reference)
                    cleanupCount++
                }
            }

            if (cleanupCount > 0) {
                cleanupBatch.commit().await()
            }

            val existing = db.collection("tickets")
                .whereEqualTo("status", TicketStatus.AVAILABLE.name)
                .limit(60)
                .get()
                .await()
            existing.documents.forEach { doc ->
                val key = "${doc.getString("trainNumber")}:${doc.getString("fromCode")}:${doc.getString("toCode")}"
                if (key !in legacyUsaRoutes) {
                    existingKeys.add(key)
                }
            }

            val missingSamples = SeedData.initialTickets().filter { sample ->
                val key = "${sample.trainNumber}:${sample.fromCode}:${sample.toCode}"
                key !in existingKeys
            }
            if (missingSamples.isEmpty()) {
                return Result.success(0)
            }
            seedTicketsListInternal(uid, missingSamples)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tickets")
            Result.failure(e)
        }
    }

    suspend fun addSampleDepartures(): Result<Int> {
        return try {
            val uid = requireUserId()
            seedTicketsListInternal(uid, SeedData.initialTickets())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tickets")
            Result.failure(e)
        }
    }

    private suspend fun seedTicketsListInternal(
        uid: String,
        samples: List<TrainTicketEntity>
    ): Result<Int> {
        val batch = db.batch()
        samples.forEach { sample ->
            val docRef = db.collection("tickets").document()
            batch.set(
                docRef,
                mapOf(
                    "sellerUid" to uid,
                    "sellerName" to sample.sellerName.take(60),
                    "buyerUid" to "",
                    "buyerDisplayName" to "",
                    "trainNumber" to sample.trainNumber.take(12),
                    "trainName" to sample.trainName.take(80),
                    "fromCode" to sample.fromCode.uppercase().take(6),
                    "fromName" to sample.fromName.take(80),
                    "toCode" to sample.toCode.uppercase().take(6),
                    "toName" to sample.toName.take(80),
                    "departureTimeLabel" to sample.departureTimeLabel.take(10),
                    "arrivalTimeLabel" to sample.arrivalTimeLabel.take(10),
                    "minutesUntilDeparture" to sample.minutesUntilDeparture.toLong().coerceIn(1L, 2880L),
                    "travelDay" to if (sample.minutesUntilDeparture > 1440) "TOMORROW" else "TODAY",
                    "durationLabel" to sample.durationLabel.take(20),
                    "classCode" to sample.classCode,
                    "coach" to sample.coach.take(8),
                    "seatNumber" to sample.seatNumber.take(10),
                    "berthType" to sample.berthType.take(24),
                    "maskedPnr" to maskPnrCode(sample.pnrCode),
                    "originalFare" to sample.originalFare.toLong().coerceIn(1L, 10000L),
                    "relayPrice" to sample.relayPrice.toLong().coerceIn(1L, sample.originalFare.toLong().coerceAtLeast(1L)),
                    "availableSeats" to 1L,
                    "forNeedy" to false,
                    "cancellationReason" to sample.cancellationReason.take(160),
                    "platformNote" to sample.platformNote.take(120),
                    "intermediateStops" to sample.intermediateStops.take(300),
                    "status" to TicketStatus.AVAILABLE.name,
                    "relayPassCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Also seed starter alerts if user has none
        val alertsSnap = db.collection("users").document(uid).collection("alerts").limit(1).get().await()
        if (alertsSnap.isEmpty) {
            SeedData.initialAlerts().forEach { alert ->
                val alertRef = db.collection("users").document(uid).collection("alerts").document()
                batch.set(
                    alertRef,
                    mapOf(
                        "fromCode" to alert.fromCode.uppercase().take(6),
                        "toCode" to alert.toCode.uppercase().take(6),
                        "preferredClassCode" to alert.preferredClassCode,
                        "maxPrice" to alert.maxPrice.toLong().coerceIn(1L, 10000L),
                        "ticketsNeeded" to 1L,
                        "windowLabel" to alert.windowLabel.take(30),
                        "active" to alert.isActive,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        batch.commit().await()
        return Result.success(samples.size)
    }

    suspend fun releaseNewTicket(draft: CloudTicketDraft): Result<String> {
        var path = "tickets"
        return try {
            val uid = requireUserId()
            val originalFare = draft.originalFare.coerceIn(1L, 10000L)
            val relayPrice = draft.relayPrice.coerceIn(1L, originalFare)
            val docRef = db.collection("tickets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "sellerUid" to uid,
                    "sellerName" to draft.sellerName.trim().ifBlank { requireUserDisplayName() }.take(60),
                    "buyerUid" to "",
                    "buyerDisplayName" to "",
                    "trainNumber" to draft.trainNumber.trim().take(12),
                    "trainName" to draft.trainName.trim().take(80),
                    "fromCode" to draft.fromCode.trim().uppercase().take(6),
                    "fromName" to draft.fromName.trim().ifBlank { draft.fromCode.trim().uppercase() }.take(80),
                    "toCode" to draft.toCode.trim().uppercase().take(6),
                    "toName" to draft.toName.trim().ifBlank { draft.toCode.trim().uppercase() }.take(80),
                    "departureTimeLabel" to draft.departureTimeLabel.trim().ifBlank { "15:30" }.take(10),
                    "arrivalTimeLabel" to draft.arrivalTimeLabel.trim().ifBlank { "19:00" }.take(10),
                    "minutesUntilDeparture" to draft.minutesUntilDeparture.coerceIn(1L, 2880L),
                    "travelDay" to if (draft.travelDay == "TOMORROW" || draft.minutesUntilDeparture > 1440L) "TOMORROW" else "TODAY",
                    "durationLabel" to draft.durationLabel.trim().ifBlank { "3h 30m" }.take(20),
                    "classCode" to draft.classCode,
                    "coach" to draft.coach.trim().ifBlank { "B1" }.take(8),
                    "seatNumber" to draft.seatNumber.trim().uppercase().take(10),
                    "berthType" to draft.berthType.trim().take(24),
                    "maskedPnr" to maskPnrCode(draft.pnrRaw),
                    "originalFare" to originalFare,
                    "relayPrice" to relayPrice,
                    "availableSeats" to draft.availableSeats.coerceIn(1L, 6L),
                    "forNeedy" to draft.forNeedy,
                    "cancellationReason" to draft.cancellationReason.trim().take(160),
                    "platformNote" to draft.platformNote.trim().take(120),
                    "intermediateStops" to draft.intermediateStops.trim().take(300),
                    "status" to TicketStatus.AVAILABLE.name,
                    "relayPassCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun bookTicket(
        ticket: FirestoreTrainTicket,
        passengerName: String,
        phone: String,
        idType: String
    ): Result<String> {
        val path = "tickets/${ticket.id}"
        return try {
            val uid = requireUserId()
            require(ticket.id.isNotBlank()) { "Ticket ID must not be blank." }
            val cleanName = passengerName.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            require(cleanName.length >= 2) { "Enter a valid full name." }
            require(cleanPhone.length >= 7) { "Enter a valid phone number." }
            val passCode = generatePassCode()

            val batch = db.batch()
            val ticketRef = db.collection("tickets").document(ticket.id)
            batch.update(
                ticketRef,
                mapOf(
                    "status" to TicketStatus.BOOKED.name,
                    "buyerUid" to uid,
                    "buyerDisplayName" to cleanName.take(60),
                    "relayPassCode" to passCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val privatePassRef = db.collection("users").document(uid)
                .collection("passes").document(ticket.id)
            batch.set(
                privatePassRef,
                mapOf(
                    "ticketId" to ticket.id,
                    "passengerName" to cleanName,
                    "phone" to cleanPhone,
                    "idType" to idType.trim().take(40),
                    "relayPassCode" to passCode,
                    "trainSummary" to "${ticket.fromCode} → ${ticket.toCode} #${ticket.trainNumber}".take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(passCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelAndRereleaseTicket(ticketId: String): Result<Unit> {
        val path = "tickets/$ticketId"
        return try {
            val uid = requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID must not be blank." }
            val batch = db.batch()
            val ticketRef = db.collection("tickets").document(ticketId)
            batch.update(
                ticketRef,
                mapOf(
                    "status" to TicketStatus.AVAILABLE.name,
                    "buyerUid" to "",
                    "buyerDisplayName" to "",
                    "relayPassCode" to "",
                    "cancellationReason" to "Re-released on departure date",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val privatePassRef = db.collection("users").document(uid)
                .collection("passes").document(ticketId)
            batch.delete(privatePassRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun withdrawListing(ticketId: String): Result<Unit> {
        val path = "tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("tickets").document(ticketId)
                .update(
                    mapOf(
                        "status" to TicketStatus.WITHDRAWN.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun relistTicket(ticketId: String): Result<Unit> {
        val path = "tickets/$ticketId"
        return try {
            requireUserId()
            db.collection("tickets").document(ticketId)
                .update(
                    mapOf(
                        "status" to TicketStatus.AVAILABLE.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRouteAlert(
        fromCode: String,
        toCode: String,
        preferredClassCode: String,
        maxPrice: Long,
        windowLabel: String,
        ticketsNeeded: Long = 1L
    ): Result<Unit> {
        var path = "users/unauthenticated/alerts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "fromCode" to fromCode.trim().uppercase().take(6),
                    "toCode" to toCode.trim().uppercase().take(6),
                    "preferredClassCode" to preferredClassCode,
                    "maxPrice" to maxPrice.coerceIn(1L, 10000L),
                    "ticketsNeeded" to ticketsNeeded.coerceIn(1L, 6L),
                    "windowLabel" to windowLabel.trim().take(30),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAlert(alert: FirestoreRouteAlert): Result<Unit> {
        var path = "users/unauthenticated/alerts/${alert.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alert.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to !alert.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        var path = "users/unauthenticated/alerts/$alertId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun checkForAppUpdate(): AppUpdateStatus {
        return try {
            requireUserId()
            val snap = db.collection("appConfig").document("android").get().await()
            if (!snap.exists()) {
                return AppUpdateStatus.UpToDate(BuildConfig.VERSION_NAME)
            }
            val rawCode = snap.get("latestVersionCode")
            val latestCode = when (rawCode) {
                is Number -> rawCode.toLong()
                is String -> rawCode.trim().toLongOrNull()
                else -> null
            } ?: BuildConfig.VERSION_CODE.toLong()
            val rawName = snap.get("latestVersionName")
            val latestName = when (rawName) {
                is String -> rawName.trim()
                is Number -> rawName.toString()
                else -> ""
            }.ifBlank { BuildConfig.VERSION_NAME }
            val rawUrl = snap.getString("updateUrl")?.trim().orEmpty()
            val safeUrl = if (rawUrl.startsWith("https://") || rawUrl.startsWith("market://")) {
                rawUrl
            } else {
                ""
            }
            val releaseNotes = snap.getString("releaseNotes")?.trim().orEmpty()
            if (latestCode > BuildConfig.VERSION_CODE.toLong()) {
                AppUpdateStatus.UpdateAvailable(
                    latestVersionName = latestName,
                    latestVersionCode = latestCode,
                    updateUrl = safeUrl,
                    releaseNotes = releaseNotes
                )
            } else {
                AppUpdateStatus.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "appConfig/android")
            AppUpdateStatus.Error(e.message ?: "Could not check for updates right now.")
        }
    }

    private fun generatePassCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..5).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
        return "RLY-$suffix"
    }
}
