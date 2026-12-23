package se.pillerappen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMedicineSheet(initial: Medicine, onDismiss: () -> Unit, onSave: (Medicine) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        EditMedicineForm(initial, onDismiss, onSave)
    }
}

@Composable
fun EditMedicineForm(initial: Medicine, onDismiss: () -> Unit, onSave: (Medicine) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var hours by remember {
        val h = initial.intervalMinutes / 60.0
        mutableStateOf(if (h % 1.0 == 0.0) h.toInt().toString() else h.toString().replace('.', ','))
    }
    var maxPerDay by remember { mutableStateOf(if (initial.maxPerDay > 0) initial.maxPerDay.toString() else "") }
    var color by remember { mutableIntStateOf(Math.floorMod(initial.color, Hues.all.size)) }

    val hoursValue = hours.replace(',', '.').toDoubleOrNull()
    val maxValue = if (maxPerDay.isBlank()) 0 else maxPerDay.toIntOrNull()
    val valid = name.isNotBlank() && hoursValue != null && hoursValue > 0 && hoursValue <= 72 &&
        maxValue != null && maxValue >= 0

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(
            if (initial.id.isEmpty()) "Ny medicin" else "Ändra ${initial.name}",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Namn") }, singleLine = true, shape = MaterialTheme.shapes.small,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = hours, onValueChange = { hours = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Tid mellan doser") }, suffix = { Text("timmar") },
            singleLine = true, shape = MaterialTheme.shapes.small,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = maxPerDay, onValueChange = { maxPerDay = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Högst antal doser per dygn") },
            supportingText = { Text("Lämna tomt om det inte finns någon gräns") },
            singleLine = true, shape = MaterialTheme.shapes.small,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(16.dp))
        Text("Färg", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            Hues.all.forEachIndexed { i, hue ->
                val selected = i == color
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(selected, role = Role.RadioButton) { color = i }
                        .semantics { contentDescription = hue.name }
                        .border(2.dp, if (selected) MaterialTheme.colorScheme.onSurface else hue.solid, CircleShape)
                        .padding(if (selected) 5.dp else 0.dp)
                        .background(hue.solid, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = hue.on)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = valid,
                modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            intervalMinutes = Math.round(hoursValue!! * 60).toInt(),
                            maxPerDay = maxValue!!,
                            color = color,
                        )
                    )
                },
            ) { Text("Spara") }
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 54.dp)) { Text("Avbryt") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickTimeDialog(onDismiss: () -> Unit, onPicked: (Long) -> Unit) {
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
