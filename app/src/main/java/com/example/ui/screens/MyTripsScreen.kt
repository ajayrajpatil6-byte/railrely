package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FirestoreBookingPassPrivate
import com.example.data.FirestoreTrainTicket
import com.example.data.TicketStatus
import com.example.ui.RailRelayUiState
import com.example.ui.components.PerforatedDivider
import com.example.ui.components.RailQrBarcode
import com.example.ui.components.RouteLineIndicator
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalAmberOnContainer
import com.example.ui.theme.SignalVermilionContainer
import com.example.ui.theme.SignalVermilionOnContainer
import com.example.ui.theme.VerifiedGreenContainer
import com.example.ui.theme.VerifiedGreenOnContainer

@Composable
fun MyTripsScreen(
    uiState: RailRelayUiState,
    onSubTabSelected: (Int) -> Unit,
    onBrowseBoard: () -> Unit,
    onReleaseNow: () -> Unit,
    onCancelAndRerelease: (String) -> Unit,
    onWithdrawListing: (String) -> Unit,
    onRelistTicket: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingRereleaseTicket by remember { mutableStateOf<FirestoreTrainTicket?>(null) }

    pendingRereleaseTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = { pendingRereleaseTicket = null },
            title = {
                Text(
                    text = stringResource(R.string.trips_rerelease_confirm_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.trips_rerelease_confirm_body,
                        "${ticket.trainName} (${ticket.fromCode}→${ticket.toCode})"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelAndRerelease(ticket.id)
                        pendingRereleaseTicket = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    ),
                    modifier = Modifier.testTag("confirm_rerelease_button")
                ) {
                    Text(stringResource(R.string.trips_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRereleaseTicket = null }) {
                    Text(stringResource(R.string.trips_cancel_keep))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("my_trips_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "trips_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.trips_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.tripsSubTab == 0,
                        onClick = { onSubTabSelected(0) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("trips_tab_booked")
                    ) {
                        Text("${stringResource(R.string.trips_tab_booked)} (${uiState.bookedTickets.size})")
                    }
                    SegmentedButton(
                        selected = uiState.tripsSubTab == 1,
                        onClick = { onSubTabSelected(1) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("trips_tab_released")
                    ) {
                        Text("${stringResource(R.string.trips_tab_released)} (${uiState.myReleasedTickets.size})")
                    }
                }
            }
        }

        if (uiState.tripsSubTab == 0) {
            if (uiState.bookedTickets.isEmpty()) {
                item(key = "empty_booked") {
                    TripsEmptyCard(
                        title = stringResource(R.string.trips_empty_booked_title),
                        body = stringResource(R.string.trips_empty_booked_body),
                        actionLabel = stringResource(R.string.trips_browse_board),
                        onAction = onBrowseBoard
                    )
                }
            } else {
                items(uiState.bookedTickets, key = { "booked_${it.id}" }) { ticket ->
                    BookedPassCard(
                        ticket = ticket,
                        privatePass = uiState.privatePassesByTicketId[ticket.id],
                        onRereleaseClick = { pendingRereleaseTicket = ticket }
                    )
                }
            }
        } else {
            if (uiState.myReleasedTickets.isEmpty()) {
                item(key = "empty_released") {
                    TripsEmptyCard(
                        title = stringResource(R.string.trips_empty_released_title),
                        body = stringResource(R.string.trips_empty_released_body),
                        actionLabel = stringResource(R.string.trips_release_now),
                        onAction = onReleaseNow
                    )
                }
            } else {
                items(uiState.myReleasedTickets, key = { "rel_${it.id}" }) { ticket ->
                    ReleasedListingCard(
                        ticket = ticket,
                        onWithdraw = { onWithdrawListing(ticket.id) },
                        onRelist = { onRelistTicket(ticket.id) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BookedPassCard(
    ticket: FirestoreTrainTicket,
    privatePass: FirestoreBookingPassPrivate?,
    onRereleaseClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "#${ticket.trainNumber} • ${ticket.trainName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = ticket.platformNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "CONFIRMED",
                    containerColor = VerifiedGreenContainer,
                    contentColor = VerifiedGreenOnContainer
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.width(86.dp)) {
                    Text(
                        text = ticket.departureTimeLabel,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.fromCode,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                RouteLineIndicator(
                    durationLabel = ticket.durationLabel,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Column(
                    modifier = Modifier.width(86.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = ticket.arrivalTimeLabel,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.toCode,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            PerforatedDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RailQrBarcode(passCode = ticket.relayPassCode.ifBlank { "RLY-PASS" })

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.trips_pass_code_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${ticket.travelClass.shortName} • ${ticket.coach} ${ticket.seatNumber}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.berthType,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = privatePass?.passengerName?.ifBlank { ticket.buyerDisplayName }
                                ?: ticket.buyerDisplayName.ifBlank { "Traveler" },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "ID: ${privatePass?.idType ?: "Photo ID"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.trips_scan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onRereleaseClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    .testTag("rerelease_button_${ticket.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.trips_cancel_rerelease))
            }
        }
    }
}

@Composable
private fun ReleasedListingCard(
    ticket: FirestoreTrainTicket,
    onWithdraw: () -> Unit,
    onRelist: () -> Unit
) {
    val (label, bg, fg) = when (ticket.ticketStatus) {
        TicketStatus.AVAILABLE -> Triple(
            stringResource(R.string.ticket_live_badge),
            SignalAmberContainer,
            SignalAmberOnContainer
        )
        TicketStatus.BOOKED -> Triple(
            stringResource(R.string.ticket_claimed_badge),
            VerifiedGreenContainer,
            VerifiedGreenOnContainer
        )
        TicketStatus.WITHDRAWN -> Triple(
            stringResource(R.string.ticket_withdrawn_badge),
            SignalVermilionContainer,
            SignalVermilionOnContainer
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ticket.fromCode} → ${ticket.toCode} • #${ticket.trainNumber}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold
                )
                StatusPill(text = label, containerColor = bg, contentColor = fg)
            }
            Text(
                text = "${ticket.trainName} • ${ticket.departureTimeLabel} • ${ticket.coach} ${ticket.seatNumber} (${ticket.travelClass.shortName})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Relay price: ₹${ticket.relayPrice}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                when (ticket.ticketStatus) {
                    TicketStatus.AVAILABLE -> {
                        OutlinedButton(
                            onClick = onWithdraw,
                            modifier = Modifier.testTag("withdraw_listing_${ticket.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RemoveCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.trips_withdraw_listing))
                        }
                    }
                    TicketStatus.WITHDRAWN -> {
                        Button(
                            onClick = onRelist,
                            modifier = Modifier.testTag("relist_listing_${ticket.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.trips_relist_seat))
                        }
                    }
                    TicketStatus.BOOKED -> {
                        Text(
                            text = stringResource(
                                R.string.trips_claimed_by,
                                ticket.buyerDisplayName.ifBlank { "Traveler" }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = VerifiedGreenOnContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TripsEmptyCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_trips_1798025300843),
                contentDescription = stringResource(R.string.cd_empty_trips_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("trips_empty_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}
