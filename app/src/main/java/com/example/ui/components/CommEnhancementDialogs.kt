package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ContactRecord
import com.example.model.PostCallSummary
import com.example.model.QrCodeGenerator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PostCallSummaryDialog(
    summary: PostCallSummary,
    isBlocked: Boolean,
    onSaveContact: (name: String, phone: String) -> Unit,
    onSendFollowUpSms: (phone: String, name: String) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onToggleBlock: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteDraft by remember(summary.endedAtMillis) { mutableStateOf("") }
    var noteSaved by remember(summary.endedAtMillis) { mutableStateOf(false) }

    val mins = summary.durationSeconds / 60
    val secs = summary.durationSeconds % 60
    val durationLabel = if (summary.durationSeconds > 0) {
        String.format(Locale.getDefault(), "%d:%02d", mins, secs)
    } else "Call ended"

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = summary.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.phoneNumber} · $durationLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onSendFollowUpSms(summary.phoneNumber, summary.displayName)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("post_call_sms_btn")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Message", maxLines = 1)
                    }
                    if (summary.isUnsavedContact) {
                        FilledTonalButton(
                            onClick = {
                                onSaveContact(summary.displayName, summary.phoneNumber)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("post_call_save_contact_btn")
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onToggleBlock(summary.phoneNumber) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("post_call_block_btn")
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBlocked) "Unblock" else "Block", maxLines = 1)
                        }
                    }
                }

                if (summary.isUnsavedContact) {
                    OutlinedButton(
                        onClick = { onToggleBlock(summary.phoneNumber) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_call_block_unsaved_btn")
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBlocked) "Unblock Number" else "Block Spam / Unknown Number")
                    }
                }

                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(180); noteSaved = false },
                    label = { Text("Quick call note (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_call_note_input")
                )
                if (noteDraft.isNotBlank() && !noteSaved) {
                    TextButton(
                        onClick = {
                            onSaveQuickNote(noteDraft)
                            noteSaved = true
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Note to Contact")
                    }
                } else if (noteSaved) {
                    Text(
                        text = "Saved to contact note",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (noteDraft.isNotBlank() && !noteSaved) {
                        onSaveQuickNote(noteDraft)
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("post_call_done_btn")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
fun ContactQrShareDialog(
    contact: ContactRecord,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val meCard = remember(contact.id, contact.name, contact.phoneNumber, contact.email, contact.statusNote) {
        QrCodeGenerator.buildContactMeCard(
            name = contact.name,
            phone = contact.phoneNumber,
            email = contact.email,
            note = contact.statusNote
        )
    }
    val qrMatrix = remember(meCard) { QrCodeGenerator.encode(meCard) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(220.dp)
                        .testTag("contact_qr_card")
                ) {
                    Box(
                        modifier = Modifier.padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                            val dim = qrMatrix.size
                            if (dim > 0) {
                                val cell = size.width / dim.toFloat()
                                for (r in 0 until dim) {
                                    for (c in 0 until dim) {
                                        if (qrMatrix[r][c]) {
                                            drawRect(
                                                color = Color(0xFF111827),
                                                topLeft = Offset(c * cell, r * cell),
                                                size = Size(cell + 0.4f, cell + 0.4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "Scan with any phone camera to add this contact instantly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val vcard = QrCodeGenerator.buildVCardText(
                        name = contact.name,
                        phone = contact.phoneNumber,
                        email = contact.email,
                        note = contact.statusNote
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/x-vcard"
                        putExtra(Intent.EXTRA_SUBJECT, "${contact.name}.vcf")
                        putExtra(Intent.EXTRA_TEXT, vcard)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Share Contact vCard"))
                    }
                },
                modifier = Modifier.testTag("contact_share_vcard_btn")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share vCard")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun SpeedDialAssignDialog(
    digit: Int,
    currentNumber: String?,
    contacts: List<ContactRecord>,
    onAssign: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts.take(30)
        else contacts.filter {
            it.name.lowercase().contains(q) || it.phoneNumber.contains(q)
        }.take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Speed Dial · Key $digit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!currentNumber.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Assigned: $currentNumber",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onAssign(null); onDismiss() }) {
                                Text("Clear")
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search contact") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAssign(contact.phoneNumber)
                                    onDismiss()
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = contact.phoneNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ScheduleSmsDialog(
    recipientName: String,
    draftMessage: String,
    onSchedule: (body: String, scheduledAtMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var bodyText by remember(draftMessage) { mutableStateOf(draftMessage) }
    val options = remember {
        val now = System.currentTimeMillis()
        val tomorrowNine = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
        val fmt = SimpleDateFormat("EEE, h:mm a", Locale.getDefault())
        listOf(
            "In 15 minutes" to (now + 15 * 60_000L),
            "In 1 hour" to (now + 60 * 60_000L),
            "In 3 hours" to (now + 180 * 60_000L),
            "Tomorrow 9:00 AM (${fmt.format(Date(tomorrowNine))})" to tomorrowNine
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule SMS to $recipientName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { bodyText = it.take(400) },
                    label = { Text("Message text") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_sms_body_input")
                )
                Text(
                    text = "Send time",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEachIndexed { index, (label, ts) ->
                    FilledTonalButton(
                        onClick = {
                            if (bodyText.isNotBlank()) {
                                onSchedule(bodyText.trim(), ts)
                                onDismiss()
                            }
                        },
                        enabled = bodyText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_sms_opt_$index")
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
