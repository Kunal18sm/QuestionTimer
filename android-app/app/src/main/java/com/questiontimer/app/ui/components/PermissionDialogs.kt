package com.questiontimer.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun OverlayPermissionDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Display Over Other Apps",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = "Question Timer needs the overlay permission to show the compact START/STOP floating pill while you solve questions in PDF readers, browsers, or study apps.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Allow Overlay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        }
    )
}

@Composable
fun AccessibilityConsentDialog(
    onAcceptAndOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tap-Anywhere Stop (Optional)",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = "Enabling the Question Timer Accessibility Service lets the stopwatch stop automatically the instant you tap an answer option in another app.\n\n" +
                    "Privacy guarantee:\n" +
                    "• Works 100% offline.\n" +
                    "• Window content retrieval is disabled.\n" +
                    "• Never reads or stores screen text, passwords, or personal information.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onAcceptAndOpenSettings) {
                Text("I Understand, Enable")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ClearHistoryConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear All History?") },
        text = {
            Text(
                text = "All recorded question sessions and statistics will be permanently deleted from this device. This action cannot be undone.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Clear All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
