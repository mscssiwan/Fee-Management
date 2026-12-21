package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AdminUpdateEntity
import com.example.data.Formatters
import com.example.data.LogoStorageHelper
import com.example.data.StudentLedgerSummary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalLedgerPalette

private const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
private const val PKG_WHATSAPP_PERSONAL = "com.whatsapp"

private fun isPackageInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }
}

fun openWhatsAppReminder(
    context: Context,
    summary: StudentLedgerSummary,
    schoolName: String,
    countryCode: String,
    selectedMonth: String,
    onFallbackMessage: (String) -> Unit,
    preferredWhatsAppApp: String = "AUTO",
    schoolWhatsAppNumber: String = "",
    reminderStartDay: Int = 5,
    reminderEndDay: Int = 10
): Boolean {
    val msg = Formatters.buildWhatsAppMessage(
        summary = summary,
        schoolName = schoolName,
        selectedMonth = selectedMonth,
        schoolWhatsAppNumber = schoolWhatsAppNumber,
        reminderStartDay = reminderStartDay,
        reminderEndDay = reminderEndDay
    )
    val effectiveCode = summary.student.countryCode.ifBlank { countryCode }
    val url = Formatters.buildWhatsAppUrl(effectiveCode, summary.student.mobileNumber, msg)

    val businessInstalled = isPackageInstalled(context, PKG_WHATSAPP_BUSINESS)
    val personalInstalled = isPackageInstalled(context, PKG_WHATSAPP_PERSONAL)

    val targetPackage: String? = when (preferredWhatsAppApp.uppercase()) {
        "BUSINESS" -> when {
            businessInstalled -> PKG_WHATSAPP_BUSINESS
            personalInstalled -> PKG_WHATSAPP_PERSONAL
            else -> null
        }
        "PERSONAL" -> when {
            personalInstalled -> PKG_WHATSAPP_PERSONAL
            businessInstalled -> PKG_WHATSAPP_BUSINESS
            else -> null
        }
        else -> when {
            // Prefer WhatsApp Business if installed (commonly used as the official School WhatsApp)
            businessInstalled -> PKG_WHATSAPP_BUSINESS
            personalInstalled -> PKG_WHATSAPP_PERSONAL
            else -> null
        }
    }

    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
        }
        context.startActivity(intent)
        if (preferredWhatsAppApp.equals("BUSINESS", ignoreCase = true) && !businessInstalled && personalInstalled) {
            onFallbackMessage("WhatsApp Business not found — opened standard WhatsApp")
        }
        true
    } catch (_: Exception) {
        // Retry without explicit package in case chooser or browser handles wa.me
        try {
            val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(genericIntent)
            true
        } catch (_: Exception) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Fee Reminder", msg))
            Toast.makeText(
                context,
                context.getString(R.string.msg_no_whatsapp_app),
                Toast.LENGTH_SHORT
            ).show()
            onFallbackMessage("Message copied to clipboard for ${summary.student.name}")
            false
        }
    }
}

@Composable
fun MoneyText(
    amount: Double,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Text(
        text = Formatters.inr(amount),
        modifier = modifier,
        color = color,
        fontFamily = JetBrainsMono,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = label,
                color = accent,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MonthSelectorStrip(
    months: List<String>,
    selectedMonth: String,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLedgerPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        months.forEach { monthKey ->
            val selected = monthKey == selectedMonth
            FilterChip(
                selected = selected,
                onClick = { onSelectMonth(monthKey) },
                label = {
                    Text(
                        text = Formatters.monthLabel(monthKey),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = palette.expected.accent,
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = palette.expected.gradStart
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("month_chip_$monthKey")
            )
        }
    }
}

@Composable
fun WhatsAppActionButton(
    onClick: () -> Unit,
    label: String? = null,
    testTag: String = "whatsapp_button",
    modifier: Modifier = Modifier
) {
    val palette = LocalLedgerPalette.current
    if (label != null) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.whatsapp,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            modifier = modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Chat,
                contentDescription = stringResource(R.string.cd_whatsapp_button),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .clip(CircleShape)
                .background(palette.whatsapp.copy(alpha = 0.14f))
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Chat,
                contentDescription = stringResource(R.string.cd_whatsapp_button),
                tint = palette.whatsapp,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun AdminUpdateBanner(
    update: AdminUpdateEntity?,
    onDismiss: (Long) -> Unit,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLedgerPalette.current
    val showBanner = update != null && update.isActive && !update.isDismissed && !update.forceUpdate
    AnimatedVisibility(visible = showBanner, modifier = modifier) {
        update?.let { u ->
            Surface(
                color = Color.Transparent,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(palette.delayed.container, MaterialTheme.colorScheme.secondaryContainer)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("admin_update_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(palette.delayed.gradStart, palette.gold)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Update notice",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${u.title}  •  v${u.version}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val bodyText = u.bannerMessage.ifBlank { u.releaseNotes }
                        if (bodyText.isNotBlank()) {
                            Text(
                                text = bodyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDismiss(u.id) },
                        modifier = Modifier.testTag("dismiss_banner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_banner),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ForceUpdateBlockingDialog(
    update: AdminUpdateEntity,
    onAcknowledgeForAdminTest: () -> Unit,
    onOpenAdminTab: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* Blocking when forceUpdate is true */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "Mandatory update",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = update.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                StatusPill(
                    label = "REQUIRED UPDATE  v${update.version}",
                    accent = LocalLedgerPalette.current.critical.accent,
                    container = LocalLedgerPalette.current.critical.container
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (update.bannerMessage.isNotBlank()) {
                    Text(
                        text = update.bannerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = update.releaseNotes.ifBlank { "Please update FeeLedger to continue managing school fee records." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Published ${Formatters.formatDateTime(update.publishedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAcknowledgeForAdminTest,
                modifier = Modifier.testTag("force_update_ack_button")
            ) {
                Text("Acknowledge & Proceed")
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = onOpenAdminTab,
                modifier = Modifier.testTag("force_update_admin_button")
            ) {
                Text("Admin Console")
            }
        }
    )
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun InstitutionLogoImage(
    logoPath: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(logoPath) {
        LogoStorageHelper.loadBitmapIfExists(logoPath)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(R.drawable.img_school_crest),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}
