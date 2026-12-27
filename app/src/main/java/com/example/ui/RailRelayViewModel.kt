package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppUpdateStatus
import com.example.data.CloudTicketDraft
import com.example.data.DepartureWindow
import com.example.data.FirestoreBookingPassPrivate
import com.example.data.FirestoreRailRelayRepository
import com.example.data.FirestoreRouteAlert
import com.example.data.FirestoreTrainTicket
import com.example.data.TicketStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    BOARD,
    RELEASE,
    TRIPS,
    ALERTS
}

data class FilterState(
    val searchQuery: String = "",
    val selectedClassCode: String = "ALL",
    val selectedWindow: DepartureWindow = DepartureWindow.ALL,
    val ticketsNeeded: Int = 1,
    val onlyForNeedy: Boolean = false,
    val selectedTab: AppTab = AppTab.BOARD,
    val tripsSubTab: Int = 0,
    val selectedTicketId: String? = null,
    val snackbarMessage: String? = null,
    val streamError: String? = null,
    val showAccountDialog: Boolean = false,
    val showAddAlertDialog: Boolean = false,
    val recentlyBookedTicketId: String? = null,
    val recentlyBookedPassCode: String? = null,
    val updateStatus: AppUpdateStatus = AppUpdateStatus.Idle
)

data class RailRelayUiState(
    val isLoading: Boolean = true,
    val streamError: String? = null,
    val userDisplayName: String = "",
    val userEmail: String = "",
    val availableTickets: List<FirestoreTrainTicket> = emptyList(),
    val filteredAvailableTickets: List<FirestoreTrainTicket> = emptyList(),
    val bookedTickets: List<FirestoreTrainTicket> = emptyList(),
    val myReleasedTickets: List<FirestoreTrainTicket> = emptyList(),
    val privatePassesByTicketId: Map<String, FirestoreBookingPassPrivate> = emptyMap(),
    val alerts: List<FirestoreRouteAlert> = emptyList(),
    val alertMatchCounts: Map<String, Int> = emptyMap(),
    val totalLiveCount: Int = 0,
    val averageSavingsPercent: Int = 0,
    val activeAlertMatchesTotal: Int = 0,
    val searchQuery: String = "",
    val selectedClassCode: String = "ALL",
    val selectedWindow: DepartureWindow = DepartureWindow.ALL,
    val ticketsNeeded: Int = 1,
    val onlyForNeedy: Boolean = false,
    val selectedTab: AppTab = AppTab.BOARD,
    val tripsSubTab: Int = 0,
    val selectedTicketDetail: FirestoreTrainTicket? = null,
    val snackbarMessage: String? = null,
    val showAccountDialog: Boolean = false,
    val showAddAlertDialog: Boolean = false,
    val recentlyBookedTicket: FirestoreTrainTicket? = null,
    val recentlyBookedPassCode: String? = null,
    val updateStatus: AppUpdateStatus = AppUpdateStatus.Idle
)

