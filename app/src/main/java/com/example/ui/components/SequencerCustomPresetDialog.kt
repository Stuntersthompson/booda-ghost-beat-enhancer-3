package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SequencerCustomPresetDialog(
  defaultName: String,
  defaultBpm: Int,
  activeSectionCount: Int,
  totalBars: Int,
  onDismiss: () -> Unit,
  onSave: (name: String, category: String, bpm: Int?) -> Unit
) {
  var nameInput by rememberSaveable { mutableStateOf(defaultName) }
  var bpmInput by rememberSaveable { mutableStateOf(defaultBpm.toString()) }
  var selectedCategory by rememberSaveable { mutableStateOf("Custom") }

  val categories = remember {
    listOf("Custom", "Hip-Hop & Trap", "Electronic & Dance", "R&B, Soul & Jazz", "Global & Bounce", "Rock & Cinematic")
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioCardElevated,
    titleContentColor = NeonCyan,
    title = {
      Text("Save Custom Sequencer Preset", fontWeight = FontWeight.Black)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Saves your current 16-section order ($activeSectionCount/16 active, $totalBars bars) and 4-lane stack into the preset library.",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        OutlinedTextField(
          value = nameInput,
          onValueChange = { if (it.length <= 48) nameInput = it },
          label = { Text("Preset Name") },
          placeholder = { Text(defaultName, color = TextMuted) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_preset_name_input")
        )
        OutlinedTextField(
          value = bpmInput,
          onValueChange = { raw ->
            bpmInput = raw.filter { it.isDigit() }.take(3)
          },
          label = { Text("Target BPM (50–220)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_preset_bpm_input")
        )
        Text(
          text = "Category",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = TextSecondary
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonMagentaContainer,
                selectedLabelColor = OnNeonMagentaContainer,
                containerColor = StudioCard,
                labelColor = TextSecondary
              ),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedBpm = bpmInput.toIntOrNull()?.coerceIn(50, 220)
          onSave(nameInput.ifBlank { defaultName }, selectedCategory, parsedBpm)
        },
        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("custom_preset_confirm_save")
      ) {
        Text("Save Preset", color = Color.Black, fontWeight = FontWeight.Black)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      ) {
        Text("Cancel", color = TextSecondary)
      }
    }
  )
}
