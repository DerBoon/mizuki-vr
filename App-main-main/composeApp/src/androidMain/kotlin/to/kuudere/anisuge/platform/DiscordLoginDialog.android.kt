package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun DiscordLoginDialog(
    onDismiss: () -> Unit,
    onToken: (token: String) -> Unit,
) {
    val context = LocalContext.current
    var tokenInput by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        android.util.Log.i("DiscordDialog", "ActivityResult: code=${result.resultCode} ok=${Activity.RESULT_OK}")
        if (result.resultCode == Activity.RESULT_OK) {
            val token = result.data?.getStringExtra(DiscordTokenExtractActivity.RESULT_TOKEN_KEY)
            android.util.Log.i("DiscordDialog", "ActivityResult token=${token?.take(20)}... present=${!token.isNullOrBlank()}")
            if (!token.isNullOrBlank()) {
                onToken(token)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .padding(24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "\u26A0",
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Discord Rich Presence",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Uses a direct Discord user token (like Kizzy). This is unofficial and may violate Discord's Terms of Service.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFED4245),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your token stays encrypted on this device only. It is never sent to our servers.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFAA61A),
            )
            Spacer(Modifier.height(14.dp))

            // Auto-extract button
            Button(
                onClick = {
                    val intent = Intent(context, DiscordTokenExtractActivity::class.java)
                    launcher.launch(intent)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5865F2),
                    contentColor = Color.White,
                ),
            ) {
                Text("Login with Discord", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "or paste your token manually:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                placeholder = { Text("Paste Discord token here...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmed = tokenInput.trim()
                        if (trimmed.isNotBlank()) onToken(trimmed) else onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = tokenInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5865F2),
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Connect")
                }
            }
        }
    }
}