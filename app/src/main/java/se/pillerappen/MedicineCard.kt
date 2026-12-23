package se.pillerappen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ett kort per medicin. Medan man väntar fylls kortet från vänster med medicinens färg,
 * och när det är helt fyllt kan medicinen tas igen.
 */
@Composable
fun MedicineCard(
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
    val hue = Hues.of(med)
    val scheme = MaterialTheme.colorScheme

    val progress = if (ready || last == null || next <= last) 1f
    else ((now - last).toFloat() / (next - last)).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(progress, tween(700), label = "fyllnad")
    val fillColor by animateColorAsState(if (ready) hue.solid else hue.fill(), tween(500), label = "färg")
    val content by animateColorAsState(if (ready) hue.on else scheme.onSurface, tween(500), label = "text")
    val quiet = content.copy(alpha = if (ready) 0.86f else 0.74f)

    val largeText = LocalDensity.current.fontScale >= 1.3f
    var showNote by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.surfaceContainer,
        contentColor = content,
    ) {
        Column(
            Modifier
                .drawBehind {
                    val radius = if (fraction < 1f) 32.dp.toPx() else 0f
                    // Börjar utanför kanten så att bara den främre änden blir rund, som på en kapsel.
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(-radius, 0f),
                        size = Size(size.width * fraction + radius, size.height),
                        cornerRadius = CornerRadius(radius),
                    )
                }
                .padding(top = 10.dp, bottom = 20.dp),
        ) {
            Row(Modifier.padding(start = 22.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    med.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Krymper hellre än bryter "Paracetamol" mitt i ordet när systemtexten är stor.
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp, stepSize = 1.sp),
                )
                if (med.note.isNotBlank()) {
                    IconButton(onClick = { showNote = !showNote }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = if (showNote) "Dölj dosering" else "Visa dosering",
                            tint = quiet,
                        )
                    }
                }
                CardMenu(hasDose = last != null, tint = quiet, onUndoLast, onEdit, onDelete)
            }

            Column(Modifier.padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(10.dp))
                if (ready) {
                    Text("Kan tas nu", style = MaterialTheme.typography.displaySmall)
                } else {
                    Text("Vänta", style = MaterialTheme.typography.titleMedium, color = quiet)
                    Text(bigDuration(next - now), style = MaterialTheme.typography.displayLarge)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        !ready -> "Kan tas igen ${Format.clock(next, now)}"
                        last != null -> "Senaste dosen togs ${Format.clock(last, now)}"
                        else -> "Du har inte registrerat någon dos"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )

                Spacer(Modifier.height(18.dp))
                DoseRow(
                    taken = count,
                    max = med.maxPerDay,
                    full = if (ready) hue.on else hue.mark(),
                    outline = content.copy(alpha = 0.55f),
                    textColor = quiet,
                )

                AnimatedVisibility(showNote) {
                    Column(Modifier.padding(top = 14.dp)) {
                        Text(
                            "Appen räknar med minst ${Format.interval(med.intervalMinutes)} mellan doserna.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(med.note, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(Modifier.height(18.dp))
                val takeColors = ButtonDefaults.buttonColors(
                    // Täckande färg, annars syns kortets fyllnadskant genom knappen.
                    containerColor = if (ready) hue.on else lerp(hue.fill(), scheme.onSurface, 0.10f),
                    contentColor = if (ready) hue.solid else content,
                )
                val otherColors = ButtonDefaults.textButtonColors(contentColor = content)
                if (largeText) {
                    Button(onTakeNow, Modifier.fillMaxWidth().heightIn(min = 54.dp), colors = takeColors) {
                        Text("Jag tog en nu")
                    }
                    TextButton(onOtherTime, Modifier.fillMaxWidth().heightIn(min = 54.dp), colors = otherColors) {
                        Text("Annan tid")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onTakeNow, Modifier.weight(1f).heightIn(min = 54.dp), colors = takeColors) {
                            Text("Jag tog en nu")
                        }
                        TextButton(onOtherTime, Modifier.heightIn(min = 54.dp), colors = otherColors) {
                            Text("Annan tid")
                        }
                    }
                }
            }
        }
    }
}

/** "2 h 14 min" med stora siffror och små enheter. */
@Composable
private fun bigDuration(ms: Long) = buildAnnotatedString {
    val unit = MaterialTheme.typography.headlineSmall.let {
        SpanStyle(fontSize = it.fontSize, letterSpacing = it.letterSpacing)
    }
    Format.duration(ms).split(" ").forEachIndexed { i, part ->
        if (part.first().isDigit()) {
            if (i > 0) withStyle(unit) { append("  ") }
            append(part)
        } else {
            withStyle(unit) { append(" $part") }
        }
    }
}

@Composable
private fun CardMenu(
    hasDose: Boolean,
    tint: Color,
    onUndoLast: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Mer", tint = tint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (hasDose) {
                DropdownMenuItem(text = { Text("Ångra senaste dosen") }, onClick = { open = false; onUndoLast() })
            }
            DropdownMenuItem(text = { Text("Ändra") }, onClick = { open = false; onEdit() })
            DropdownMenuItem(text = { Text("Ta bort") }, onClick = { open = false; onDelete() })
        }
    }
}

/** Dygnets doser som en tablettkarta: tagna är tomma, resten är kvar. */
@Composable
private fun DoseRow(taken: Int, max: Int, full: Color, outline: Color, textColor: Color) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (max in 1..6) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(max) { i -> CapsuleMark(empty = i < taken, color = full, outline = outline) }
            }
        }
        Text(
            when {
                max > 0 -> "$taken av $max tagna senaste dygnet"
                taken == 1 -> "1 dos senaste dygnet"
                else -> "$taken doser senaste dygnet"
            },
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
        )
    }
}

/** En liten kapsel i två toner, eller bara konturen om den är tagen. */
@Composable
fun CapsuleMark(empty: Boolean, color: Color, outline: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 26.dp, height = 13.dp)) {
        val radius = CornerRadius(size.height / 2)
        if (empty) {
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                outline,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = radius,
                style = Stroke(stroke),
            )
        } else {
            clipRect(right = size.width / 2) { drawRoundRect(color, cornerRadius = radius) }
            clipRect(left = size.width / 2) { drawRoundRect(color.copy(alpha = 0.5f), cornerRadius = radius) }
        }
    }
}
