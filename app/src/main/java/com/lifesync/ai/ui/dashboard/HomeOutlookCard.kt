package com.lifesync.ai.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lifesync.ai.data.local.CheckInDatabaseHelper
import com.lifesync.ai.data.local.MlCheckInRecord
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val OutlookPurple = Color(0xFF64518F)
private val OutlookMuted = Color(0xFF8F899E)

/** Shows the latest PERSISTED ML estimate; does not re-run the model. */
@Composable
fun HomeOutlookCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val database = remember(context) {
        CheckInDatabaseHelper(context.applicationContext)
    }
    val scope = rememberCoroutineScope()
    var latest by remember { mutableStateOf<MlCheckInRecord?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            try {
                latest = withContext(Dispatchers.IO) {
                    database.getRecentMl(1).firstOrNull()
                }
                error = null
            } catch (e: Exception) {
                error = "Unable to load saved outlook."
            } finally {
                loading = false
            }
        }
    }

    // When Home enters composition (including returning from a removed tab).
    LaunchedEffect(database) { refresh() }

    // Also refresh when the app returns from background.
    DisposableEffect(lifecycleOwner, database) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0EBFC))
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "✦ Your outlook",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OutlookPurple
                )

            }

            when {
                loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                error != null -> Text(
                    error ?: "Unable to load saved outlook.",
                    color = MaterialTheme.colorScheme.error
                )
                latest == null -> Text(
                    "Your outlook will appear after your first check-in.",
                    color = OutlookMuted,
                    fontSize = 13.sp
                )
                else -> {
                    val record = latest!!
                    val target = record.date.plusDays(1)
                    val today = LocalDate.now()
                    val targetLabel = when (target) {
                        today.plusDays(1) -> "Tomorrow"
                        today -> "Today"
                        else -> target.format(
                            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                        )
                    }
                    val score = String.format(Locale.US, "%.1f", record.prediction)
                    Text(
                        "Prediction for $targetLabel",
                        color = OutlookMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        "$score / 100",
                        color = OutlookPurple,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Your estimated life satisfaction",
                        fontSize = 13.sp,
                        color = Color(0xFF302A40)
                    )

                }
            }
        }
    }
}
