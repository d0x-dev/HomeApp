package com.example.hiddenapps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.authentication.BiometricHelper

@Composable
fun PinGateOverlay(
    hasConfiguredPin: Boolean,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onSetupPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val canBiometric = remember { BiometricHelper.canAuthenticate(context) }

    var input by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        val activity = context as? FragmentActivity ?: return
        BiometricHelper.authenticate(
            activity = activity,
            title = "Hidden Apps Vault",
            subtitle = "Authenticate to unlock private apps",
            negativeButtonText = "Use PIN",
            onSuccess = onBiometricSuccess,
            onError = { msg -> errorText = msg }
        )
    }

    LaunchedEffect(hasConfiguredPin, biometricEnabled) {
        if (hasConfiguredPin && biometricEnabled && canBiometric) {
            triggerBiometric()
        }
    }

    val title = when {
        !hasConfiguredPin && firstSetupPin == null -> "Create Vault PIN"
        !hasConfiguredPin -> "Confirm Vault PIN"
        else -> "Enter Vault PIN"
    }

    val subtitle = when {
        !hasConfiguredPin && firstSetupPin == null -> "Choose a 4-digit PIN (stored hashed in Android Keystore)"
        !hasConfiguredPin -> "Re-enter your 4-digit PIN to save"
        else -> "Unlock your hidden applications"
    }

    fun onDigit(digit: String) {
        if (input.length >= 4) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorText = null
        val next = input + digit
        input = next
        if (next.length == 4) {
            if (!hasConfiguredPin) {
                if (firstSetupPin == null) {
                    firstSetupPin = next
                    input = ""
                } else if (firstSetupPin == next) {
                    if (!onSetupPin(next)) {
                        errorText = "Unable to save PIN. Try again."
                        firstSetupPin = null
                        input = ""
                    }
                } else {
                    errorText = "PINs did not match. Try again."
                    firstSetupPin = null
                    input = ""
                }
            } else {
                val ok = onVerifyPin(next)
                if (!ok) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    errorText = "Incorrect PIN"
                    input = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2080A0F))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0xFF0A84FF),
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))

            // 4 Passcode Dots
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { idx ->
                    val filled = idx < input.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) Color.White else Color.Transparent)
                            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFF453A),
                modifier = Modifier.height(20.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        row.forEach { d ->
                            KeypadButton(label = d) { onDigit(d) }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasConfiguredPin && biometricEnabled && canBiometric) {
                        IconButton(
                            onClick = { triggerBiometric() },
                            modifier = Modifier.size(68.dp).testTag("pin_biometric_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Unlock with biometrics",
                                tint = Color(0xFF0A84FF),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(68.dp))
                    }
                    KeypadButton(label = "0") { onDigit("0") }
                    IconButton(
                        onClick = { if (input.isNotEmpty()) input = input.dropLast(1) },
                        modifier = Modifier.size(68.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("pin_cancel_button")) {
                Text("Cancel", color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun KeypadButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White
        )
    }
}
