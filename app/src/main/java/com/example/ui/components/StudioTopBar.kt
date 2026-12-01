package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JobType
import com.example.ui.theme.*

@Composable
fun StudioTopBar(
  activeLane: String,
  jobType: JobType,
  onJobTypeChanged: (JobType) -> Unit,
  onLaneClick: () -> Unit,
  onToolsClick: () -> Unit = {},
  onSettingsClick: () -> Unit = {},
  onExportClick: () -> Unit = {}
) {
  Surface(
    color = StudioSurface,
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .border(0.5.dp, StudioBorder),
    shadowElevation = 4.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Row 1: Brand Logo + Full Untruncated App Name + Tools & Settings Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .weight(1f)
            .padding(end = 4.dp)
        ) {
          BrandLogoImage(
            height = 44.dp,
            contentDescription = "BooDa Beat Enhancer neon ghost logo",
            framed = true,
            modifier = Modifier.testTag("app_header_logo")
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "BOODA BEAT ENHANCER",
              style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.2.sp
              ),
              color = AmberGold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Suno v6 Studio · 41 Lanes",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          IconButton(
            onClick = onToolsClick,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_open_tools")
          ) {
            Icon(
              imageVector = Icons.Default.Handyman,
              contentDescription = "Studio Tools",
              tint = StudioCyan,
              modifier = Modifier.size(20.dp)
            )
          }

          IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("action_open_settings")
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Studio Settings",
              tint = TextSecondary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      // Row 2: Active Lane Selector Chip + Export .txt Handoff Action
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ACTIVE LANE",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
          color = TextMuted,
          maxLines = 1,
          softWrap = false
        )

        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            color = StudioCardElevated,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f, fill = false)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onLaneClick() }
              .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
              .semantics {
                role = Role.Button
                contentDescription = "Active lane $activeLane. Tap to switch subgenre lane"
              }
              .testTag("active_lane_chip")
          ) {
            Row(
              modifier = Modifier
                .widthIn(min = 96.dp, max = 185.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = StudioCyan,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = activeLane,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Surface(
            color = AmberContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onExportClick() }
              .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
              .semantics {
                role = Role.Button
                contentDescription = "Export finalized Suno v6 prompt as .txt or copy to clipboard"
              }
              .testTag("action_header_export_prompt")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Export",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = AmberGold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      // Row 3: Job Type Toggle Bar (Preserve Extend vs Original Create)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(StudioBg)
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        val isPreserve = jobType == JobType.PRESERVE
        Box(
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPreserve) AmberGold else Color.Transparent)
            .clickable { onJobTypeChanged(JobType.PRESERVE) }
            .semantics {
              role = Role.Tab
              selected = isPreserve
              contentDescription = "Preserve Extend mode, locks original sample and vocals"
            }
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag("job_preserve_tab"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = if (isPreserve) Color.Black else TextSecondary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "PRESERVE (Extend)",
              style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = if (isPreserve) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (isPreserve) Color.Black else TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (!isPreserve) StudioCyan else Color.Transparent)
            .clickable { onJobTypeChanged(JobType.ORIGINAL) }
            .semantics {
              role = Role.Tab
              selected = !isPreserve
              contentDescription = "Original Create mode, fresh instrumental generation"
            }
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag("job_original_tab"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = if (!isPreserve) Color.Black else TextSecondary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "ORIGINAL (Create)",
              style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = if (!isPreserve) FontWeight.Bold else FontWeight.Medium
              ),
              color = if (!isPreserve) Color.Black else TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}
