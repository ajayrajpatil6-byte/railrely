package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FirestoreRouteAlert
import com.example.data.TravelClass
import com.example.ui.RailRelayUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer
import com.example.ui.theme.VerifiedGreenOnContainer

@Composable
fun AlertsScreen(
    uiState: RailRelayUiState,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onSaveAlert: (from: String, to: String, classCode: String, maxPrice: Long, windowLabel: String, ticketsNeeded: Long) -> Unit,
    onToggleAlert: (FirestoreRouteAlert) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onViewMatches: (FirestoreRouteAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.showAddAlertDialog) {
        CreateAlertDialog(
            onDismiss = onDismissAddDialog,
            onSave = onSaveAlert
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("alerts_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "alerts_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.alerts_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.alerts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onOpenAddDialog,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("new_alert_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.alerts_add_cta))
                }
            }
        }

        if (uiState.alerts.isEmpty()) {
            item(key = "alerts_empty") {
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
                            painter = painterResource(id = R.drawable.img_empty_alerts_1798025301048),
                            contentDescription = stringResource(R.string.cd_empty_alerts_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(148.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.alerts_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.alerts_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenAddDialog,
                            modifier = Modifier.testTag("empty_create_alert_cta")
                        ) {
                            Text(stringResource(R.string.alerts_add_cta))
                        }
                    }
                }
            }
        } else {
            items(uiState.alerts, key = { it.id }) { alert ->
                val matches = uiState.alertMatchCounts[alert.id] ?: 0
                RouteAlertCard(
                    alert = alert,
                    matchCount = matches,
                    onToggle = { onToggleAlert(alert) },
                    onDelete = { onDeleteAlert(alert.id) },
                    onViewMatches = { onViewMatches(alert) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RouteAlertCard(
    alert: FirestoreRouteAlert,
    matchCount: Int,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onViewMatches: () -> Unit
) {
    val hasMatches = alert.active && matchCount > 0

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasMatches) 1.3.dp else 1.dp,
            color = if (hasMatches) VerifiedGreen.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        )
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                if (hasMatches) VerifiedGreenContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (alert.active) Icons.Rounded.NotificationsActive
                            else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = if (hasMatches) VerifiedGreen
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = alert.fromCode.ifBlank { "ANY" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = alert.toCode.ifBlank { "ANY" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${if (alert.preferredClassCode == "ALL") "Any class" else alert.preferredClassCode} • ${alert.ticketsNeeded} ticket(s) • Max ₹${alert.maxPrice} • ${alert.windowLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = alert.active,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("alert_switch_${alert.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasMatches) {
                    Surface(
                        color = VerifiedGreenContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = VerifiedGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.alerts_match_count, matchCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedGreenOnContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (alert.active) stringResource(R.string.alerts_watching)
                        else "Paused",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasMatches) {
                        TextButton(
                            onClick = onViewMatches,
                            modifier = Modifier.testTag("alert_view_matches_${alert.id}")
                        ) {
                            Text(stringResource(R.string.alerts_view_matches))
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("alert_delete_${alert.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.alerts_delete_desc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateAlertDialog(
    onDismiss: () -> Unit,
    onSave: (from: String, to: String, classCode: String, maxPrice: Long, windowLabel: String, ticketsNeeded: Long) -> Unit
) {
    var fromCode by remember { mutableStateOf("NDLS") }
    var toCode by remember { mutableStateOf("MMCT") }
    var maxPriceText by remember { mutableStateOf("2500") }
    var ticketsNeeded by remember { mutableIntStateOf(1) }
    var classCode by remember { mutableStateOf("ALL") }
    var windowLabel by remember { mutableStateOf("Any day") }
    val windows = listOf("Any day", "Next 2 hrs", "Evening", "Tomorrow")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.alerts_dialog_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fromCode,
                        onValueChange = { fromCode = it.uppercase().take(5) },
                        label = { Text("From") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("alert_from_input")
                    )
                    OutlinedTextField(
                        value = toCode,
                        onValueChange = { toCode = it.uppercase().take(5) },
                        label = { Text("To") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("alert_to_input")
                    )
                }

                OutlinedTextField(
                    value = maxPriceText,
                    onValueChange = { maxPriceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.alerts_max_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_max_price_input")
                )

                Text(
                    text = "Tickets needed",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..6).toList()) { count ->
                        FilterChip(
                            selected = ticketsNeeded == count,
                            onClick = { ticketsNeeded = count },
                            label = { Text("$count") },
                            modifier = Modifier.testTag("alert_tickets_chip_$count")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = classCode == "ALL",
                            onClick = { classCode = "ALL" },
                            label = { Text("Any") }
                        )
                    }
                    items(TravelClass.entries) { tc ->
                        FilterChip(
                            selected = classCode == tc.code,
                            onClick = { classCode = tc.code },
                            label = { Text(tc.code) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(windows) { w ->
                        FilterChip(
                            selected = windowLabel == w,
                            onClick = { windowLabel = w },
                            label = { Text(w) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = maxPriceText.toLongOrNull()?.coerceIn(10L, 10000L) ?: 2500L
                    onSave(fromCode, toCode, classCode, price, windowLabel, ticketsNeeded.toLong())
                },
                modifier = Modifier.testTag("save_alert_button")
            ) {
                Text(stringResource(R.string.alerts_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
