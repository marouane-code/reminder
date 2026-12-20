package com.eyecare.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eyecare.app.domain.util.ColorUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    val initialColor = remember(initialHex) { ColorUtils.parseHexColor(initialHex) }
    var red by remember { mutableFloatStateOf(initialColor.red) }
    var green by remember { mutableFloatStateOf(initialColor.green) }
    var blue by remember { mutableFloatStateOf(initialColor.blue) }
    var hexText by remember { mutableStateOf(ColorUtils.colorToHex(initialColor)) }

    val selectedColor = Color(red = red, green = green, blue = blue)
    val contentOnSelected = ColorUtils.contentColorFor(selectedColor)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Choose Medication Color",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(selectedColor)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = hexText,
                        color = contentOnSelected,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Preset colors",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ColorUtils.defaultPaletteHex.forEach { presetHex ->
                        val presetColor = ColorUtils.parseHexColor(presetHex)
                        val isSelected = hexText.equals(presetHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(presetColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    red = presetColor.red
                                    green = presetColor.green
                                    blue = presetColor.blue
                                    hexText = presetHex.uppercase()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = ColorUtils.contentColorFor(presetColor),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Custom mix",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RgbSliderRow(
                    label = "R",
                    value = red,
                    activeColor = Color(0xFFE53935),
                    onValueChange = {
                        red = it
                        hexText = ColorUtils.colorToHex(Color(red, green, blue))
                    }
                )
                RgbSliderRow(
                    label = "G",
                    value = green,
                    activeColor = Color(0xFF43A047),
                    onValueChange = {
                        green = it
                        hexText = ColorUtils.colorToHex(Color(red, green, blue))
                    }
                )
                RgbSliderRow(
                    label = "B",
                    value = blue,
                    activeColor = Color(0xFF1E88E5),
                    onValueChange = {
                        blue = it
                        hexText = ColorUtils.colorToHex(Color(red, green, blue))
                    }
                )

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        val cleaned = if (input.startsWith("#")) input.take(7) else "#${input.take(6)}"
                        hexText = cleaned.uppercase()
                        if (ColorUtils.isValidHex(cleaned) && cleaned.length == 7) {
                            val parsed = ColorUtils.parseHexColor(cleaned)
                            red = parsed.red
                            green = parsed.green
                            blue = parsed.blue
                        }
                    },
                    label = { Text("Hex color") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onColorSelected(ColorUtils.colorToHex(selectedColor)) }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Float,
    activeColor: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = activeColor,
            modifier = Modifier.width(18.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = (value * 255f).toInt().toString(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(30.dp)
        )
    }
}
