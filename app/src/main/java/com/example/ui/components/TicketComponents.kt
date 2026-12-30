package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AirlineSeatReclineExtra
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.data.FirestoreTrainTicket
import com.example.data.TicketStatus
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalAmberOnContainer
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.SignalVermilionContainer
import com.example.ui.theme.SignalVermilionOnContainer
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer
import com.example.ui.theme.VerifiedGreenOnContainer

@Composable
fun PerforatedDivider(
    modifier: Modifier = Modifier,
    notchColor: Color = MaterialTheme.colorScheme.background,
    dashColor: Color = MaterialTheme.colorScheme.outline,
    notchRadius: Dp = 9.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(notchRadius * 2)
    ) {
        val radiusPx = notchRadius.toPx()
        val cy = size.height / 2f
        drawLine(
            color = dashColor,
            start = Offset(radiusPx + 6.dp.toPx(), cy),
            end = Offset(size.width - radiusPx - 6.dp.toPx(), cy),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)
        )
        drawCircle(
            color = notchColor,
            radius = radiusPx,
            center = Offset(0f, cy)
        )
        drawCircle(
            color = notchColor,
            radius = radiusPx,
            center = Offset(size.width, cy)
        )
    }
}

@Composable
fun RouteLineIndicator(
    durationLabel: String,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = durationLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val cy = size.height / 2f
            val dotR = 3.5.dp.toPx()
            val dashStart = dotR + 3.dp.toPx()
            val dashEnd = size.width - dotR - 3.dp.toPx()

            drawLine(
                color = lineColor.copy(alpha = 0.5f),
                start = Offset(dashStart, cy),
                end = Offset(dashEnd, cy),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)
            )
            drawCircle(
                color = lineColor,
                radius = dotR,
                center = Offset(dotR, cy)
            )
            drawCircle(
                color = lineColor,
                radius = dotR + 1.dp.toPx(),
                center = Offset(size.width - dotR - 1.dp.toPx(), cy)
            )
            drawCircle(
                color = Color.White,
                radius = (dotR - 1.2.dp.toPx()).coerceAtLeast(1f),
                center = Offset(size.width - dotR - 1.dp.toPx(), cy)
            )
        }
    }
}

