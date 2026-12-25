package com.newtty.tunes.ui.theme

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Interface size, text size and corner roundness, as Hamax Music offers them. */
object Appearance {
    private const val PREFS = "newtty_appearance"
    val interfaceScale = mutableFloatStateOf(1f)
    val textScale = mutableFloatStateOf(1f)
    val roundness = mutableFloatStateOf(1f)
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        interfaceScale.floatValue = prefs.getFloat("ui_scale", 1f).coerceIn(0.85f, 1.2f)
        textScale.floatValue = prefs.getFloat("text_scale", 1f).coerceIn(0.85f, 1.3f)
        roundness.floatValue = prefs.getFloat("roundness", 1f).coerceIn(0f, 1.8f)
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("ui_scale", interfaceScale.floatValue)
            .putFloat("text_scale", textScale.floatValue)
            .putFloat("roundness", roundness.floatValue)
            .apply()
    }
}

@Composable
fun AppearanceSizeRows() {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        SizeSlider("Interface size", Appearance.interfaceScale, 0.85f..1.2f)
        SizeSlider("Text size", Appearance.textScale, 0.85f..1.3f)
        SizeSlider("Corner roundness", Appearance.roundness, 0f..1.8f)
        TextButton(onClick = {
            Appearance.interfaceScale.floatValue = 1f
            Appearance.textScale.floatValue = 1f
            Appearance.roundness.floatValue = 1f
            Appearance.save(context)
        }) { Text("Reset sizes") }
    }
}

@Composable
private fun SizeSlider(label: String, state: MutableFloatState, range: ClosedFloatingPointRange<Float>) {
    val context = LocalContext.current
    // Applied on release: rescaling the screen under a moving finger makes the slider jump.
    var pending by remember(state.floatValue) { mutableFloatStateOf(state.floatValue) }
    Text("$label  ${(pending * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
    Slider(
        value = pending,
        onValueChange = { pending = it },
        onValueChangeFinished = {
            state.floatValue = pending
            Appearance.save(context)
        },
        valueRange = range,
    )
}
