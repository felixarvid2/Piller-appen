package se.pillerappen

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Appens tillstånd och dialoger. Själva utseendet ligger i [HomeScreen]. */
@Composable
fun PillerApp(store: Store) {
    val ctx = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var meds by remember { mutableStateOf(store.medicines()) }
    var doses by remember { mutableStateOf(store.doses()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(10_000)
        }
    }

    val currentVersion = remember { Updates.currentVersion(ctx) }
    var update by remember { mutableStateOf<Updates.Release?>(null) }

    fun checkForUpdate(manual: Boolean) {
        scope.launch {
            try {
                val latest = Updates.fetchLatest()
                if (Updates.isNewer(latest.version, currentVersion)) {
                    update = latest
                } else if (manual) {
                    snackbar.showSnackbar("Du har senaste versionen ($currentVersion)")
                }
            } catch (e: Exception) {
                if (manual) snackbar.showSnackbar("Kunde inte nå GitHub. Kontrollera internetanslutningen.")
            }
        }
    }
    LaunchedEffect(Unit) { checkForUpdate(manual = false) }

    fun refresh() {
        meds = store.medicines()
        doses = store.doses()
        now = System.currentTimeMillis()
        Reminders.scheduleAll(ctx)
    }

    var editing by remember { mutableStateOf<Medicine?>(null) }
    var pickTimeFor by remember { mutableStateOf<Medicine?>(null) }
    var warning by remember { mutableStateOf<Triple<Medicine, Long, String>?>(null) }
    var deletingMed by remember { mutableStateOf<Medicine?>(null) }
    var deletingDose by remember { mutableStateOf<Dose?>(null) }

    fun save(med: Medicine, time: Long) {
        val dose = store.addDose(med.id, time)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        Reminders.clearNotification(ctx, med.id)
        refresh()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = "${med.name} registrerad ${Format.clock(time, System.currentTimeMillis())}",
                actionLabel = "Ångra",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                store.removeDose(dose.id)
                refresh()
            }
        }
    }

    fun tryRegister(med: Medicine, time: Long) {
        val w = DoseLogic.warningFor(med, doses, time)
        if (w != null) warning = Triple(med, time, w) else save(med, time)
    }

    HomeScreen(
        meds = meds,
        doses = doses,
        now = now,
        version = currentVersion,
        update = update,
        snackbar = snackbar,
        onCheckUpdate = { checkForUpdate(manual = true) },
        onDownloadUpdate = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it.apkUrl))) },
        onDismissUpdate = { update = null },
        onAdd = {
            editing = Medicine(
                id = "", name = "", intervalMinutes = 4 * 60, maxPerDay = 0,
                color = Hues.all.indices.firstOrNull { i -> meds.none { it.color == i } } ?: (meds.size % Hues.all.size),
            )
        },
        onTakeNow = { tryRegister(it, System.currentTimeMillis()) },
        onOtherTime = { pickTimeFor = it },
        onUndoLast = { med ->
            doses.filter { it.medicineId == med.id }.maxByOrNull { it.time }?.let {
                store.removeDose(it.id)
                refresh()
            }
        },
        onEdit = { editing = it },
        onDelete = { deletingMed = it },
        onDeleteDose = { deletingDose = it },
    )

    editing?.let { med ->
        EditMedicineSheet(
            initial = med,
            onDismiss = { editing = null },
            onSave = { updated ->
                val toSave = if (updated.id.isEmpty()) updated.copy(id = "egen-${System.currentTimeMillis()}") else updated
                store.upsertMedicine(toSave)
                editing = null
                refresh()
            },
        )
    }

    pickTimeFor?.let { med ->
        PickTimeDialog(
            onDismiss = { pickTimeFor = null },
            onPicked = { time ->
                pickTimeFor = null
                tryRegister(med, time)
            },
        )
    }

    warning?.let { (med, time, text) ->
        AlertDialog(
            onDismissRequest = { warning = null },
            title = { Text("Vänta lite?") },
            text = { Text(text + "\n\nVill du registrera dosen ändå?") },
            confirmButton = {
                TextButton(onClick = { warning = null; save(med, time) }) { Text("Registrera ändå") }
            },
            dismissButton = { TextButton(onClick = { warning = null }) { Text("Avbryt") } },
        )
    }

    deletingMed?.let { med ->
        AlertDialog(
            onDismissRequest = { deletingMed = null },
            title = { Text("Ta bort ${med.name}?") },
            text = { Text("Medicinen och dess historik tas bort.") },
            confirmButton = {
                TextButton(onClick = {
                    Reminders.cancel(ctx, med.id)
                    store.deleteMedicine(med.id)
                    deletingMed = null
                    refresh()
                }) { Text("Ta bort") }
            },
            dismissButton = { TextButton(onClick = { deletingMed = null }) { Text("Avbryt") } },
        )
    }

    deletingDose?.let { dose ->
        AlertDialog(
            onDismissRequest = { deletingDose = null },
            title = { Text("Ta bort dosen?") },
            text = { Text("Dosen ${Format.clock(dose.time, now)} tas bort ur historiken.") },
            confirmButton = {
                TextButton(onClick = {
                    store.removeDose(dose.id)
                    deletingDose = null
                    refresh()
                }) { Text("Ta bort") }
            },
            dismissButton = { TextButton(onClick = { deletingDose = null }) { Text("Avbryt") } },
        )
    }
}