@Composable
fun BoardingPassTicketCard(
    ticket: FirestoreTrainTicket,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: (@Composable () -> Unit)? = null
) {
    val isUrgent = ticket.isUrgentDeparture && ticket.ticketStatus == TicketStatus.AVAILABLE
    val cardBorder = if (isUrgent) {
        BorderStroke(1.2.dp, SignalVermilion.copy(alpha = 0.4f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ticket_card_${ticket.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = cardBorder
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Train,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = ticket.trainNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ticket.trainName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (trailingBadge != null) {
                    trailingBadge()
                } else {
                    DepartureCountdownChip(
                        countdown = ticket.countdownLabel,
                        isUrgent = isUrgent
                    )
                }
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
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.fromCode,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.fromName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.toCode,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.toName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            PerforatedDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AirlineSeatReclineExtra,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${ticket.travelClass.shortName} • ${ticket.coach} ${ticket.seatNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = VerifiedGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val seatCountLabel = if (ticket.availableSeats > 1L) " • ${ticket.availableSeats} tickets" else ""
                        Text(
                            text = "${ticket.berthType}$seatCountLabel • ${stringResource(R.string.ticket_pnr_verified)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (ticket.forNeedy) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "FOR NEEDY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    if (ticket.discountPercent > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (isUrgent) SignalVermilionContainer else VerifiedGreenContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ticket_save_percent, ticket.discountPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUrgent) SignalVermilionOnContainer else VerifiedGreenOnContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "₹${ticket.originalFare}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = MonoFontFamily,
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "₹${ticket.relayPrice}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (trailingBadge == null && ticket.ticketStatus == TicketStatus.AVAILABLE) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ticket_zero_fee),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.ticket_claim_cta),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DepartureCountdownChip(
    countdown: String,
    isUrgent: Boolean,
    modifier: Modifier = Modifier
) {
    val isTomorrow = countdown.equals("Tomorrow", ignoreCase = true)
    val bgColor = when {
        isUrgent -> SignalVermilionContainer
        isTomorrow -> MaterialTheme.colorScheme.primaryContainer
        else -> SignalAmberContainer
    }
    val fgColor = when {
        isUrgent -> SignalVermilionOnContainer
        isTomorrow -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> SignalAmberOnContainer
    }
    val iconTint = when {
        isUrgent -> SignalVermilion
        isTomorrow -> MaterialTheme.colorScheme.primary
        else -> SignalAmber
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isUrgent) Icons.Rounded.Bolt else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (isTomorrow) "TOMORROW" else "IN $countdown",
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = CircleShape
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RailQrBarcode(
    passCode: String,
    modifier: Modifier = Modifier
) {
    val foreground = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(modifier = Modifier.size(112.dp)) {
                val cells = 11
                val cellSize = size.width / cells
                val seed = passCode.hashCode()

                fun drawFinder(startCol: Int, startRow: Int) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(startCol * cellSize, startRow * cellSize),
                        size = Size(cellSize * 3, cellSize * 3),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRect(
                        color = bg,
                        topLeft = Offset((startCol + 0.5f) * cellSize, (startRow + 0.5f) * cellSize),
                        size = Size(cellSize * 2, cellSize * 2)
                    )
                    drawRect(
                        color = foreground,
                        topLeft = Offset((startCol + 1f) * cellSize, (startRow + 1f) * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }

                for (r in 0 until cells) {
                    for (c in 0 until cells) {
                        val inTopLeft = r < 3 && c < 3
                        val inTopRight = r < 3 && c >= cells - 3
                        val inBottomLeft = r >= cells - 3 && c < 3
                        if (inTopLeft || inTopRight || inBottomLeft) continue
                        val bit = ((seed xor (r * 31 + c * 17)) * 2654435761L ushr 12) and 1L
                        if (bit == 1L || (r + c) % 5 == 0) {
                            drawRoundRect(
                                color = if ((r + c) % 7 == 0) accent else foreground,
                                topLeft = Offset(c * cellSize + 1f, r * cellSize + 1f),
                                size = Size(cellSize - 2f, cellSize - 2f),
                                cornerRadius = CornerRadius(2.5f, 2.5f)
                            )
                        }
                    }
                }
                drawFinder(0, 0)
                drawFinder(cells - 3, 0)
                drawFinder(0, cells - 3)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = passCode,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CloudAccountDialog(
    displayName: String,
    email: String,
    updateStatus: AppUpdateStatus,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    onDismiss: () -> Unit,
    onAddSampleDepartures: () -> Unit,
    onSignOut: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(VerifiedGreenContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = VerifiedGreen
                )
            }
        },
        title = {
            Text(
                text = displayName.ifBlank { "Traveler Account" },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = VerifiedGreenContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Cloud Sync Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedGreenOnContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.update_version_label, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                when (updateStatus) {
                    AppUpdateStatus.Idle -> Unit
                    AppUpdateStatus.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = stringResource(R.string.update_checking),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is AppUpdateStatus.UpToDate -> {
                        Surface(
                            color = VerifiedGreenContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_up_to_date, updateStatus.currentVersion),
                                style = MaterialTheme.typography.bodySmall,
                                color = VerifiedGreenOnContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    is AppUpdateStatus.UpdateAvailable -> {
                        Surface(
                            color = SignalAmberContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.update_available_title,
                                        updateStatus.latestVersionName
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SignalAmberOnContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                if (updateStatus.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = updateStatus.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalAmberOnContainer
                                    )
                                }
                                if (updateStatus.updateUrl.isNotBlank()) {
                                    Button(
                                        onClick = { onOpenUpdateUrl(updateStatus.updateUrl) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("download_update_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.update_open_button))
                                    }
                                } else {
                                    Text(
                                        text = stringResource(
                                            R.string.update_no_link,
                                            updateStatus.latestVersionName
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalAmberOnContainer
                                    )
                                }
                            }
                        }
                    }
                    is AppUpdateStatus.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_check_failed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = updateStatus != AppUpdateStatus.Checking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_updates_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.update_check_button))
                }
                OutlinedButton(
                    onClick = onAddSampleDepartures,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_sample_departures_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Sample Departures")
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun AppUpdateDialog(
    updateStatus: AppUpdateStatus,
    onCheckAgain: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        title = {
            Text(
                text = "App Update",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Current installed version: v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (updateStatus) {
                    AppUpdateStatus.Idle, AppUpdateStatus.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = stringResource(R.string.update_checking),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    is AppUpdateStatus.UpToDate -> {
                        Surface(
                            color = VerifiedGreenContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.update_up_to_date, updateStatus.currentVersion),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VerifiedGreenOnContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AppUpdateStatus.UpdateAvailable -> {
                        Surface(
                            color = SignalAmberContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.update_available_title,
                                        updateStatus.latestVersionName
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SignalAmberOnContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                if (updateStatus.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = updateStatus.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalAmberOnContainer
                                    )
                                }
                                if (updateStatus.updateUrl.isNotBlank()) {
                                    Button(
                                        onClick = { onOpenUpdateUrl(updateStatus.updateUrl) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dialog_download_update_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.update_open_button))
                                    }
                                } else {
                                    Text(
                                        text = stringResource(
                                            R.string.update_no_link,
                                            updateStatus.latestVersionName
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SignalAmberOnContainer
                                    )
                                }
                            }
                        }
                    }
                    is AppUpdateStatus.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = updateStatus.message.ifBlank {
                                    stringResource(R.string.update_check_failed)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCheckAgain,
                enabled = updateStatus != AppUpdateStatus.Checking,
                modifier = Modifier.testTag("dialog_check_again_button")
            ) {
                Text("Check Again")
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_update_close_button")
            ) {
                Text("Close")
            }
        }
    )
}
