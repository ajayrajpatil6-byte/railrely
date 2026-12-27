package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TravelClass(val code: String, val displayName: String, val shortName: String) {
    EXEC("1A", "AC First Class", "1A First"),
    BUSINESS("2A", "AC 2-Tier Sleeper", "2A AC"),
    COMFORT("3A", "AC 3-Tier Sleeper", "3A AC"),
    CHAIR("CC", "AC Chair Car", "Chair Car"),
    SLEEPER("SL", "Sleeper Class", "Sleeper");

    companion object {
        fun fromCode(code: String): TravelClass =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: COMFORT
    }
}

enum class TicketStatus {
    AVAILABLE,
    BOOKED,
    WITHDRAWN;

    companion object {
        fun fromName(value: String): TicketStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class DepartureWindow(val label: String) {
    ALL("All days"),
    NEXT_2_HRS("Next 2 hrs"),
    AFTERNOON("Later today"),
    EVENING("Evening"),
    TOMORROW("Tomorrow")
}

@Entity(tableName = "released_tickets")
data class TrainTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trainNumber: String,
    val trainName: String,
    val fromCode: String,
    val fromName: String,
    val toCode: String,
    val toName: String,
    val departureTimeLabel: String,
    val arrivalTimeLabel: String,
    val minutesUntilDeparture: Int,
    val durationLabel: String,
    val classCode: String,
    val coach: String,
    val seatNumber: String,
    val berthType: String,
    val pnrCode: String,
    val originalFare: Int,
    val relayPrice: Int,
    val sellerName: String,
    val cancellationReason: String,
    val platformNote: String,
    val intermediateStops: String,
    val status: String = TicketStatus.AVAILABLE.name,
    val isPostedByMe: Boolean = false,
    val bookedByPassengerName: String = "",
    val bookedByPhone: String = "",
    val bookedIdType: String = "",
    val relayPassCode: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val ticketStatus: TicketStatus
        get() = TicketStatus.fromName(status)

    val travelClass: TravelClass
        get() = TravelClass.fromCode(classCode)

    val discountPercent: Int
        get() = if (originalFare <= 0 || relayPrice >= originalFare) 0
        else (((originalFare - relayPrice).toFloat() / originalFare.toFloat()) * 100f).toInt()

    val savingsAmount: Int
        get() = (originalFare - relayPrice).coerceAtLeast(0)

    val isUrgentDeparture: Boolean
        get() = minutesUntilDeparture <= 90

    val countdownLabel: String
        get() {
            val mins = minutesUntilDeparture.coerceAtLeast(15)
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

    val maskedPnr: String
        get() = if (pnrCode.length <= 4) pnrCode
        else pnrCode.take(2) + "•••" + pnrCode.takeLast(2)
}

@Entity(tableName = "route_alerts")
data class RouteAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fromCode: String,
    val toCode: String,
    val preferredClassCode: String = "ALL",
    val maxPrice: Int,
    val windowLabel: String = "Any today",
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class PopularTrainPreset(
    val trainNumber: String,
    val trainName: String,
    val fromCode: String,
    val fromName: String,
    val toCode: String,
    val toName: String,
    val depTime: String,
    val arrTime: String,
    val duration: String,
    val minutesUntil: Int,
    val classCode: String,
    val coach: String,
    val originalFare: Int,
    val suggestedRelayFare: Int,
    val stops: String
)
