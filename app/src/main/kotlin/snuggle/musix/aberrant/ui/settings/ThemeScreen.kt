@file:OptIn(
  ExperimentalMaterial3ExpressiveApi::class,
  ExperimentalLayoutApi::class,
  ExperimentalMaterial3Api::class,
)

package snuggle.musix.aberrant.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.DarkModeKey
import snuggle.musix.aberrant.constants.IsMonochromeThemeKey
import snuggle.musix.aberrant.constants.IsNothingThemeKey
import snuggle.musix.aberrant.constants.PureBlackKey
import snuggle.musix.aberrant.constants.PureBlackMiniPlayerKey
import snuggle.musix.aberrant.constants.SelectedThemeColorKey
import snuggle.musix.aberrant.ui.component.NothingDottedDivider
import snuggle.musix.aberrant.ui.component.NothingSectionHeader
import snuggle.musix.aberrant.ui.component.NothingSwitch
import snuggle.musix.aberrant.ui.theme.CyberpunkPalette
import snuggle.musix.aberrant.ui.theme.CyberpunkThemeKey
import snuggle.musix.aberrant.ui.theme.DefaultThemeColor
import snuggle.musix.aberrant.ui.theme.NothingDarkTokens
import snuggle.musix.aberrant.ui.theme.NothingFonts
import snuggle.musix.aberrant.ui.theme.NothingLightTokens
import snuggle.musix.aberrant.ui.theme.NothingRed
import snuggle.musix.aberrant.ui.theme.NothingTextStyles
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeScreen(navController: NavController, highlightKey: String? = null) {
  val (darkMode, onDarkModeChange) = rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
  val (pureBlack, onPureBlackChangeRaw) = rememberPreference(PureBlackKey, defaultValue = false)
  val (_, onPureBlackMiniPlayerChange) =
    rememberPreference(PureBlackMiniPlayerKey, defaultValue = false)
  val (isMonochrome, onMonochromeChange) =
    rememberPreference(IsMonochromeThemeKey, defaultValue = false)
  val (isNothingTheme, onNothingThemeChange) =
    rememberPreference(IsNothingThemeKey, defaultValue = false)
  val (cyberpunkSelected, onCyberpunkChange) =
    rememberPreference(CyberpunkThemeKey, defaultValue = false)
  val isCyberpunk = CyberpunkPalette.active(
    cyberpunkSelected, darkMode == DarkMode.ON, isNothingTheme, isMonochrome, pureBlack,
  )

  val onPureBlackChange: (Boolean) -> Unit = { enabled ->
    onPureBlackChangeRaw(enabled)
    onPureBlackMiniPlayerChange(enabled)
  }
  val (selectedThemeColorInt, onSelectedThemeColorChange) =
    rememberPreference(SelectedThemeColorKey, DefaultThemeColor.toArgb())

  val selectedThemeColor = Color(selectedThemeColorInt)

  val handleColorSelection: (Color) -> Unit = { color ->
    onCyberpunkChange(false)
    onNothingThemeChange(false)
    onMonochromeChange(false)
    onSelectedThemeColorChange(color.toArgb())
  }

  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing

  Scaffold(
    containerColor = if (isNothing) tokens.canvas else MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text =
              if (isNothing) stringResource(R.string.theme_colors).uppercase()
              else stringResource(R.string.theme_colors),
            style =
              if (isNothing) NothingTextStyles.screenTitle
              else MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(
              painterResource(R.drawable.arrow_back),
              contentDescription = stringResource(R.string.cd_back),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = if (isNothing) tokens.canvas else Color.Transparent,
            scrolledContainerColor =
              if (isNothing) tokens.canvas else MaterialTheme.colorScheme.surface,
          ),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier =
        Modifier.fillMaxSize()
          .then(
            if (isNothing) {
              Modifier.background(tokens.canvas)
            } else {
              Modifier.background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f),
                      MaterialTheme.colorScheme.surface,
                    ),
                ),
              )
            },
          )
          .padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      item {
        if (isNothing) {
          NothingSectionHeader(
            title = stringResource(R.string.theme_mode),
            showLiveDot = true,
            modifier = Modifier.padding(bottom = 14.dp),
          )
        } else {
          Text(
            text = stringResource(R.string.theme_mode),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            NothingThemeModeCard(
              modifier = Modifier.weight(1f),
              title = stringResource(R.string.theme_mode_nothing),
              darkPreview = true,
              isSelected = isNothingTheme && darkMode != DarkMode.OFF,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(true)
                onDarkModeChange(DarkMode.ON)
                onPureBlackChange(true)
                onMonochromeChange(false)
              },
            )
            NothingThemeModeCard(
              modifier = Modifier.weight(1f),
              title = stringResource(R.string.theme_mode_nothing_light),
              darkPreview = false,
              isSelected = isNothingTheme && darkMode == DarkMode.OFF,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(true)
                onDarkModeChange(DarkMode.OFF)
                onPureBlackChange(false)
                onMonochromeChange(false)
              },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = stringResource(R.string.dark_theme_follow_system),
              icon = Icons.Rounded.BrightnessAuto,
              isSelected = !isCyberpunk && !isNothingTheme && darkMode == DarkMode.AUTO && !isMonochrome,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onDarkModeChange(DarkMode.AUTO)
                onPureBlackChange(false)
                onMonochromeChange(false)
              },
            )
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = "Light",
              icon = Icons.Rounded.LightMode,
              isSelected = !isCyberpunk && !isNothingTheme && darkMode == DarkMode.OFF && !isMonochrome,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onDarkModeChange(DarkMode.OFF)
                onPureBlackChange(false)
                onMonochromeChange(false)
              },
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = "Dark",
              icon = Icons.Rounded.DarkMode,
              isSelected =
                !isCyberpunk && !isNothingTheme && darkMode == DarkMode.ON && !pureBlack && !isMonochrome,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onDarkModeChange(DarkMode.ON)
                onPureBlackChange(false)
                onMonochromeChange(false)
              },
            )
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = "AMOLED",
              icon = Icons.Rounded.Contrast,
              isSelected = !isCyberpunk && !isNothingTheme && pureBlack && !isMonochrome,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onDarkModeChange(DarkMode.ON)
                onPureBlackChange(true)
                onMonochromeChange(false)
              },
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = stringResource(R.string.theme_mode_monochrome),
              painter = painterResource(R.drawable.ic_monochrome_mode),
              isSelected = !isCyberpunk && !isNothingTheme && isMonochrome && !pureBlack,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onMonochromeChange(true)
                onPureBlackChange(false)
              },
            )
            ThemeModeCard(
              modifier = Modifier.weight(1f),
              title = "Monochrome OLED",
              painter = painterResource(R.drawable.ic_monochrome_mode),
              isSelected = !isCyberpunk && !isNothingTheme && isMonochrome && pureBlack,
              onClick = {
                onCyberpunkChange(false)
                onNothingThemeChange(false)
                onDarkModeChange(DarkMode.ON)
                onMonochromeChange(true)
                onPureBlackChange(true)
              },
            )
          }
          CyberpunkModeCard(
            selected = isCyberpunk,
            onClick = {
              onNothingThemeChange(false)
              onMonochromeChange(false)
              onDarkModeChange(DarkMode.ON)
              onPureBlackChange(false)
              onCyberpunkChange(true)
            },
          )
        }
      }

      item {
        if (isNothing) {
          NothingDottedDivider(color = tokens.border, modifier = Modifier.padding(vertical = 8.dp))
        } else {
          HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
          )
        }
      }

      item {
        if (isNothing) {
          NothingSectionHeader(
            title = stringResource(R.string.color_palette),
            subtitle = "LOCKED IN NOTHING",
            modifier = Modifier.padding(bottom = 14.dp),
          )
        } else {
          Text(
            text = stringResource(R.string.color_palette),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp, start = 4.dp),
          )
        }

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(if (isNothing) tokens.cardRadius else 32.dp),
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isNothing) tokens.surface1
                else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f),
            ),
          elevation = CardDefaults.cardElevation(0.dp),
          border =
            BorderStroke(
              1.dp,
              if (isNothing) tokens.border
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
            ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            if (isNothing || isCyberpunk) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier.size(8.dp).clip(CircleShape)
                    .background(if (isCyberpunk) Color(CyberpunkPalette.primary) else NothingRed),
                )
                Text(
                  text = stringResource(
                    if (isCyberpunk) R.string.theme_mode_cyberpunk_palette_hint
                    else R.string.theme_mode_nothing_desc,
                  ),
                  style = if (isCyberpunk) MaterialTheme.typography.bodyMedium else NothingTextStyles.body,
                  color = if (isCyberpunk) MaterialTheme.colorScheme.onSurfaceVariant else tokens.textSecondary,
                )
              }
            }
            val isDynamic = selectedThemeColor == DefaultThemeColor
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    if (!isDynamic) {
                      handleColorSelection(DefaultThemeColor)
                    } else {
                      handleColorSelection(Color(0xFF1E88E5))
                    }
                  }
                  .padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(
                        if (isNothing) tokens.surface2
                        else MaterialTheme.colorScheme.primaryContainer,
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painter = painterResource(R.drawable.palette),
                    contentDescription = null,
                    tint =
                      if (isNothing) tokens.textPrimary
                      else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                  )
                }
                Text(
                  text = stringResource(R.string.palette_dynamic),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (isNothing) {
                NothingSwitch(
                  checked = isDynamic && !isNothingTheme,
                  onCheckedChange = { checked ->
                    if (checked) {
                      handleColorSelection(DefaultThemeColor)
                    } else {
                      handleColorSelection(Color(0xFF1E88E5))
                    }
                  },
                )
              } else {
                Switch(
                  checked = isDynamic,
                  onCheckedChange = { checked ->
                    if (checked) {
                      handleColorSelection(DefaultThemeColor)
                    } else {
                      handleColorSelection(Color(0xFF1E88E5))
                    }
                  },
                )
              }
            }

            AnimatedVisibility(visible = !isDynamic && !isNothingTheme) {
              HsvColorPicker(
                initialColor =
                  if (selectedThemeColor == DefaultThemeColor) Color(0xFF1E88E5)
                  else selectedThemeColor,
                onColorCommit = { handleColorSelection(it) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CyberpunkModeCard(selected: Boolean, onClick: () -> Unit) {
  val shape = CutCornerShape(12.dp)
  val neon = Color(CyberpunkPalette.primary)
  val pink = Color(CyberpunkPalette.secondary)
  Box(
    modifier = Modifier.fillMaxWidth()
      .clip(shape)
      .background(Color(CyberpunkPalette.background))
      .border(1.dp, if (selected) neon else Color(CyberpunkPalette.outline), shape)
      .clickable(role = Role.RadioButton, onClick = onClick)
      .semantics { this.selected = selected },
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      var y = 0f
      while (y < size.height) {
        drawLine(neon.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y))
        y += 6.dp.toPx()
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        Icons.Rounded.Contrast,
        contentDescription = null,
        tint = neon,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          stringResource(R.string.theme_mode_cyberpunk),
          color = neon,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          stringResource(R.string.theme_mode_cyberpunk_desc),
          color = Color(CyberpunkPalette.muted),
          style = MaterialTheme.typography.bodySmall,
        )
      }
      Box(
        modifier = Modifier.size(8.dp).clip(CutCornerShape(2.dp))
          .background(if (selected) neon else pink),
      )
    }
  }
}

