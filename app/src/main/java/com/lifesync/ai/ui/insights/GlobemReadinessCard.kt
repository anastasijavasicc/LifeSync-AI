package com.lifesync.ai.ui.insights

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.lifesync.ai.data.history.GlobemInputExport
import com.lifesync.ai.data.history.GlobemModelArtifactStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifesync.ai.data.history.GlobemDiagnosticCollector
import com.lifesync.ai.data.history.GlobemDiagnosticReport
import com.lifesync.ai.data.history.GlobemFeatureWindowBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Displays coverage of verified inputs, never an artificial ML prediction. */
@Composable
fun GlobemReadinessCard(assessmentDate: LocalDate) {
    val context = LocalContext.current.applicationContext
    val artifactStatus = remember(context) { GlobemModelArtifactStatus.inspect(context) }
    var pendingCsv by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val content = pendingCsv
            try {
                if (content != null) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open selected destination")
                    Toast.makeText(context, "GLOBEM CSV saved", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingCsv = null
    }
    var revision by remember { mutableIntStateOf(0) }
    var window by remember { mutableStateOf<GlobemFeatureWindowBuilder.Window?>(null) }
    var loading by remember { mutableStateOf(true) }
    var diagnostics by remember { mutableStateOf<GlobemDiagnosticReport?>(null) }
    var diagnosticError by remember { mutableStateOf<String?>(null) }
    var diagnosticLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(context, assessmentDate, revision) {
        loading = true
        window = null
        error = null
        try {
            window = withContext(Dispatchers.IO) {
                GlobemFeatureWindowBuilder(context).build(assessmentDate)
            }
        } catch (e: Exception) {
            error = e.message ?: "Unable to read GLOBEM history"
        } finally {
            loading = false
        }
    }
    LaunchedEffect(context, assessmentDate, revision) {
        diagnosticLoading = true
        diagnostics = null
        diagnosticError = null
        try {
            diagnostics = withContext(Dispatchers.IO) {
                GlobemDiagnosticCollector(context).inspect(assessmentDate)
            }
        } catch (e: Exception) {
            diagnosticError = e.message ?: "Diagnostic read failed"
        } finally {
            diagnosticLoading = false
        }
    }
    val ink = Color(0xFF302A40)
    val muted = Color(0xFF827B94)
    val lilac = Color(0xFF7157A8)
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xFFF1E9FC), Color(0xFFFAEDF6), Color(0xFFE9F7F1))),
                RoundedCornerShape(26.dp)
            ).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("GLOBEM • MODEL INPUTS", color = lilac, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text("Seven-day data check", color = ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("Assessment date: $assessmentDate. Uses only the preceding seven calendar days.",
            color = muted, fontSize = 12.sp)
        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            error != null -> Text("Could not read the local history: $error", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            window != null -> {
                val w = window!!
                val wearable = listOf(
                    GlobemFeatureWindowBuilder.Feature.STEPS_AVG,
                    GlobemFeatureWindowBuilder.Feature.ACTIVE_DURATION,
                    GlobemFeatureWindowBuilder.Feature.SLEEP_DURATION,
                    GlobemFeatureWindowBuilder.Feature.SLEEP_EFFICIENCY
                )
                val phone = listOf(
                    GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_DURATION,
                    GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_COUNT
                )
                val featureLabels = mapOf(
                    GlobemFeatureWindowBuilder.Feature.STEPS_AVG to "Steps",
                    GlobemFeatureWindowBuilder.Feature.ACTIVE_DURATION to "Active bout duration",
                    GlobemFeatureWindowBuilder.Feature.SLEEP_DURATION to "Sleep duration",
                    GlobemFeatureWindowBuilder.Feature.SLEEP_EFFICIENCY to "Sleep efficiency",
                    GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_DURATION to "Screen unlock duration",
                    GlobemFeatureWindowBuilder.Feature.SCREEN_UNLOCK_COUNT to "Screen unlock count"
                )
                Text("WEARABLE", color = lilac, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                wearable.forEach { feature ->
                    FeatureCoverageLine(featureLabels.getValue(feature), w.observedDays(feature))
                }
                Spacer(Modifier.height(2.dp))
                Text("PHONE", color = lilac, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                phone.forEach { feature ->
                    FeatureCoverageLine(featureLabels.getValue(feature), w.observedDays(feature))
                }
                val wearableReady = wearable.all { w.observedDays(it) == 7 }
                val phoneReady = phone.all { w.observedDays(it) == 7 }
                Text(
                    "Wearable inputs: ${if (wearableReady) "complete" else "incomplete"}  •  " +
                            "Phone inputs: ${if (phoneReady) "complete" else "incomplete"}",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink
                )
                Text(
                    "Data coverage is not a model prediction. Training-time feature units, " +
                            "preprocessing and model weights must be validated before inference. " +
                            "Missing values are never replaced with invented measurements.",
                    color = muted, fontSize = 11.sp, lineHeight = 16.sp
                )
            }
        }
        HorizontalDivider(color = Color(0x337157A8))
        Text("STAGE 03 • DEVICE DIAGNOSTICS", color = lilac, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("These readings are NOT yet GLOBEM-compatible features.", color = muted, fontSize = 11.sp)
        when {
            diagnosticLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            diagnosticError != null -> Text("Diagnostic error: $diagnosticError", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            diagnostics != null -> {
                val d = diagnostics!!
                Text("Android unlock event history: ${d.daysWithUnlockEvents()} / 7 days", color = ink, fontSize = 12.sp)
                Text("Exercise session history: ${d.daysWithExerciseSessions()} / 7 days", color = ink, fontSize = 12.sp)
                Text("Sleep sessions with staged data: ${d.daysWithSleepStages()} / 7 days", color = ink, fontSize = 12.sp)
                val examples = d.days.filter { it.androidUnlockEvents != null ||
                        it.exerciseSessionMinutes != null || it.stageBasedSleepEfficiency != null }.takeLast(3)
                examples.forEach { item ->
                    Text("${item.date}: unlock events ${item.androidUnlockEvents ?: "?"}, " +
                            "observed unlocked min ${item.observedUnlockedMinutes ?: "?"}, " +
                            "exercise min ${item.exerciseSessionMinutes ?: "?"}, " +
                            "sleep stage ratio ${item.stageBasedSleepEfficiency?.let { "%.1f".format(it) } ?: "?"}%",
                        color = muted, fontSize = 10.sp)
                }
                d.notes.forEach { note -> Text("• $note", color = muted, fontSize = 10.sp) }
            }
        }
        HorizontalDivider(color = Color(0x337157A8))
        Text("STAGE 04 • MODEL DEPLOYMENT", color = lilac, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text("Model execution: ${if (artifactStatus.ready) "verified" else "not available"}",
            fontWeight = FontWeight.SemiBold, color = ink, fontSize = 12.sp)
        Text(artifactStatus.explanation, color = muted, fontSize = 11.sp, lineHeight = 16.sp)
        Text("Export contains local health and phone observations. Choose where to store it; " +
                "share it only if you want to. Empty cells mean unknown. Candidate columns " +
                "must not be used as GLOBEM inputs without validation.",
            color = muted, fontSize = 11.sp, lineHeight = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { revision++ }) { Text("Recheck data", fontSize = 12.sp) }
            OutlinedButton(
                enabled = window != null && diagnostics != null && !loading && !diagnosticLoading,
                onClick = {
                    val w = window
                    val d = diagnostics
                    if (w != null && d != null) {
                        pendingCsv = GlobemInputExport.csv(w, d)
                        exportLauncher.launch("lifesync_globem_${assessmentDate}.csv")
                    }
                }
            ) { Text("Export 7 days", fontSize = 12.sp) }
        }
    }
}

@Composable
private fun FeatureCoverageLine(name: String, observed: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, fontSize = 12.sp, color = Color(0xFF40394E), modifier = Modifier.weight(1f))
        Text("$observed / 7 days", fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (observed == 7) Color(0xFF367D65) else Color(0xFF91627E))
    }
}
