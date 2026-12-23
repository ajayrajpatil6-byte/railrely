package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CloudTicketDraft
import com.example.data.SeedData
import com.example.data.TravelClass
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer
import com.example.ui.theme.VerifiedGreenOnContainer

@Composable
fun ReleaseTicketScreen(
    defaultSellerName: String,
    onPublishTicket: (CloudTicketDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var trainNumber by remember { mutableStateOf("") }
    var trainName by remember { mutableStateOf("") }
    var fromCode by remember { mutableStateOf("") }
    var fromName by remember { mutableStateOf("") }
    var toCode by remember { mutableStateOf("") }
    var toName by remember { mutableStateOf("") }
    var depTime by remember { mutableStateOf("15:30") }
    var arrTime by remember { mutableStateOf("19:05") }
    var duration by remember { mutableStateOf("3h 35m") }
    var minutesUntil by remember { mutableLongStateOf(165L) }
    var stops by remember { mutableStateOf("Central Junction|Midtown Rail") }
    var selectedClass by remember { mutableStateOf(TravelClass.BUSINESS.code) }
    var coach by remember { mutableStateOf("B2") }
    var seatNumber by remember { mutableStateOf("") }
    var berthType by remember { mutableStateOf("Window") }
    var pnrCode by remember { mutableStateOf("") }
    var originalFareText by remember { mutableStateOf("") }
    var relayPriceText by remember { mutableStateOf("") }
    var sellerName by remember { mutableStateOf(defaultSellerName) }
    var platformNote by remember { mutableStateOf("Confirmed seat • Instant handoff") }
    var selectedReason by remember { mutableStateOf(SeedData.cancellationReasons.first()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val origFareLong = originalFareText.toLongOrNull() ?: 0L
    val relayPriceLong = relayPriceText.toLongOrNull() ?: 0L
    val savingsPct = if (origFareLong > 0L && relayPriceLong in 1L until origFareLong) {
        (((origFareLong - relayPriceLong).toFloat() / origFareLong) * 100f).toInt()
    } else 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("release_ticket_form"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.release_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.release_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "presets") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.release_quick_fill),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SeedData.popularPresets, key = { it.trainNumber }) { preset ->
                        AssistChip(
                            onClick = {
                                trainNumber = preset.trainNumber
                                trainName = preset.trainName
                                fromCode = preset.fromCode
                                fromName = preset.fromName
                                toCode = preset.toCode
                                toName = preset.toName
                                depTime = preset.depTime
                                arrTime = preset.arrTime
                                duration = preset.duration
                                minutesUntil = preset.minutesUntil.toLong()
                                selectedClass = preset.classCode
                                coach = preset.coach
                                seatNumber = "12A"
                                pnrCode = "RL${preset.trainNumber}9K"
                                originalFareText = preset.originalFare.toString()
                                relayPriceText = preset.suggestedRelayFare.toString()
                                stops = preset.stops
                                if (sellerName.isBlank()) sellerName = defaultSellerName.ifBlank { "Alex P." }
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = "${preset.fromCode}→${preset.toCode} #${preset.trainNumber}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("preset_chip_${preset.trainNumber}")
                        )
                    }
                }
            }
        }

        item(key = "train_section") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.release_section_train),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = trainNumber,
                            onValueChange = { trainNumber = it; errorMessage = null },
                            label = { Text(stringResource(R.string.release_train_number)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.38f)
                                .testTag("release_train_number_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = trainName,
                            onValueChange = { trainName = it; errorMessage = null },
                            label = { Text(stringResource(R.string.release_train_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.62f)
                                .testTag("release_train_name_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = fromCode,
                            onValueChange = { fromCode = it.uppercase().take(4); errorMessage = null },
                            label = { Text(stringResource(R.string.release_from_code)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("release_from_code_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        IconButton(
                            onClick = {
                                val tmpC = fromCode
                                val tmpN = fromName
                                fromCode = toCode
                                fromName = toName
                                toCode = tmpC
                                toName = tmpN
                            },
                            modifier = Modifier.testTag("release_swap_stations_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.cd_swap_stations),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = toCode,
                            onValueChange = { toCode = it.uppercase().take(4); errorMessage = null },
                            label = { Text(stringResource(R.string.release_to_code)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("release_to_code_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fromName,
                            onValueChange = { fromName = it },
                            label = { Text(stringResource(R.string.release_from_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = toName,
                            onValueChange = { toName = it },
                            label = { Text(stringResource(R.string.release_to_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = depTime,
                            onValueChange = { depTime = it },
                            label = { Text(stringResource(R.string.release_dep_time)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = arrTime,
                            onValueChange = { arrTime = it },
                            label = { Text(stringResource(R.string.release_arr_time)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it },
                            label = { Text(stringResource(R.string.release_duration)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        item(key = "seat_section") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.release_section_seat),
                        style = MaterialTheme.typography.titleMedium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TravelClass.entries, key = { it.code }) { tc ->
                            FilterChip(
                                selected = selectedClass == tc.code,
                                onClick = { selectedClass = tc.code },
                                label = { Text(tc.shortName) },
                                modifier = Modifier.testTag("release_class_${tc.code.lowercase()}")
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = coach,
                            onValueChange = { coach = it.uppercase().take(4) },
                            label = { Text(stringResource(R.string.release_coach)) },
                            singleLine = true,
                            modifier = Modifier.weight(0.4f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = seatNumber,
                            onValueChange = { seatNumber = it.uppercase().take(6); errorMessage = null },
                            label = { Text(stringResource(R.string.release_seat)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("release_seat_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SeedData.berthTypes) { bt ->
                            FilterChip(
                                selected = berthType == bt,
                                onClick = { berthType = bt },
                                label = { Text(bt) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pnrCode,
                        onValueChange = { pnrCode = it.uppercase().take(10); errorMessage = null },
                        label = { Text(stringResource(R.string.release_pnr)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("release_pnr_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        item(key = "pricing_section") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.release_section_pricing),
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (savingsPct > 0) {
                            Surface(
                                color = VerifiedGreenContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$savingsPct% below face value",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VerifiedGreenOnContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = originalFareText,
                            onValueChange = {
                                originalFareText = it.filter { ch -> ch.isDigit() }
                                errorMessage = null
                            },
                            label = { Text(stringResource(R.string.release_original_fare)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("release_original_fare_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = relayPriceText,
                            onValueChange = {
                                relayPriceText = it.filter { ch -> ch.isDigit() }
                                errorMessage = null
                            },
                            label = { Text(stringResource(R.string.release_relay_price)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("release_relay_price_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = sellerName,
                        onValueChange = { sellerName = it },
                        label = { Text(stringResource(R.string.release_seller_name)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("release_seller_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text(
                        text = stringResource(R.string.release_section_reason),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SeedData.cancellationReasons) { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason) },
                                leadingIcon = if (selectedReason == reason) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                    }

                    if (origFareLong > 0L && relayPriceLong > origFareLong) {
                        Text(
                            text = "Fair-price rule: relay price shouldn't exceed original ticket fare.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VerifiedGreen
                        )
                    }
                }
            }
        }

        item(key = "submit") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Button(
                    onClick = {
                        when {
                            trainNumber.isBlank() || trainName.isBlank() ->
                                errorMessage = "Enter train number and name (or tap a quick-fill chip)."
                            fromCode.length < 2 || toCode.length < 2 ->
                                errorMessage = "Enter valid origin and destination station codes."
                            seatNumber.isBlank() ->
                                errorMessage = "Enter your assigned seat or berth number."
                            pnrCode.length < 6 ->
                                errorMessage = "PNR must be at least 6 characters."
                            relayPriceLong <= 0L ->
                                errorMessage = "Enter a valid relay price in dollars."
                            origFareLong > 0L && relayPriceLong > origFareLong ->
                                errorMessage = "Relay price cannot exceed original face value ($$origFareLong)."
                            else -> {
                                errorMessage = null
                                onPublishTicket(
                                    CloudTicketDraft(
                                        trainNumber = trainNumber,
                                        trainName = trainName,
                                        fromCode = fromCode,
                                        fromName = fromName,
                                        toCode = toCode,
                                        toName = toName,
                                        departureTimeLabel = depTime,
                                        arrivalTimeLabel = arrTime,
                                        minutesUntilDeparture = minutesUntil,
                                        durationLabel = duration,
                                        classCode = selectedClass,
                                        coach = coach,
                                        seatNumber = seatNumber,
                                        berthType = berthType,
                                        pnrRaw = pnrCode,
                                        originalFare = if (origFareLong > 0L) origFareLong else relayPriceLong,
                                        relayPrice = relayPriceLong,
                                        sellerName = sellerName,
                                        cancellationReason = selectedReason,
                                        platformNote = platformNote,
                                        intermediateStops = stops
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("publish_ticket_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.release_submit),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
