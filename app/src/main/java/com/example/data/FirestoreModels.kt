package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTrainTicket(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val buyerUid: String = "",
    val buyerDisplayName: String = "",
    val trainNumber: String = "",
    val trainName: String = "",
    val fromCode: String = "",
    val fromName: String = "",
    val toCode: String = "",
    val toName: String = "",
    val departureTimeLabel: String = "",
    val arrivalTimeLabel: String = "",
    val minutesUntilDeparture: Long = 60L,
    val travelDay: String = "TODAY",
    val durationLabel: String = "",
    val classCode: String = "3A",
    val coach: String = "",
    val seatNumber: String = "",
    val berthType: String = "Window",
    val maskedPnr: String = "",
    val originalFare: Long = 0L,
    val relayPrice: Long = 0L,
    val availableSeats: Long = 1L,
    val forNeedy: Boolean = false,
    val cancellationReason: String = "",
    val platformNote: String = "",
    val intermediateStops: String = "",
    val status: String = TicketStatus.AVAILABLE.name,
    val relayPassCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val ticketStatus: TicketStatus
        get() = TicketStatus.fromName(status)

    val travelClass: TravelClass
        get() = TravelClass.fromCode(classCode)

    val discountPercent: Int
        get() = if (originalFare <= 0L || relayPrice >= originalFare) 0
        else (((originalFare - relayPrice).toFloat() / originalFare.toFloat()) * 100f).toInt()

    val savingsAmount: Long
        get() = (originalFare - relayPrice).coerceAtLeast(0L)

    val isTomorrow: Boolean
        get() = travelDay.equals("TOMORROW", ignoreCase = true) || minutesUntilDeparture > 1440L

    val isUrgentDeparture: Boolean
        get() = !isTomorrow && minutesUntilDeparture <= 90L

    val countdownLabel: String
        get() {
            if (isTomorrow) {
                return "Tomorrow"
            }
            val mins = minutesUntilDeparture.coerceAtLeast(15L).toInt()
            val hrs = mins / 60
            val rem = mins % 60
            return when {
                hrs == 0 -> "${rem}m"
                rem == 0 -> "${hrs}h"
                else -> "${hrs}h ${rem}m"
            }
        }

    val stopsList: List<String>
        get() = intermediateStops.split("|").map { it.trim() }.filter { it.isNotEmpty() }
}

@Keep
@IgnoreExtraProperties
data class FirestoreBookingPassPrivate(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val passengerName: String = "",
    val phone: String = "",
    val idType: String = "Aadhaar Card",
    val relayPassCode: String = "",
    val trainSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreRouteAlert(
    @DocumentId val id: String = "",
    val fromCode: String = "",
    val toCode: String = "",
    val preferredClassCode: String = "ALL",
    val maxPrice: Long = 2000L,
    val ticketsNeeded: Long = 1L,
    val windowLabel: String = "Any today",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudTicketDraft(
    val trainNumber: String,
    val trainName: String,
    val fromCode: String,
    val fromName: String,
    val toCode: String,
    val toName: String,
    val departureTimeLabel: String,
    val arrivalTimeLabel: String,
    val minutesUntilDeparture: Long,
    val travelDay: String = "TODAY",
    val durationLabel: String,
    val classCode: String,
    val coach: String,
    val seatNumber: String,
    val berthType: String,
    val pnrRaw: String,
    val originalFare: Long,
    val relayPrice: Long,
    val availableSeats: Long = 1L,
    val forNeedy: Boolean = false,
    val sellerName: String,
    val cancellationReason: String,
    val platformNote: String,
    val intermediateStops: String
)

fun maskPnrCode(raw: String): String {
    val clean = raw.trim().uppercase()
    return if (clean.length <= 4) clean.ifBlank { "PNR••" }
    else clean.take(2) + "•••" + clean.takeLast(2)
}
