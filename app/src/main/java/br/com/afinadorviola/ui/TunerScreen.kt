package br.com.afinadorviola.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.afinadorviola.R
import br.com.afinadorviola.dsp.GuitarString
import br.com.afinadorviola.dsp.MusicalNote
import br.com.afinadorviola.dsp.Tuning
import br.com.afinadorviola.dsp.TuningReading
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class MicStatus {
    IDLE, LISTENING, PERMISSION_DENIED, PERMISSION_BLOCKED, ERROR,
}

@Composable
internal fun TunerScreen(
    selectedString: GuitarString?,
    onSelectString: (GuitarString?) -> Unit,
    frequency: Double?,
    status: MicStatus,
    onToggleListening: () -> Unit,
) {
    val reading = frequency?.let { Tuning.read(it, selectedString) }
    Surface(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val wide = maxWidth >= 720.dp
            Column(
                modifier = Modifier
                    .widthIn(max = if (wide) 920.dp else 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.standard_guitar),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Readout(reading, selectedString?.note, status, Modifier.weight(1f))
                        TuningControls(
                            selectedString,
                            onSelectString,
                            status,
                            onToggleListening,
                            Modifier.weight(1f),
                        )
                    }
                } else {
                    Readout(reading, selectedString?.note, status)
                    TuningControls(selectedString, onSelectString, status, onToggleListening)
                }
            }
        }
    }
}

@Composable
private fun Readout(
    reading: TuningReading?,
    selectedNote: MusicalNote?,
    status: MicStatus,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cents = reading?.cents
    val tuned = cents != null && abs(cents) <= Tuning.IN_TUNE_CENTS
    val indicatorColor = when {
        cents == null -> colors.onSurfaceVariant
        tuned -> colors.primary
        else -> colors.secondary
    }
    val statusText = when {
        tuned -> R.string.in_tune
        cents != null && cents < 0 -> R.string.flat
        cents != null -> R.string.sharp
        else -> when (status) {
            MicStatus.IDLE -> R.string.mic_idle
            MicStatus.LISTENING -> R.string.mic_waiting
            MicStatus.PERMISSION_DENIED -> R.string.permission_denied
            MicStatus.PERMISSION_BLOCKED -> R.string.permission_blocked
            MicStatus.ERROR -> R.string.mic_error
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = reading?.detectedNote?.let { noteLabel(it) }
                    ?: stringResource(R.string.waiting_note),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Box(modifier = Modifier.heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
                if (reading != null) {
                    Text(
                        text = stringResource(R.string.readout_hz, reading.frequency),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            CentsMeter(cents, indicatorColor)

            Box(modifier = Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.Center) {
                if (cents != null) {
                    val rounded = cents.roundToInt()
                    Text(
                        text = if (rounded == 0) stringResource(R.string.zero_cents)
                        else stringResource(R.string.readout_cents, rounded),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        color = indicatorColor,
                    )
                }
            }
            Text(
                text = stringResource(statusText),
                style = MaterialTheme.typography.bodyLarge,
                color = indicatorColor,
                textAlign = TextAlign.Center,
            )
            val target = reading?.targetNote ?: selectedNote
            Box(modifier = Modifier.heightIn(min = 20.dp), contentAlignment = Alignment.Center) {
                if (target != null) {
                    Text(
                        text = stringResource(R.string.target_note, noteLabel(target), target.frequency),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CentsMeter(cents: Double?, indicatorColor: Color) {
    val colors = MaterialTheme.colorScheme
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(46.dp)) {
            val inset = 6.dp.toPx()
            val trackWidth = size.width - 2 * inset
            val middle = size.width / 2
            val baseline = size.height * 0.70f
            val inTuneWidth = trackWidth * (Tuning.IN_TUNE_CENTS / Tuning.METER_LIMIT_CENTS).toFloat()
            drawRoundRect(
                color = colors.primaryContainer,
                topLeft = Offset(middle - inTuneWidth / 2, 2.dp.toPx()),
                size = Size(inTuneWidth, size.height - 4.dp.toPx()),
                cornerRadius = CornerRadius(7.dp.toPx()),
            )
            drawLine(
                color = colors.outlineVariant,
                start = Offset(inset, baseline),
                end = Offset(size.width - inset, baseline),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            for (tick in 0..10) {
                val x = inset + trackWidth * tick / 10f
                val height = if (tick % 5 == 0) 13.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = if (tick == 5) colors.primary else colors.outline,
                    start = Offset(x, baseline - height),
                    end = Offset(x, baseline),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            if (cents != null) {
                val limit = Tuning.METER_LIMIT_CENTS
                val fraction = ((cents.coerceIn(-limit, limit) + limit) / (2 * limit)).toFloat()
                val x = inset + trackWidth * fraction
                drawLine(
                    color = indicatorColor,
                    start = Offset(x, 8.dp.toPx()),
                    end = Offset(x, baseline),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(indicatorColor, radius = 4.dp.toPx(), center = Offset(x, 8.dp.toPx()))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            for (label in listOf(R.string.meter_flat, R.string.meter_center, R.string.meter_sharp)) {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TuningControls(
    selectedString: GuitarString?,
    onSelectString: (GuitarString?) -> Unit,
    status: MicStatus,
    onToggleListening: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (status == MicStatus.LISTENING) {
            OutlinedButton(
                onClick = onToggleListening,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.pause_listening))
            }
        } else {
            val action = when (status) {
                MicStatus.PERMISSION_DENIED -> R.string.grant_permission
                MicStatus.PERMISSION_BLOCKED -> R.string.open_settings
                MicStatus.ERROR -> R.string.retry
                else -> R.string.start_listening
            }
            Button(
                onClick = onToggleListening,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(action))
            }
        }

        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.select_string),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            TuningOption(
                label = stringResource(R.string.automatic),
                detail = stringResource(R.string.reference_pitch),
                selected = selectedString == null,
                onClick = { onSelectString(null) },
            )
            GuitarString.entries.chunked(3).forEach { strings ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    strings.forEach { string ->
                        TuningOption(
                            label = noteLabel(string.note),
                            detail = stringResource(R.string.string_number, string.number),
                            selected = selectedString == string,
                            onClick = { onSelectString(string) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningOption(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 58.dp)
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun noteLabel(note: MusicalNote): String {
    val names = stringArrayResource(R.array.notes)
    return stringResource(R.string.note_name, names[note.pitchClass], note.octave)
}
