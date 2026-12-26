package com.example.notifications

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NotificationItem
import com.example.systemintegration.SystemActions
import com.example.ui.components.GlassSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationCenterOverlay(
    isAccessGranted: Boolean,
    activeNotifications: List<NotificationItem>,
    historyNotifications: List<NotificationItem>,
    onClearHistory: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showHistory by remember { mutableStateOf(false) }

    val displayed = if (showHistory) historyNotifications else activeNotifications
    val grouped = remember(displayed) { displayed.groupBy { it.appName } }

    val notifScrim = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Color(0x62080A10)
    } else Color(0xD6080A10)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(notifScrim)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notifications",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (!showHistory && activeNotifications.isNotEmpty() && isAccessGranted) {
                IconButton(onClick = { NotificationHub.clearAll() }) {
                    Icon(Icons.Rounded.ClearAll, contentDescription = "Clear all notifications", tint = Color.White)
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("notifications_close_btn")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Notifications", tint = Color.White)
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showHistory,
                onClick = { showHistory = false },
                label = { Text("Live (${activeNotifications.size})") }
            )
            FilterChip(
                selected = showHistory,
                onClick = { showHistory = true },
                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("History (${historyNotifications.size})") }
            )
            if (showHistory && historyNotifications.isNotEmpty()) {
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onClearHistory) { Text("Clear", color = Color(0xFFFF453A)) }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!isAccessGranted && !showHistory) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    alphaOverride = 0.62f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color(0xFF0A84FF),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Enable Notification Access",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Abrar reads notifications only after you explicitly allow access in Android Settings. Nothing ever leaves your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Button(onClick = { SystemActions.openNotificationAccessSettings(context) }) {
                            Text("Open Notification Settings")
                        }
                    }
                }
            }
        } else if (displayed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (showHistory) "No notification history saved" else "No active notifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                grouped.forEach { (appName, items) ->
                    item(key = "grp_$appName") {
                        Text(
                            text = appName.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(items, key = { "${showHistory}_${it.key}" }) { notif ->
                        NotificationCard(
                            notif = notif,
                            onDismiss = {
                                if (!showHistory && notif.isClearable) {
                                    NotificationHub.dismiss(notif.key)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notif: NotificationItem,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val timeText = remember(notif.postTime) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(notif.postTime))
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled && notif.isClearable) {
                onDismiss()
                true
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = notif.isClearable,
        enableDismissFromEndToStart = notif.isClearable,
        backgroundContent = {}
    ) {
        GlassSurface(
            shape = RoundedCornerShape(22.dp),
            alphaOverride = 0.58f,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable { expanded = !expanded }
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
                if (notif.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = notif.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = if (expanded) 10 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expanded && !notif.subText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = notif.subText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}
