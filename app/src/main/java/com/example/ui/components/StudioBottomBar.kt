package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.StudioTab

private fun tabIconAndLabel(tab: StudioTab): Pair<ImageVector, String> {
  return when (tab) {
    StudioTab.ANALYZE -> Pair(Icons.Default.GraphicEq, "Analyze")
    StudioTab.STYLES -> Pair(Icons.Default.AutoFixHigh, "Styles")
    StudioTab.LIBRARY -> Pair(Icons.AutoMirrored.Filled.MenuBook, "Library")
    StudioTab.BUILD -> Pair(Icons.Default.Build, "Build")
    StudioTab.SIMPLE -> Pair(Icons.Default.Bolt, "Simple")
    StudioTab.LANES -> Pair(Icons.Default.ViewKanban, "Lanes")
    StudioTab.TAKES -> Pair(Icons.Default.Bookmarks, "Takes")
    StudioTab.ADVISOR -> Pair(Icons.Default.Security, "Advisor")
    StudioTab.TEMPLATE_PICKER -> Pair(Icons.Default.DashboardCustomize, "Templates")
    StudioTab.SESSIONS -> Pair(Icons.Default.History, "Sessions")
  }
}

private val PRIMARY_COMPACT_TABS = listOf(
  StudioTab.ANALYZE,
  StudioTab.BUILD,
  StudioTab.SIMPLE,
  StudioTab.LANES
)

private val OVERFLOW_WORKSPACE_TABS = listOf(
  StudioTab.TEMPLATE_PICKER to "Genre & style templates with live preview, mode filter & target selector",
  StudioTab.SESSIONS to "Saved prompt sessions history — search, reopen, rename & delete",
  StudioTab.STYLES to "316+ curated & Bank Suno v6 style prompts + Recent 20",
  StudioTab.LIBRARY to "Categorized presets, Quick Templates & searchable prompt bank",
  StudioTab.TAKES to "Saved beat takes, PASS/MISS tracking & next-change notes",
  StudioTab.ADVISOR to "5-point Suno v6 compliance audit & Google Search grounding"
)

/**
 * Compact 5-item phone Bottom Bar (< 600.dp): Analyze, Build, Simple, Lanes, and More.
 * Never clips or truncates on 360dp screens and respects gesture/button NavigationBar insets.
 */
@Composable
fun StudioBottomBar(
  currentTab: StudioTab,
  onTabSelected: (StudioTab) -> Unit,
  onOpenMoreSheet: () -> Unit = {}
) {
  val isOverflowTabActive = OVERFLOW_WORKSPACE_TABS.any { it.first == currentTab }

  Surface(
    color = StudioSurface,
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .border(0.5.dp, StudioBorder)
      .testTag("studio_bottom_bar"),
    shadowElevation = 8.dp
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically
    ) {
      PRIMARY_COMPACT_TABS.forEach { tab ->
        val isSelected = tab == currentTab
        val (icon, label) = tabIconAndLabel(tab)
        BottomNavCell(
          icon = icon,
          label = label,
          isSelected = isSelected,
          contentDesc = "$label tab",
          testTagName = "tab_${tab.name.lowercase()}",
          onClick = { onTabSelected(tab) },
          modifier = Modifier.weight(1f)
        )
      }

      BottomNavCell(
        icon = Icons.Default.Apps,
        label = "More",
        isSelected = isOverflowTabActive,
        contentDesc = "More workspaces and tools menu",
        testTagName = "tab_more",
        onClick = onOpenMoreSheet,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun BottomNavCell(
  icon: ImageVector,
  label: String,
  isSelected: Boolean,
  contentDesc: String,
  testTagName: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(RoundedCornerShape(8.dp))
      .semantics {
        selected = isSelected
        contentDescription = contentDesc
      }
      .clickable { onClick() }
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag(testTagName)
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(if (isSelected) AmberContainer else Color.Transparent),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isSelected) AmberGold else TextSecondary,
        modifier = Modifier.size(19.dp)
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
      ),
      color = if (isSelected) AmberGold else TextSecondary,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Clip
    )
  }
}

/**
 * Adaptive Overflow Sheet opened by the 5th Bottom Bar button ("More") on compact phones,
 * giving full-width 48dp+ access to Styles, Library, Takes, Advisor, Studio Tools, Full Backup, and Preferences.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspacesOverflowSheet(
  currentTab: StudioTab,
  onSelectTab: (StudioTab) -> Unit,
  onOpenTools: () -> Unit,
  onOpenFullBackup: () -> Unit,
  onOpenPreferences: () -> Unit,
  onDismiss: () -> Unit
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = StudioSurface,
    contentColor = TextPrimary,
    modifier = Modifier.testTag("workspaces_overflow_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "STUDIO WORKSPACES & UTILITIES",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
          color = AmberGold
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close overflow menu", tint = TextSecondary)
        }
      }

      OVERFLOW_WORKSPACE_TABS.forEach { (tab, subtitle) ->
        val (icon, label) = tabIconAndLabel(tab)
        val isSelected = currentTab == tab
        Surface(
          color = if (isSelected) AmberContainer else StudioCard,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(
            width = if (isSelected) 1.dp else 0.5.dp,
            color = if (isSelected) AmberGold else StudioBorder
          ),
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
              onSelectTab(tab)
              onDismiss()
            }
            .testTag("tab_${tab.name.lowercase()}")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) AmberGold else StudioCyan,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = label,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (isSelected) AmberGold else TextPrimary
                )
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary
                )
              }
            }
            if (isSelected) {
              Text(
                text = "ACTIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AmberGold
              )
            }
          }
        }
      }

      HorizontalDivider(color = StudioBorder)

      Text(
        text = "QUICK STUDIO LAUNCHERS",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = StudioCyan
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenTools()
          },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("overflow_action_tools")
        ) {
          Icon(Icons.Default.Handyman, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Tools", color = StudioCyan)
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenFullBackup()
          },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("overflow_action_full_backup")
        ) {
          Icon(Icons.Default.Backup, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Backup v2", color = AmberGold)
        }
      }

      OutlinedButton(
        onClick = {
          onDismiss()
          onOpenPreferences()
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .testTag("overflow_action_preferences")
      ) {
        Icon(Icons.Default.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Studio Preferences & DSP Drawer", color = TextPrimary)
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

/**
 * Adaptive vertical Navigation Rail shown on Medium and Expanded tablet/foldable screens (>= 600.dp).
 */
@Composable
fun StudioNavigationRail(
  currentTab: StudioTab,
  onTabSelected: (StudioTab) -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = StudioSurface,
    modifier = modifier
      .width(80.dp)
      .fillMaxHeight()
      .navigationBarsPadding()
      .border(0.5.dp, StudioBorder)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      StudioTab.entries.forEach { tab ->
        val selected = tab == currentTab
        val (icon, label) = tabIconAndLabel(tab)

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AmberContainer else Color.Transparent)
            .semantics { this.selected = selected }
            .clickable { onTabSelected(tab) }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("rail_tab_${tab.name.lowercase()}")
        ) {
          Icon(
            imageVector = icon,
            contentDescription = "$label workspace tab",
            tint = if (selected) AmberGold else TextSecondary,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 11.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) AmberGold else TextSecondary
          )
        }
      }
    }
  }
}
