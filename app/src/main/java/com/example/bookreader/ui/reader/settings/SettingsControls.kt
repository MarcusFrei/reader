package com.example.bookreader.ui.reader.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun SectionTitle(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
internal fun SwitchRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

/** Выбор одного варианта из списка (горизонтально прокручиваемые «чипы»). */
@Composable
internal fun <T> ChipsRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
            }
        }
    }
}

/** Ползунок: значение применяется при отпускании, чтобы не писать в хранилище на каждый пиксель. */
@Composable
internal fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: (Float) -> String,
    steps: Int = 0,
    onDone: (Float) -> Unit
) {
    var dragging by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text(display(dragging))
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = { onDone(dragging) }
        )
    }
}

/** Поле ввода цвета в виде RRGGBB; вызывает [onValid], только когда введено корректное значение. */
@Composable
internal fun HexColorField(label: String, color: Int, modifier: Modifier, onValid: (Int) -> Unit) {
    var text by remember(color) { mutableStateOf("%06X".format(color and RGB_MASK)) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input.uppercase().take(HEX_LENGTH)
            if (text.length == HEX_LENGTH) text.toIntOrNull(16)?.let { onValid(it or OPAQUE_ALPHA) }
        },
        label = { Text(label) },
        singleLine = true,
        modifier = modifier
    )
}

private const val RGB_MASK = 0xFFFFFF
private const val HEX_LENGTH = 6
private const val OPAQUE_ALPHA = 0xFF shl 24
