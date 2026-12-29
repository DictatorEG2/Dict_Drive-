package com.drdisagree.teledrive.presentation.channels.components

import com.drdisagree.teledrive.presentation.components.glass.GlassAlertDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.resources.channels_public_share_title
import com.drdisagree.teledrive.resources.channels_public_create
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.channels_drive_name
import com.drdisagree.teledrive.resources.channels_public_username
import com.drdisagree.teledrive.resources.channels_public_warning
import com.drdisagree.teledrive.resources.common_cancel
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PublicShareChannelDialog(
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Dict_Drive Share") }
    var username by remember { mutableStateOf("") }
    val normalized = username.trim().removePrefix("@")
    val validUsername = normalized.matches(Regex("[A-Za-z][A-Za-z0-9_]{4,31}"))

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.channels_public_share_title)) },
        text = {
            FocusRingHost {
                Column {
                    Text(
                        text = stringResource(Res.string.channels_public_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(Res.string.channels_drive_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(),
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(stringResource(Res.string.channels_public_username)) },
                        placeholder = { Text("@your_channel") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(),
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(title.trim(), normalized) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = title.isNotBlank() && validUsername
                ) { Text(stringResource(Res.string.channels_public_create)) }
            }
        },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_cancel)) }
            }
        }
    )
}
