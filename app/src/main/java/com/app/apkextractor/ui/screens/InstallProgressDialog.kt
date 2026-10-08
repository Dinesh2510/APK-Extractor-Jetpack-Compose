package com.app.apkextractor.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.app.apkextractor.data.InstallState
import com.app.apkextractor.ui.theme.ApkColors

@Composable
fun InstallProgressDialog(state: InstallState, onDismiss: () -> Unit) {
    if (state is InstallState.Idle) return

    val busy = state is InstallState.Preparing || state is InstallState.AwaitingConfirm

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        confirmButton = {
            if (!busy) TextButton(onClick = onDismiss) {
                Text(if (state is InstallState.Success) "Done" else "Close")
            }
        },
        title = {
            Text(
                when (state) {
                    is InstallState.Preparing -> "Installing…"
                    is InstallState.AwaitingConfirm -> "Waiting for confirmation"
                    is InstallState.Success -> "Installed"
                    is InstallState.Failed -> "Install failed"
                    else -> ""
                },
                fontWeight = FontWeight.Bold, fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state) {
                    is InstallState.Preparing -> {
                        Text(state.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { state.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = ApkColors.AccentBlue
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("${state.percent}%", fontWeight = FontWeight.SemiBold)
                        Text("Preparing files for install", fontSize = 12.sp)
                    }
                    is InstallState.AwaitingConfirm -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ApkColors.AccentBlue)
                        Spacer(Modifier.height(12.dp))
                        Text("Confirm the install in the system dialog.", textAlign = TextAlign.Center, fontSize = 13.sp)
                    }
                    is InstallState.Success -> {
                        Icon(Icons.Filled.CheckCircle, null, tint = ApkColors.Success, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(state.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                        Text("was installed successfully.", fontSize = 13.sp)
                    }
                    is InstallState.Failed -> {
                        Icon(Icons.Filled.ErrorOutline, null, tint = ApkColors.Danger, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(state.message, textAlign = TextAlign.Center, fontSize = 13.sp)
                    }
                    else -> {}
                }
            }
        }
    )
}