class RailRelayViewModel(
    private val repository: FirestoreRailRelayRepository,
    private val currentUserId: String,
    private val currentUserDisplayName: String,
    private val currentUserEmail: String
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val isInitialized = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
            repository.seedSampleTicketsIfEmpty()
            isInitialized.value = true
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.safeCatch(
        tag: String,
        fallback: T
    ): kotlinx.coroutines.flow.Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error in $tag", rootError)
        filterState.update {
            it.copy(streamError = rootError.message ?: "Live sync interrupted. Retrying…")
        }
        emit(fallback)
    }

    private val availableStream = repository.observeAvailableTickets()
        .safeCatch("availableTickets", emptyList())

    private val myReleasedStream = repository.observeMyReleasedTickets(currentUserId)
        .safeCatch("myReleasedTickets", emptyList())

    private val myBookedStream = repository.observeMyBookedTickets(currentUserId)
        .safeCatch("myBookedTickets", emptyList())

    private val myPassesStream = repository.observeMyPasses(currentUserId)
        .safeCatch("myPasses", emptyList())

    private val myAlertsStream = repository.observeMyAlerts(currentUserId)
        .safeCatch("myAlerts", emptyList())

    private val combinedTickets = combine(
        availableStream,
        myReleasedStream,
        myBookedStream
    ) { available, released, booked ->
        Triple(available, released, booked)
    }

    val uiState: StateFlow<RailRelayUiState> = combine(
        combinedTickets,
        myPassesStream,
        myAlertsStream,
        filterState,
        isInitialized
    ) { ticketTriple, passes, alerts, filters, initialized ->
        val (available, released, bookedRaw) = ticketTriple
        val booked = bookedRaw.filter { it.ticketStatus == TicketStatus.BOOKED }

        val query = filters.searchQuery.trim().lowercase()
        val filtered = available.filter { ticket ->
            val matchesQuery = query.isEmpty() ||
                ticket.trainNumber.lowercase().contains(query) ||
                ticket.trainName.lowercase().contains(query) ||
                ticket.fromCode.lowercase().contains(query) ||
                ticket.fromName.lowercase().contains(query) ||
                ticket.toCode.lowercase().contains(query) ||
                ticket.toName.lowercase().contains(query)
            val matchesClass = filters.selectedClassCode == "ALL" ||
                ticket.classCode.equals(filters.selectedClassCode, ignoreCase = true)
            val matchesWindow = when (filters.selectedWindow) {
                DepartureWindow.ALL -> true
                DepartureWindow.NEXT_2_HRS -> !ticket.isTomorrow && ticket.minutesUntilDeparture <= 120L
                DepartureWindow.AFTERNOON -> !ticket.isTomorrow && ticket.minutesUntilDeparture in 121L..300L
                DepartureWindow.EVENING -> !ticket.isTomorrow && ticket.minutesUntilDeparture > 300L
                DepartureWindow.TOMORROW -> ticket.isTomorrow
            }
            val matchesSeats = ticket.availableSeats >= filters.ticketsNeeded.toLong()
            val matchesNeedy = !filters.onlyForNeedy || ticket.forNeedy
            matchesQuery && matchesClass && matchesWindow && matchesSeats && matchesNeedy
        }.sortedBy { it.minutesUntilDeparture }

        val avgSaving = if (available.isEmpty()) 0
        else available.map { it.discountPercent }.average().toInt()

        val matchCounts = alerts.associate { alert ->
            val count = if (!alert.active) 0 else available.count { ticket ->
                matchesAlert(ticket, alert)
            }
            alert.id to count
        }

        val allKnown = (available + released + booked).associateBy { it.id }

        RailRelayUiState(
            isLoading = !initialized && available.isEmpty(),
            streamError = filters.streamError,
            userDisplayName = currentUserDisplayName.ifBlank { "Traveler" },
            userEmail = currentUserEmail,
            availableTickets = available,
            filteredAvailableTickets = filtered,
            bookedTickets = booked,
            myReleasedTickets = released,
            privatePassesByTicketId = passes.associateBy { it.ticketId },
            alerts = alerts,
            alertMatchCounts = matchCounts,
            totalLiveCount = available.size,
            averageSavingsPercent = avgSaving,
            activeAlertMatchesTotal = matchCounts.values.sum(),
            searchQuery = filters.searchQuery,
            selectedClassCode = filters.selectedClassCode,
            selectedWindow = filters.selectedWindow,
            ticketsNeeded = filters.ticketsNeeded,
            onlyForNeedy = filters.onlyForNeedy,
            selectedTab = filters.selectedTab,
            tripsSubTab = filters.tripsSubTab,
            selectedTicketDetail = filters.selectedTicketId?.let { allKnown[it] },
            snackbarMessage = filters.snackbarMessage,
            showAccountDialog = filters.showAccountDialog,
            showAddAlertDialog = filters.showAddAlertDialog,
            recentlyBookedTicket = filters.recentlyBookedTicketId?.let { allKnown[it] },
            recentlyBookedPassCode = filters.recentlyBookedPassCode,
            updateStatus = filters.updateStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = RailRelayUiState(
            userDisplayName = currentUserDisplayName.ifBlank { "Traveler" },
            userEmail = currentUserEmail
        )
    )

    private fun matchesAlert(ticket: FirestoreTrainTicket, alert: FirestoreRouteAlert): Boolean {
        val fromOk = alert.fromCode.isBlank() ||
            ticket.fromCode.equals(alert.fromCode, ignoreCase = true) ||
            ticket.fromName.contains(alert.fromCode, ignoreCase = true)
        val toOk = alert.toCode.isBlank() ||
            ticket.toCode.equals(alert.toCode, ignoreCase = true) ||
            ticket.toName.contains(alert.toCode, ignoreCase = true)
        val classOk = alert.preferredClassCode == "ALL" ||
            ticket.classCode.equals(alert.preferredClassCode, ignoreCase = true)
        val priceOk = ticket.relayPrice <= alert.maxPrice
        val seatsOk = ticket.availableSeats >= alert.ticketsNeeded
        val windowOk = when (alert.windowLabel) {
            "Next 2 hrs" -> !ticket.isTomorrow && ticket.minutesUntilDeparture <= 120L
            "Evening" -> !ticket.isTomorrow && ticket.minutesUntilDeparture > 300L
            "Tomorrow" -> ticket.isTomorrow
            else -> true
        }
        return fromOk && toOk && classOk && priceOk && seatsOk && windowOk
    }

    fun selectTab(tab: AppTab) {
        filterState.update { it.copy(selectedTab = tab, selectedTicketId = null) }
    }

    fun selectTripsSubTab(index: Int) {
        filterState.update { it.copy(tripsSubTab = index) }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun selectClassFilter(classCode: String) {
        filterState.update { it.copy(selectedClassCode = classCode) }
    }

    fun selectWindowFilter(window: DepartureWindow) {
        filterState.update { it.copy(selectedWindow = window) }
    }

    fun selectTicketsNeeded(count: Int) {
        filterState.update { it.copy(ticketsNeeded = count.coerceIn(1, 6)) }
    }

    fun toggleOnlyForNeedy() {
        filterState.update { it.copy(onlyForNeedy = !it.onlyForNeedy) }
    }

    fun clearBoardFilters() {
        filterState.update {
            it.copy(
                searchQuery = "",
                selectedClassCode = "ALL",
                selectedWindow = DepartureWindow.ALL,
                ticketsNeeded = 1,
                onlyForNeedy = false
            )
        }
    }

    fun openTicketDetail(ticketId: String) {
        filterState.update { it.copy(selectedTicketId = ticketId) }
    }

    fun closeTicketDetail() {
        filterState.update { it.copy(selectedTicketId = null) }
    }

    fun dismissBookedSuccess() {
        filterState.update {
            it.copy(recentlyBookedTicketId = null, recentlyBookedPassCode = null)
        }
    }

    fun openBookedPassFromSuccess() {
        filterState.update {
            it.copy(
                recentlyBookedTicketId = null,
                recentlyBookedPassCode = null,
                selectedTicketId = null,
                selectedTab = AppTab.TRIPS,
                tripsSubTab = 0
            )
        }
    }

    fun consumeSnackbar() {
        filterState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        filterState.update { it.copy(snackbarMessage = message) }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            filterState.update { it.copy(updateStatus = AppUpdateStatus.Checking) }
            val result = repository.checkForAppUpdate()
            filterState.update { it.copy(updateStatus = result) }
        }
    }

    fun setShowAccountDialog(show: Boolean) {
        filterState.update {
            it.copy(
                showAccountDialog = show,
                updateStatus = if (!show && it.updateStatus !is AppUpdateStatus.UpdateAvailable) {
                    AppUpdateStatus.Idle
                } else {
                    it.updateStatus
                }
            )
        }
    }

    fun setShowAddAlertDialog(show: Boolean) {
        filterState.update { it.copy(showAddAlertDialog = show) }
    }

    fun applyAlertFilterToBoard(alert: FirestoreRouteAlert) {
        val window = when (alert.windowLabel) {
            "Next 2 hrs" -> DepartureWindow.NEXT_2_HRS
            "Evening" -> DepartureWindow.EVENING
            "Tomorrow" -> DepartureWindow.TOMORROW
            else -> DepartureWindow.ALL
        }
        filterState.update {
            it.copy(
                selectedTab = AppTab.BOARD,
                searchQuery = alert.toCode.ifBlank { alert.fromCode },
                selectedClassCode = alert.preferredClassCode,
                selectedWindow = window,
                ticketsNeeded = alert.ticketsNeeded.toInt().coerceIn(1, 6),
                selectedTicketId = null
            )
        }
    }

    fun bookTicket(
        ticket: FirestoreTrainTicket,
        passengerName: String,
        phone: String,
        idType: String
    ) {
        viewModelScope.launch {
            repository.bookTicket(ticket, passengerName, phone, idType).fold(
                onSuccess = { passCode ->
                    filterState.update {
                        it.copy(
                            selectedTicketId = null,
                            recentlyBookedTicketId = ticket.id,
                            recentlyBookedPassCode = passCode
                        )
                    }
                },
                onFailure = { error ->
                    filterState.update {
                        it.copy(snackbarMessage = error.message ?: "Unable to complete booking.")
                    }
                }
            )
        }
    }

    fun releaseTicket(draft: CloudTicketDraft) {
        viewModelScope.launch {
            repository.releaseNewTicket(draft).fold(
                onSuccess = {
                    filterState.update {
                        it.copy(
                            selectedTab = AppTab.BOARD,
                            searchQuery = "",
                            selectedClassCode = "ALL",
                            selectedWindow = DepartureWindow.ALL,
                            snackbarMessage = "Published! ${draft.fromCode.uppercase()} → ${draft.toCode.uppercase()} seat is live."
                        )
                    }
                },
                onFailure = { error ->
                    filterState.update {
                        it.copy(snackbarMessage = error.message ?: "Failed to publish ticket.")
                    }
                }
            )
        }
    }

    fun cancelAndRerelease(ticketId: String) {
        viewModelScope.launch {
            repository.cancelAndRereleaseTicket(ticketId).fold(
                onSuccess = {
                    filterState.update {
                        it.copy(snackbarMessage = "Seat cancelled and returned to the Live Board.")
                    }
                },
                onFailure = { error ->
                    filterState.update {
                        it.copy(snackbarMessage = error.message ?: "Could not re-release seat.")
                    }
                }
            )
        }
    }

    fun withdrawListing(ticketId: String) {
        viewModelScope.launch {
            repository.withdrawListing(ticketId).fold(
                onSuccess = {
                    filterState.update { it.copy(snackbarMessage = "Listing withdrawn from board.") }
                },
                onFailure = { error ->
                    filterState.update { it.copy(snackbarMessage = error.message ?: "Error updating listing.") }
                }
            )
        }
    }

    fun relistTicket(ticketId: String) {
        viewModelScope.launch {
            repository.relistTicket(ticketId).fold(
                onSuccess = {
                    filterState.update { it.copy(snackbarMessage = "Seat is live again on today's board.") }
                },
                onFailure = { error ->
                    filterState.update { it.copy(snackbarMessage = error.message ?: "Error re-listing seat.") }
                }
            )
        }
    }

    fun addAlert(
        fromCode: String,
        toCode: String,
        preferredClassCode: String,
        maxPrice: Long,
        windowLabel: String,
        ticketsNeeded: Long = 1L
    ) {
        viewModelScope.launch {
            repository.addRouteAlert(fromCode, toCode, preferredClassCode, maxPrice, windowLabel, ticketsNeeded)
                .fold(
                    onSuccess = {
                        filterState.update {
                            it.copy(
                                showAddAlertDialog = false,
                                snackbarMessage = "Alert saved for ${fromCode.uppercase()} → ${toCode.uppercase()} ($ticketsNeeded ticket(s))."
                            )
                        }
                    },
                    onFailure = { error ->
                        filterState.update {
                            it.copy(snackbarMessage = error.message ?: "Could not save alert.")
                        }
                    }
                )
        }
    }

    fun toggleAlert(alert: FirestoreRouteAlert) {
        viewModelScope.launch {
            repository.toggleAlert(alert).onFailure { error ->
                filterState.update {
                    it.copy(snackbarMessage = error.message ?: "Could not update alert.")
                }
            }
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            repository.deleteAlert(alertId).fold(
                onSuccess = {
                    filterState.update { it.copy(snackbarMessage = "Alert removed.") }
                },
                onFailure = { error ->
                    filterState.update {
                        it.copy(snackbarMessage = error.message ?: "Could not remove alert.")
                    }
                }
            )
        }
    }

    fun addSampleDepartures() {
        viewModelScope.launch {
            repository.addSampleDepartures().fold(
                onSuccess = { count ->
                    filterState.update {
                        it.copy(
                            showAccountDialog = false,
                            snackbarMessage = "Added $count sample departure-day seats to the cloud board."
                        )
                    }
                },
                onFailure = { error ->
                    filterState.update {
                        it.copy(snackbarMessage = error.message ?: "Could not add sample tickets.")
                    }
                }
            )
        }
    }

    private companion object {
        const val TAG = "RailRelayVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
