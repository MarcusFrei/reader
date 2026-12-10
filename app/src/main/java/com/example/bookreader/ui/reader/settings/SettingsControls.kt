package com.example.bookreader.ui.reader.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Через сколько после остановки ползунка значение применяется (пересчёт страниц дорогой, поэтому не на каждый пиксель). */
internal const val SLIDER_APPLY_DELAY_MS = 500L

/** Раздел настроек: карточка с заголовком и необязательным пояснением. */
@Composable
internal fun SettingsSection(
    title: String,
    description: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (description != null) {
                    Text(
                        description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
internal fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    description: String? = null,
    onChecked: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title)
            if (description != null) HintText(description)
        }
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
    description: String? = null,
    onSelect: (T) -> Unit
) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        if (description != null) HintText(description)
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
            }
        }
    }
}

/**
 * Ползунок с отложенным применением: пока палец двигается, меняется только число на экране;
 * значение применяется, когда ползунок простоял [SLIDER_APPLY_DELAY_MS] мс, либо сразу при отпускании.
 * Так тяжёлая работа (например, пересчёт страниц при смене размера шрифта) не запускается на каждый сдвиг.
 */
@Composable
internal fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: (Float) -> String,
    steps: Int = 0,
    description: String? = null,
    onDone: (Float) -> Unit
) {
    // При смене сохранённого значения (в том числе после применения) ползунок синхронизируется с ним
    var current by remember(value) { mutableFloatStateOf(value) }
    val applyValue by rememberUpdatedState(onDone)

    // Каждое движение перезапускает отсчёт; если за полсекунды новых движений нет — применяем
    LaunchedEffect(current) {
        if (current != value) {
            delay(SLIDER_APPLY_DELAY_MS)
            applyValue(current)
        }
    }

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text(display(current), color = MaterialTheme.colorScheme.primary)
        }
        if (description != null) HintText(description)
        Slider(
            value = current,
            onValueChange = { current = it },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = { if (current != value) applyValue(current) }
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
