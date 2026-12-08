package se.pillerappen

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Reminders.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Reminders.scheduleAll(this)
        val store = Store(this)
        setContent { PillerTheme { PillerApp(store) } }
    }
}

@Composable
fun PillerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = Color(0xFF80D4D6))
        else -> lightColorScheme(primary = Color(0xFF00696B))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
private fun readyColor() = if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF2E7D32)

@Composable
private fun waitColor() = if (isSystemInDarkTheme()) Color(0xFFFFB74D) else Color(0xFFB45309)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PillerApp(store: Store) {
    val ctx = LocalContext.current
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
    var appMenuOpen by remember { mutableStateOf(false) }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Piller-appen") },
                actions = {
                    Box {
                        IconButton(onClick = { appMenuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Meny")
                        }
                        DropdownMenu(expanded = appMenuOpen, onDismissRequest = { appMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Sök efter uppdatering") },
                                onClick = { appMenuOpen = false; checkForUpdate(manual = true) },
                            )
                            DropdownMenuItem(
                                text = { Text("Version $currentVersion") },
                                enabled = false,
                                onClick = {},
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = Medicine(id = "", name = "", intervalMinutes = 4 * 60, maxPerDay = 0) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Lägg till medicin") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            update?.let { rel ->
                item(key = "update") {
                    UpdateCard(
                        release = rel,
                        currentVersion = currentVersion,
                        onDownload = {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rel.apkUrl)))
                        },
                        onLater = { update = null },
                    )
                }
            }
            items(meds, key = { it.id }) { med ->
                MedicineCard(
                    med = med, doses = doses, now = now,
                    onTakeNow = { tryRegister(med, System.currentTimeMillis()) },
                    onOtherTime = { pickTimeFor = med },
                    onUndoLast = {
                        doses.filter { it.medicineId == med.id }.maxByOrNull { it.time }?.let {
                            store.removeDose(it.id)
                            refresh()
                        }
                    },
                    onEdit = { editing = med },
                    onDelete = { deletingMed = med },
                )
            }

            val recent = doses.filter { it.time > now - 2 * DoseLogic.DAY_MS }.sortedByDescending { it.time }
            if (recent.isNotEmpty()) {
                item {
                    Text(
                        "Historik (senaste 2 dygnen)",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                items(recent, key = { "dose-${it.id}" }) { dose ->
                    val name = meds.firstOrNull { it.id == dose.medicineId }?.name ?: "Okänd"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                Format.clock(dose.time, now).replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { deletingDose = dose }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Ta bort dos")
                        }
                    }
                    HorizontalDivider()
                }
            }

            item {
                Text(
                    "Tiderna är allmänna riktlinjer för vuxna. Följ alltid bipacksedeln eller det din " +
                        "läkare sagt. Ändra tiderna via ⋮ på varje medicin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }

    editing?.let { med ->
        EditMedicineDialog(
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

@Composable
private fun UpdateCard(
    release: Updates.Release,
    currentVersion: String,
    onDownload: () -> Unit,
    onLater: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Ny version ${release.version} finns", style = MaterialTheme.typography.titleMedium)
            Text("Du har version $currentVersion.", style = MaterialTheme.typography.bodyMedium)
            val notes = release.notes.lines()
                .map { it.trim().trimStart('#', '*', '-', ' ') }
                .filter { it.isNotBlank() && !it.startsWith("[") }
                .take(4)
                .joinToString("\n")
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(notes, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Ladda ner APK-filen och öppna den för att installera. Din historik finns kvar.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Button(onClick = onDownload) { Text("Ladda ner") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onLater) { Text("Senare") }
            }
        }
    }
}

@Composable
private fun MedicineCard(
    med: Medicine,
    doses: List<Dose>,
    now: Long,
    onTakeNow: () -> Unit,
    onOtherTime: () -> Unit,
    onUndoLast: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val next = DoseLogic.nextAllowed(med, doses)
    val last = DoseLogic.lastDose(med, doses)
    val ready = next == null || next <= now
    val count = DoseLogic.countLast24h(med, doses, now)
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(med.name, style = MaterialTheme.typography.titleLarge)
                    val rule = "Minst ${Format.interval(med.intervalMinutes)} mellan doser" +
                        if (med.maxPerDay > 0) " · högst ${med.maxPerDay} per dygn" else ""
                    Text(rule, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Mer")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (last != null) {
                            DropdownMenuItem(text = { Text("Ångra senaste dosen") },
                                onClick = { menuOpen = false; onUndoLast() })
                        }
                        DropdownMenuItem(text = { Text("Ändra tider") }, onClick = { menuOpen = false; onEdit() })
                        DropdownMenuItem(text = { Text("Ta bort") }, onClick = { menuOpen = false; onDelete() })
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (ready) {
                Text("Kan tas nu", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold, color = readyColor())
            } else {
                Text("Vänta ${Format.duration(next!! - now)}", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold, color = waitColor())
                Text("Kan tas igen ${Format.clock(next, now)}", style = MaterialTheme.typography.bodyLarge)
                if (last != null && next > last) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ((now - last).toFloat() / (next - last)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = waitColor(),
                    )
                }
            }
            if (last != null) {
                Spacer(Modifier.height(6.dp))
                val countText = if (med.maxPerDay > 0) "$count av ${med.maxPerDay}" else "$count"
                Text("Senast ${Format.clock(last, now)} · $countText doser senaste dygnet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (med.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(med.note, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(12.dp))
            Row {
                Button(onClick = onTakeNow, modifier = Modifier.weight(1f)) { Text("Jag tog en nu") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onOtherTime) { Text("Annan tid") }
            }
        }
    }
}

@Composable
private fun EditMedicineDialog(initial: Medicine, onDismiss: () -> Unit, onSave: (Medicine) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var hours by remember {
        val h = initial.intervalMinutes / 60.0
        mutableStateOf(if (h % 1.0 == 0.0) h.toInt().toString() else h.toString().replace('.', ','))
    }
    var maxPerDay by remember { mutableStateOf(if (initial.maxPerDay > 0) initial.maxPerDay.toString() else "") }

    val hoursValue = hours.replace(',', '.').toDoubleOrNull()
    val maxValue = if (maxPerDay.isBlank()) 0 else maxPerDay.toIntOrNull()
    val valid = name.isNotBlank() && hoursValue != null && hoursValue > 0 && hoursValue <= 72 &&
        maxValue != null && maxValue >= 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isEmpty()) "Ny medicin" else "Ändra ${initial.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it },
                    label = { Text("Namn") }, singleLine = true)
                OutlinedTextField(value = hours, onValueChange = { hours = it },
                    label = { Text("Timmar mellan doser") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(value = maxPerDay, onValueChange = { maxPerDay = it },
                    label = { Text("Högst antal doser per dygn") },
                    placeholder = { Text("Tomt = ingen gräns") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(initial.copy(
                    name = name.trim(),
                    intervalMinutes = Math.round(hoursValue!! * 60).toInt(),
                    maxPerDay = maxValue!!,
                ))
            }) { Text("Spara") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Avbryt") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickTimeDialog(onDismiss: () -> Unit, onPicked: (Long) -> Unit) {
    val nowTime = LocalTime.now()
    val state = rememberTimePickerState(nowTime.hour, nowTime.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("När tog du den?") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = {
                val zone = ZoneId.systemDefault()
                fun at(day: LocalDate) = day.atTime(state.hour, state.minute).atZone(zone).toInstant().toEpochMilli()
                var time = at(LocalDate.now())
                // En tid längre fram än nu betyder i går.
                if (time > System.currentTimeMillis() + DoseLogic.MINUTE_MS) time = at(LocalDate.now().minusDays(1))
                onPicked(time)
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Avbryt") } },
    )
}