@Composable
private fun NothingThemeModeCard(
  modifier: Modifier = Modifier,
  title: String,
  darkPreview: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  snuggle.musix.shared.ui.components.SharedNothingThemeModeCard(
    modifier = modifier,
    title = title,
    darkPreview = darkPreview,
    isSelected = isSelected,
    onClick = onClick,
  )
}

@Composable
fun ThemeModeCard(
  modifier: Modifier = Modifier,
  title: String,
  icon: ImageVector? = null,
  painter: androidx.compose.ui.graphics.painter.Painter? = null,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  snuggle.musix.shared.ui.components.SharedThemeModeCard(
    modifier = modifier,
    title = title,
    icon = icon,
    painter = painter,
    isSelected = isSelected,
    isNothing = MaterialTheme.isNothingTheme,
    onClick = onClick,
  )
}

@Composable
fun HsvColorPicker(
  modifier: Modifier = Modifier,
  initialColor: Color,
  onColorCommit: (Color) -> Unit,
) {
  snuggle.musix.shared.ui.components.SharedHsvColorPicker(
    modifier = modifier,
    initialColor = initialColor,
    onColorCommit = onColorCommit,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  valueRange: ClosedFloatingPointRange<Float>,
  label: String,
  brush: Brush,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(bottom = 8.dp),
    )
    Box(
      modifier =
        Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(16.dp)).background(brush),
      contentAlignment = Alignment.CenterStart,
    ) {
      Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        colors =
          SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.Transparent,
            inactiveTrackColor = Color.Transparent,
          ),
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}
