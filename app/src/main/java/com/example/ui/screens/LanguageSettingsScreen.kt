package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.ui.components.BangladeshFlagIcon
import com.example.ui.components.UkFlagIcon
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSettingsScreen(
  onSelectLanguage: (AppLanguage) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val strings = LocalAppStrings.current
  val currentLanguage = LocalAppLanguage.current
  val sampleDate = LocalDate.of(2026, 12, 8)

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            strings.languageSettingsTitle,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
          titleContentColor = MaterialTheme.colorScheme.onBackground,
          navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 600.dp)
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = strings.languageSettingsSubtitle,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(4.dp))

        LanguageOptionCard(
          title = strings.englishOptionTitle,
          subtitle = "${strings.englishOptionSubtitle} • ${LocaleFormatter.formatFullDate(sampleDate, AppLanguage.EN)}",
          selected = currentLanguage == AppLanguage.EN,
          flagContent = { UkFlagIcon() },
          onClick = { onSelectLanguage(AppLanguage.EN) },
          modifier = Modifier.testTag("language_option_en"),
        )

        LanguageOptionCard(
          title = strings.banglaOptionTitle,
          subtitle = "${strings.banglaOptionSubtitle} • ${LocaleFormatter.formatFullDate(sampleDate, AppLanguage.BN)}",
          selected = currentLanguage == AppLanguage.BN,
          flagContent = { BangladeshFlagIcon() },
          onClick = { onSelectLanguage(AppLanguage.BN) },
          modifier = Modifier.testTag("language_option_bn"),
        )
      }
    }
  }
}

@Composable
private fun LanguageOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  flagContent: @Composable () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.surface,
    animationSpec = spring(),
    label = "lang_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    animationSpec = spring(),
    label = "lang_border",
  )
  val checkScale by animateFloatAsState(
    targetValue = if (selected) 1f else 0.7f,
    animationSpec = spring(),
    label = "lang_check",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(bgColor)
      .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .padding(18.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    flagContent()
    Spacer(Modifier.width(16.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (selected) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Selected",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .size(28.dp)
          .scale(checkScale),
      )
    } else {
      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(CircleShape)
          .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
      )
    }
  }
}
