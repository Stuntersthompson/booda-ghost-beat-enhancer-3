package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StudioLogoCharcoal

/**
 * Renders the tight-cropped Neon Ghost Studio emblem at its exact 1:1 square aspect ratio
 * using ContentScale.Fit on a matching midnight backdrop with a subtle neon cyan edge border.
 */
@Composable
fun BrandLogoImage(
  height: Dp,
  contentDescription: String?,
  framed: Boolean = true,
  modifier: Modifier = Modifier
) {
  val shape = RoundedCornerShape(10.dp)
  val containerModifier = modifier
    .height(height)
    .aspectRatio(1f)
    .clip(shape)
    .background(StudioLogoCharcoal)
    .let { base ->
      if (framed) base.border(1.dp, NeonCyan.copy(alpha = 0.45f), shape) else base
    }
    .semantics(mergeDescendants = true) {}

  Box(
    modifier = containerModifier,
    contentAlignment = Alignment.Center
  ) {
    Image(
      painter = painterResource(id = R.drawable.booda_official_logo),
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxSize()
        .padding(if (framed) 1.dp else 0.dp)
    )
  }
}
