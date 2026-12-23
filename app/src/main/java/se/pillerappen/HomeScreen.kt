package se.pillerappen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    meds: List<Medicine>,
    doses: List<Dose>,
    now: Long,
    version: String,
    update: Updates.Release?,
    snackbar: SnackbarHostState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (Updates.Release) -> Unit,
    onDismissUpdate: () -> Unit,
    onAdd: () -> Unit,
    onTakeNow: (Medicine) -> Unit,
    onOtherTime: (Medicine) -> Unit,
    onUndoLast: (Medicine) -> Unit,
    onEdit: (Medicine) -> Unit,
    onDelete: (Medicine) -> Unit,
    onDeleteDose: (Dose) -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Piller-appen", style = MaterialTheme.typography.headlineMedium) },
                actions = { AppMenu(version, onCheckUpdate) },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            update?.let { rel ->
                item(key = "update") {
                    UpdateCard(rel, version, onDownload = { onDownloadUpdate(rel) }, onLater = onDismissUpdate)
                }
            }
            items(meds, key = { it.id }) { med ->
                MedicineCard(
                    med = med, doses = doses, now = now,
                    onTakeNow = { onTakeNow(med) },
                    onOtherTime = { onOtherTime(med) },
                    onUndoLast = { onUndoLast(med) },
                    onEdit = { onEdit(med) },
                    onDelete = { onDelete(med) },
                )
            }
            item(key = "add") {
                OutlinedButton(
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Lägg till medicin")
                }
            }

            val recent = doses.filter { it.time > now - 2 * DoseLogic.DAY_MS }.sortedByDescending { it.time }
            recent.groupBy { Format.day(it.time, now) }.forEach { (day, list) ->
                item(key = "day-$day") { HistoryDay(day, list, meds, onDeleteDose) }
            }

            item(key = "disclaimer") {
                Text(
                    "Tiderna är allmänna riktlinjer för vuxna. Följ alltid bipacksedeln eller det din " +
                        "läkare sagt. Du ändrar tiderna i menyn på varje medicin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun AppMenu(version: String, onCheckUpdate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Meny")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Sök efter uppdatering") }, onClick = { open = false; onCheckUpdate() })
            DropdownMenuItem(text = { Text("Version $version") }, enabled = false, onClick = {})
        }
    }
}

@Composable
private fun HistoryDay(day: String, doses: List<Dose>, meds: List<Medicine>, onDelete: (Dose) -> Unit) {
    Column {
        Text(
            day,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 8.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                doses.forEachIndexed { i, dose ->
                    if (i > 0) {
                        HorizontalDivider(
                            Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    val med = meds.firstOrNull { it.id == dose.medicineId }
                    val name = med?.name ?: "Okänd"
                    Row(
                        Modifier.padding(start = 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CapsuleMark(
                            empty = false,
                            color = med?.let { Hues.of(it).mark() } ?: MaterialTheme.colorScheme.outline,
                            outline = MaterialTheme.colorScheme.outline,
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            name,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 17.sp, stepSize = 1.sp),
                        )
                        Text(Format.time(dose.time), style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onDelete(dose) }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Ta bort $name ${Format.time(dose.time)}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(release: Updates.Release, currentVersion: String, onDownload: () -> Unit, onLater: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Version ${release.version} finns att hämta", style = MaterialTheme.typography.titleMedium)
            val notes = release.notes.lines()
                .map { it.trim().trimStart('#', '*', '-', ' ') }
                .filter { it.isNotBlank() && !it.startsWith("[") }
                .take(4)
                .joinToString("\n")
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(notes, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Du har version $currentVersion. Ladda ner APK-filen och öppna den för att installera. " +
                    "Din historik finns kvar.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDownload) { Text("Ladda ner") }
                TextButton(onClick = onLater) { Text("Senare") }
            }
        }
    }
}
