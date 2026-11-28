package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.components.DarkGlassCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.MutedPurpleTint
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.VioletAccent
import com.example.util.onGoogleSignInClicked

@Composable
fun SplashScreen() {
    val strings = LocalStrings.current
    val pulse = rememberInfiniteTransition(label = "splashPulse")
    val scale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF28124D), ObsidianBlack)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_digihisab_foreground_img),
                contentDescription = "DigiHisab Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "NANDAN DIGITAL SEVA KENDRA",
                style = MaterialTheme.typography.labelLarge,
                color = SoftLavender
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftGrey
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(
                color = PrimaryPurple,
                trackColor = ElevatedCharcoal,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.loadingText,
                style = MaterialTheme.typography.bodySmall,
                color = SoftGrey
            )
        }
    }
}

@Composable
fun AuthScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Language selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shop_logo),
                        contentDescription = "Shop Emblem",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(strings.appName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("NANDAN DIGITAL SEVA KENDRA", style = MaterialTheme.typography.labelSmall, color = SoftLavender)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(if (lang == AppLanguage.HI) "हिंदी" else "EN") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DarkCharcoal,
                                labelColor = SoftGrey,
                                selectedContainerColor = PrimaryPurple,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero),
                    contentDescription = "DigiHisab Shop Accounting Illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Spacer(Modifier.height(22.dp))

                Text(
                    text = strings.welcomeTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.welcomeSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftGrey,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                DarkGlassCard(modifier = Modifier.fillMaxWidth()) {
                    FeatureRow(Icons.Rounded.ReceiptLong, if (language == AppLanguage.HI) "प्रोफेशनल PDF रसीदें व WhatsApp शेयर" else "Professional PDF Receipts & WhatsApp Share")
                    Spacer(Modifier.height(10.dp))
                    FeatureRow(Icons.Rounded.AccountBalanceWallet, if (language == AppLanguage.HI) "Cash, UPI, Bank व उधार खाता सटीक हिसाब" else "Accurate Cash, UPI, Bank & Udhar Khata Tracking")
                    Spacer(Modifier.height(10.dp))
                    FeatureRow(Icons.Rounded.CloudDone, strings.offlineFirstNote)
                }

                Spacer(Modifier.height(24.dp))

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFF2F1215),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = DangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                                errorMessage = strings.authCancelled
                            }
                        )
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = strings.signInWithGoogle,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MutedPurpleTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SoftLavender, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
    }
}

@Composable
fun PinLockScreen(
    storedPinHash: String,
    verifyPin: (String, String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val strings = LocalStrings.current
    var entered by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    fun appendDigit(d: String) {
        if (entered.length < 4) {
            wrongPin = false
            val next = entered + d
            entered = next
            if (next.length == 4) {
                if (verifyPin(next, storedPinHash)) {
                    onUnlocked()
                } else {
                    wrongPin = true
                    entered = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MutedPurpleTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = "PIN Lock", tint = VioletAccent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(strings.appName, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Spacer(Modifier.height(6.dp))
            Text(strings.enterPinPrompt, style = MaterialTheme.typography.bodyMedium, color = SoftGrey, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    wrongPin -> DangerRed
                                    filled -> PrimaryPurple
                                    else -> ElevatedCharcoal
                                }
                            )
                    )
                }
            }

            if (wrongPin) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (strings.lang == AppLanguage.HI) "गलत PIN, कृपया पुनः प्रयास करें" else "Incorrect PIN, please try again",
                    color = DangerRed,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(28.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.size(72.dp))
                            "DEL" -> {
                                IconButton(
                                    onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = SoftGrey)
                                }
                            }
                            else -> {
                                Surface(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { appendDigit(key) }
                                        .testTag("pin_key_$key"),
                                    shape = CircleShape,
                                    color = DarkCharcoal,
                                    border = BorderStroke(1.dp, SurfaceStroke)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = PureWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
