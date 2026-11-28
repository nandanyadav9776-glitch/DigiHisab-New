package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DateFilterPreset
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.repository.AccountingCalculator
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedPurpleTint
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningOrange
import java.io.File

@Composable
fun DarkGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = DarkCharcoal,
    borderColor: Color = SurfaceStroke,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun PurpleHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2D1259),
                        Color(0xFF5B21B6),
                        Color(0xFF1F163B)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun StatusBadge(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus) {
    val strings = LocalStrings.current
    when (status) {
        PaymentStatus.PAID -> StatusBadge(strings.paid, SuccessGreen, SuccessContainer)
        PaymentStatus.PARTIAL -> StatusBadge(strings.partial, WarningOrange, WarningContainer)
        PaymentStatus.UNPAID -> StatusBadge(strings.unpaid, DangerRed, DangerContainer)
    }
}

@Composable
fun paymentMethodLabel(method: PaymentMethod): String {
    val s = LocalStrings.current
    return when (method) {
        PaymentMethod.CASH -> s.cash
        PaymentMethod.UPI -> s.upi
        PaymentMethod.BANK -> s.bank
        PaymentMethod.NONE -> s.none
    }
}

@Composable
fun CurrencyAmountText(
    amountPaise: Long,
    symbol: String = "₹",
    color: Color = PureWhite,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
    modifier: Modifier = Modifier
) {
    Text(
        text = AccountingCalculator.formatInr(amountPaise, symbol),
        color = color,
        style = style.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun ShopLogoAvatar(
    logoPath: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val file = logoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    if (file != null) {
        AsyncImage(
            model = file,
            contentDescription = "Shop Logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(ElevatedCharcoal)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_shop_logo),
            contentDescription = "Shop Logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun DemoBanner(
    onRemoveDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    DarkGlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = WarningContainer,
        borderColor = WarningOrange.copy(alpha = 0.45f),
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = "Demo mode",
                    tint = WarningOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.demoModeLabel,
                    color = WarningOrange,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(
                onClick = onRemoveDemo,
                modifier = Modifier.testTag("remove_demo_banner_button")
            ) {
                Text(strings.removeDemoData, color = PureWhite)
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    DarkGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MutedPurpleTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = SoftLavender,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftGrey
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCharcoal,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = DangerRed
            )
        },
        title = { Text(title, color = PureWhite) },
        text = { Text(message, color = SoftGrey) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(strings.delete, color = PureWhite)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancel, color = PureWhite)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFilterBar(
    selectedPreset: DateFilterPreset,
    customRange: Pair<Long, Long>?,
    onSelectPreset: (DateFilterPreset, Long?, Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showDatePicker by remember { mutableStateOf(false) }

    val presets = listOf(
        DateFilterPreset.TODAY to strings.today,
        DateFilterPreset.WEEK to strings.thisWeek,
        DateFilterPreset.MONTH to strings.thisMonth,
        DateFilterPreset.YEAR to strings.thisYear,
        DateFilterPreset.ALL to strings.all,
        DateFilterPreset.CUSTOM to strings.customRange
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { (preset, label) ->
            val active = selectedPreset == preset
            val display = if (preset == DateFilterPreset.CUSTOM && active && customRange != null) {
                "${AccountingCalculator.formatDate(customRange.first)} - ${AccountingCalculator.formatDate(customRange.second)}"
            } else label

            FilterChip(
                selected = active,
                onClick = {
                    if (preset == DateFilterPreset.CUSTOM) {
                        showDatePicker = true
                    } else {
                        onSelectPreset(preset, null, null)
                    }
                },
                label = { Text(display) },
                leadingIcon = if (preset == DateFilterPreset.CUSTOM) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = DarkCharcoal,
                    labelColor = SoftGrey,
                    selectedContainerColor = PrimaryPurple,
                    selectedLabelColor = PureWhite,
                    selectedLeadingIconColor = PureWhite
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = active,
                    borderColor = SurfaceStroke,
                    selectedBorderColor = VioletAccent
                )
            )
        }
    }

    if (showDatePicker) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = state.selectedStartDateMillis
                        val e = state.selectedEndDateMillis?.let { it + 86_399_999L }
                        if (s != null && e != null) {
                            onSelectPreset(DateFilterPreset.CUSTOM, s, e)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.save, color = PrimaryPurple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel, color = SoftGrey)
                }
            }
        ) {
            DateRangePicker(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
            )
        }
    }
}
