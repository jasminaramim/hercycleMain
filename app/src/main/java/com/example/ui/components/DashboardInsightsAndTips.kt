package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.CyclePhase
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.DailyLog
import com.example.ui.theme.HerDeepPurple
import com.example.ui.theme.HerLavender
import com.example.ui.theme.HerOvulationPurple
import com.example.ui.theme.HerRose
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings

@Composable
fun DashboardInsightsCard(
  prediction: CyclePredictionSummary,
  dailyLogs: List<DailyLog>,
  onNavigateToInsights: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current

  val topSymptom = prediction.symptomCounts.entries.firstOrNull()
  val topMood = prediction.moodCounts.entries.firstOrNull()
  val recentAvgWater = remember(dailyLogs) {
    val withWater = dailyLogs.take(7).filter { it.waterGlasses > 0 }
    if (withWater.isEmpty()) null else withWater.map { it.waterGlasses }.average().toInt()
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
      .testTag("home_insights_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(
                    HerRose.copy(alpha = 0.22f),
                    HerLavender.copy(alpha = 0.24f),
                  ),
                ),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Insights,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = strings.homeInsightsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = strings.phaseLabel(prediction.currentPhase),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(
          onClick = onNavigateToInsights,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("home_view_insights_button"),
        ) {
          Text(
            text = strings.viewFullInsightsLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = strings.viewFullInsightsLabel,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      // 3-Column Snapshot Metrics
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        InsightSnapshotPill(
          label = strings.avgCycleLengthLabel,
          value = "${LocaleFormatter.formatNumber(prediction.computedAverageCycleLength, language)} ${strings.daysUnit}",
          accent = HerRose,
          modifier = Modifier.weight(1f),
        )
        InsightSnapshotPill(
          label = strings.avgPeriodDurationLabel,
          value = "${LocaleFormatter.formatNumber(prediction.computedAveragePeriodDuration, language)} ${strings.daysUnit}",
          accent = HerLavender,
          modifier = Modifier.weight(1f),
        )
        InsightSnapshotPill(
          label = strings.cycleRegularityLabel,
          value = strings.regularityLabel(prediction.regularity),
          accent = HerDeepPurple,
          modifier = Modifier.weight(1f),
        )
      }

      // Phase-aware insight banner
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = phaseInsightSummary(prediction.currentPhase, language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // Personal Pattern Chips (Top Symptom / Top Mood / Avg Water)
      if (topSymptom != null || topMood != null || recentAvgWater != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (topSymptom != null) {
            PatternChip(
              title = strings.topSymptomLabel,
              value = "${strings.symptomLabel(topSymptom.key)} (${LocaleFormatter.formatNumber(topSymptom.value, language)})",
              modifier = Modifier.weight(1f),
            )
          }
          if (topMood != null) {
            PatternChip(
              title = strings.topMoodLabel,
              value = strings.moodLabel(topMood.key),
              modifier = Modifier.weight(1f),
            )
          } else if (recentAvgWater != null) {
            PatternChip(
              title = strings.waterIntakeLabel,
              value = "${LocaleFormatter.formatNumber(recentAvgWater, language)} ${strings.glassesUnit}",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InsightSnapshotPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = accent.copy(alpha = 0.1f),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PatternChip(
  title: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private data class HomeWellnessTipItem(
  val category: String,
  val title: String,
  val body: String,
  val icon: ImageVector,
  val accent: Color,
)

@Composable
fun DashboardWellnessTipsSection(
  phase: CyclePhase,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val featuredTip = remember(phase, language) { featuredPhaseTip(phase, language) }
  val tipsCarousel = remember(phase, language) { buildPhaseCareTips(phase, language) }
  var savedTipIndices by remember { mutableStateOf(emptySet<Int>()) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_tips_section"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Section Header
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = strings.homeTipsTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = strings.homeTipsSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Featured Botanical Wellness Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(24.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
    ) {
      Column {
        Box {
          Image(
            painter = painterResource(id = R.drawable.img_wellness_banner_1796266579032),
            contentDescription = strings.dailyWellnessTipTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(112.dp)
              .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
          )
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(12.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(5.dp))
              Text(
                text = strings.phaseLabel(phase),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = strings.dailyWellnessTipTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = featuredTip,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Horizontal Curated Care Tips Carousel
    LazyRow(
      contentPadding = PaddingValues(horizontal = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      itemsIndexed(tipsCarousel) { idx, tip ->
        val isSaved = idx in savedTipIndices
        val borderColor by animateColorAsState(
          targetValue = if (isSaved) tip.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          label = "tip_border",
        )
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .width(244.dp)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable {
              savedTipIndices = if (isSaved) savedTipIndices - idx else savedTipIndices + idx
            }
            .testTag("home_tip_card_$idx"),
        ) {
          Column(
            modifier = Modifier
              .background(
                Brush.verticalGradient(
                  listOf(
                    tip.accent.copy(alpha = 0.12f),
                    MaterialTheme.colorScheme.surface,
                  ),
                ),
              )
              .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tip.accent.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = tip.icon,
                    contentDescription = null,
                    tint = tip.accent,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                  color = tip.accent.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = tip.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tip.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              IconButton(
                onClick = {
                  savedTipIndices = if (isSaved) savedTipIndices - idx else savedTipIndices + idx
                },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                  contentDescription = tip.title,
                  tint = if (isSaved) HerRose else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Text(
              text = tip.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = tip.body,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              minLines = 3,
              maxLines = 4,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

private fun phaseInsightSummary(phase: CyclePhase, language: AppLanguage): String = when (phase) {
  CyclePhase.MENSTRUAL -> if (language == AppLanguage.BN) {
    "পিরিয়ড পর্বে হরমোনের মাত্রা কম থাকে, তাই শরীরে বিশ্রাম ও উষ্ণতার চাহিদা বেশি হতে পারে।"
  } else {
    "Hormone levels are at their baseline now — gentle pacing, warmth, and iron-rich nourishment support recovery."
  }
  CyclePhase.FOLLICULAR -> if (language == AppLanguage.BN) {
    "ইস্ট্রোজেন ধীরে ধীরে বাড়ছে — এই সময়ে মনোযোগ, কাজের উদ্যম ও মানসিক সতেজতা সাধারণত বেশি অনুভূত হয়।"
  } else {
    "Rising estrogen often brings clearer focus, lighter mood, and steady physical energy for daily goals."
  }
  CyclePhase.OVULATION -> if (language == AppLanguage.BN) {
    "ডিম্বস্ফোটন পর্বে শরীরে প্রাণশক্তি সর্বোচ্চ পর্যায়ে থাকে; তাপমাত্রা বা ডিসচার্জের সূক্ষ্ম পরিবর্তন নোট করুন।"
  } else {
    "Mid-cycle energy peaks around ovulation — notice subtle temperature or cervical fluid changes in your daily log."
  }
  CyclePhase.LUTEAL -> if (language == AppLanguage.BN) {
    "প্রোজেস্টেরন বৃদ্ধির ফলে ঘুম বা মিষ্টি খাবারের চাহিদা বাড়তে পারে; হালকা খাবার ও পর্যাপ্ত ঘুম সাহায্য করে।"
  } else {
    "Progesterone rises in the luteal phase, so extra sleep, steady hydration, and calming routines feel especially grounding."
  }
  CyclePhase.UNKNOWN -> if (language == AppLanguage.BN) {
    "নিয়মিত পিরিয়ড ও দৈনিক অনুভূতি লগ করলে আপনার ব্যক্তিগত সাইকেল প্যাটার্ন ও বিশ্লেষণ আরও নিখুঁত হবে।"
  } else {
    "Log your period dates and daily symptoms to unlock personalized cycle trends and phase insights."
  }
}

private fun featuredPhaseTip(phase: CyclePhase, language: AppLanguage): String = when (phase) {
  CyclePhase.MENSTRUAL -> if (language == AppLanguage.BN) {
    "পিরিয়ডের সময় পর্যাপ্ত পানি পান করুন, হালকা উষ্ণ পানীয় নিন এবং আয়রনসমৃদ্ধ খাবার (যেমন শাকসবজি, ডাল, খেজুর) রাখুন।"
  } else {
    "Stay hydrated, enjoy warm herbal tea, and include iron-rich foods like leafy greens, lentils, and dates."
  }
  CyclePhase.FOLLICULAR -> if (language == AppLanguage.BN) {
    "ফলিকুলার পর্বে শক্তি বাড়তে থাকে — হালকা যোগব্যায়াম, সকালের হাঁটা এবং তাজা ফল-সবজি উপকারী হতে পারে।"
  } else {
    "Energy often rises during the follicular phase — morning walks, stretching, and fresh whole foods feel great now."
  }
  CyclePhase.OVULATION -> if (language == AppLanguage.BN) {
    "এই সময়ে শরীরের তাপমাত্রা ও মেজাজের পরিবর্তন লক্ষ্য করে দৈনিক জার্নালে নোট রাখুন এবং প্রচুর পানি পান করুন।"
  } else {
    "Notice subtle shifts in energy or cervical fluid, keep hydrated, and note any mid-cycle signals in your journal."
  }
  CyclePhase.LUTEAL -> if (language == AppLanguage.BN) {
    "লুটিয়াল পর্বে পর্যাপ্ত ঘুম (৭–৮ ঘণ্টা) ও ম্যাগনেসিয়ামযুক্ত খাবার যেমন বাদাম-বীজ মানসিক প্রশান্তিতে সাহায্য করে।"
  } else {
    "Prioritize 7–8 hours of rest and soothing magnesium-rich snacks like almonds, pumpkin seeds, and dark greens."
  }
  CyclePhase.UNKNOWN -> if (language == AppLanguage.BN) {
    "নিয়মিত পিরিয়ড ও দৈনিক উপসর্গ লগ করলে আপনার শরীরের ছন্দ সহজেই বুঝতে পারবেন।"
  } else {
    "Log your cycle dates and daily symptoms to unlock personalized wellness rhythm tips."
  }
}

private fun buildPhaseCareTips(phase: CyclePhase, language: AppLanguage): List<HomeWellnessTipItem> {
  val isBn = language == AppLanguage.BN
  return when (phase) {
    CyclePhase.MENSTRUAL -> listOf(
      HomeWellnessTipItem(
        category = if (isBn) "পুষ্টি" else "Nutrition",
        title = if (isBn) "আয়রন ও উষ্ণ খাবার" else "Iron & Warm Meals",
        body = if (isBn) "পালংশাক, মসুর ডাল, খেজুর ও ভিটামিন-সি সমৃদ্ধ ফল রক্তস্বল্পতা ও দুর্বলতা কমাতে সাহায্য করে।" else "Pair spinach, lentils, or dates with vitamin C foods like citrus to replenish iron gently.",
        icon = Icons.Rounded.Restaurant,
        accent = HerRose,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "হাইড্রেশন" else "Hydration",
        title = if (isBn) "আদা বা ক্যামোমাইল চা" else "Warm Herbal Infusions",
        body = if (isBn) "কুসুম গরম পানি ও আদা চা পেশির টান শিথিল করে এবং পেট ফাঁপা কমাতে সহায়তা করে।" else "Warm water and soothing ginger or chamomile tea ease cramping and keep bloating low.",
        icon = Icons.Rounded.LocalDrink,
        accent = Color(0xFF0284C7),
      ),
      HomeWellnessTipItem(
        category = if (isBn) "ব্যায়াম" else "Movement",
        title = if (isBn) "মৃদু স্ট্রেচিং" else "Gentle Restorative Stretch",
        body = if (isBn) "হালকা চাইল্ড পোজ বা ৫–১০ মিনিট ধীরে শ্বাস নিয়ে স্ট্রেচ করলে কোমরের ব্যথা আরাম পায়।" else "Five minutes of gentle lower-back stretches or child's pose can ease pelvic tension.",
        icon = Icons.Rounded.SelfImprovement,
        accent = HerLavender,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "বিশ্রাম" else "Sleep",
        title = if (isBn) "উষ্ণ সেঁক ও গভীর ঘুম" else "Heat Comfort & Rest",
        body = if (isBn) "তলপেটে হট ওয়াটার ব্যাগ এবং তাড়াতাড়ি ঘুমানো শরীরের দ্রুত পুনর্গঠনে সহায়ক।" else "A warm compress before an early bedtime comforts cramps and supports deeper sleep.",
        icon = Icons.Rounded.Bedtime,
        accent = HerOvulationPurple,
      ),
    )
    CyclePhase.FOLLICULAR -> listOf(
      HomeWellnessTipItem(
        category = if (isBn) "শক্তি ও ব্যায়াম" else "Movement",
        title = if (isBn) "সক্রিয় ওয়ার্কআউট" else "Fresh Cardio & Flow",
        body = if (isBn) "এই ধাপে শরীর দ্রুত শক্তি পায় — প্রাণবন্ত হাঁটা, সাইক্লিং বা নাচ মন ভালো রাখে।" else "Rising energy makes this an ideal window for brisk walks, cycling, or upbeat flow.",
        icon = Icons.Rounded.SelfImprovement,
        accent = HerLavender,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "পুষ্টি" else "Nutrition",
        title = if (isBn) "রঙিন সালাদ ও প্রোটিন" else "Fresh Greens & Protein",
        body = if (isBn) "অঙ্কুরিত ডাল, ডিম, দই ও তাজা সবজি হরমোনের ভারসাম্য ও ত্বকের উজ্জ্বলতা বাড়ায়।" else "Fermented foods, lean protein, and crisp greens support hormone metabolism and clarity.",
        icon = Icons.Rounded.Restaurant,
        accent = HerRose,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "হাইড্রেশন" else "Hydration",
        title = if (isBn) "লেবু-পানি ও সতেজতা" else "Citrus Hydration Boost",
        body = if (isBn) "দিনে ৭–৮ গ্লাস পানি এবং শসা বা পুদিনা মেশানো পানি আপনাকে সারাদিন চনমনে রাখবে।" else "Sip 7–8 glasses of water infused with mint or lemon to match your rising metabolism.",
        icon = Icons.Rounded.LocalDrink,
        accent = Color(0xFF0284C7),
      ),
      HomeWellnessTipItem(
        category = if (isBn) "সেলফ-কেয়ার" else "Self-Care",
        title = if (isBn) "নতুন পরিকল্পনা করুন" else "Creative Momentum",
        body = if (isBn) "নতুন অভ্যাস শুরু বা পড়াশোনা-কাজের বড় লক্ষ্য সাজানোর জন্য এটি দারুণ সময়।" else "Use this naturally clear-headed phase to brainstorm projects and build positive habits.",
        icon = Icons.Rounded.Spa,
        accent = HerDeepPurple,
      ),
    )
    CyclePhase.OVULATION -> listOf(
      HomeWellnessTipItem(
        category = if (isBn) "হাইড্রেশন" else "Hydration",
        title = if (isBn) "ইলেক্ট্রোলাইট ও পানি" else "Steady Electrolyte Balance",
        body = if (isBn) "ডিম্বস্ফোটন পর্বে ডাবের পানি ও পর্যাপ্ত বিশুদ্ধ পানি শরীরের তাপমাত্রা স্বাভাবিক রাখে।" else "Coconut water and plenty of pure water support optimal temperature and fluid balance.",
        icon = Icons.Rounded.LocalDrink,
        accent = Color(0xFF0284C7),
      ),
      HomeWellnessTipItem(
        category = if (isBn) "পুষ্টি" else "Nutrition",
        title = if (isBn) "অ্যান্টিঅক্সিডেন্ট খাবার" else "Antioxidant Bowl",
        body = if (isBn) "বেরি, টমেটো, ব্রকলি ও বাদাম শরীরের কোষ সুস্থ রাখতে এবং প্রদাহ কমাতে সাহায্য করে।" else "Berries, colorful veggies, and walnuts nourish cellular vitality during peak mid-cycle days.",
        icon = Icons.Rounded.Restaurant,
        accent = HerRose,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "সেলফ-কেয়ার" else "Self-Care",
        title = if (isBn) "সংকেত নোট করুন" else "Track Mid-Cycle Signals",
        body = if (isBn) "হালকা একপাশে ব্যথা বা শক্তির পরিবর্তন হলে দৈনিক জার্নালে লিখে রাখুন।" else "Note energy highs, cervical fluid changes, or mild twinges in today's journal entry.",
        icon = Icons.Rounded.Spa,
        accent = HerOvulationPurple,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "বিশ্রাম" else "Sleep",
        title = if (isBn) "সুষম ছন্দ বজায় রাখুন" else "Consistent Wind-Down",
        body = if (isBn) "উচ্চ শক্তির মাঝেও রাতে নির্দিষ্ট সময়ে ঘুমালে হরমোনের ছন্দ স্থির থাকে।" else "Even when energy feels abundant, keeping a steady sleep schedule protects hormone rhythm.",
        icon = Icons.Rounded.Bedtime,
        accent = HerLavender,
      ),
    )
    CyclePhase.LUTEAL, CyclePhase.UNKNOWN -> listOf(
      HomeWellnessTipItem(
        category = if (isBn) "পুষ্টি" else "Nutrition",
        title = if (isBn) "ম্যাগনেসিয়াম ও ফাইবার" else "Magnesium & Complex Carbs",
        body = if (isBn) "মিষ্টি আলু, ওটস, কলা ও ডার্ক চকোলেট মুড সুইং ও ক্ষুধার ওঠানামা কমায়।" else "Oats, sweet potatoes, bananas, and dark chocolate help stabilize mood and cravings.",
        icon = Icons.Rounded.Restaurant,
        accent = HerRose,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "বিশ্রাম" else "Sleep",
        title = if (isBn) "স্ক্রিন-মুক্ত রাত" else "Screen-Free Evening",
        body = if (isBn) "ঘুমানোর ৩০ মিনিট আগে ফোন সরিয়ে হালকা বই বা মৃদু মিউজিক শুনলে ঘুম ভালো হয়।" else "Dim lights and step away from screens 30 minutes before bed for deeper luteal sleep.",
        icon = Icons.Rounded.Bedtime,
        accent = HerOvulationPurple,
      ),
      HomeWellnessTipItem(
        category = if (isBn) "হাইড্রেশন" else "Hydration",
        title = if (isBn) "লবণ ও ক্যাফেইন কমান" else "Balance Salt & Caffeine",
        body = if (isBn) "অতিরিক্ত চা-কফি ও লবণাক্ত খাবার কমালে পেট ফাঁপা ও স্তনের অস্বস্তি অনেকটাই কমে।" else "Moderating caffeine and salty snacks reduces pre-period water retention and tension.",
        icon = Icons.Rounded.LocalDrink,
        accent = Color(0xFF0284C7),
      ),
      HomeWellnessTipItem(
        category = if (isBn) "মানসিক প্রশান্তি" else "Mindfulness",
        title = if (isBn) "গভীর শ্বাস-প্রশ্বাস" else "4-7-8 Breathing Reset",
        body = if (isBn) "উদ্বেগ বা খিটখিটে ভাব লাগলে ৪ সেকেন্ড শ্বাস নিয়ে ধীরে ছাড়ুন — মন শান্ত হবে।" else "Pause for three slow breaths when feeling overwhelmed; gentle journaling also helps.",
        icon = Icons.Rounded.Spa,
        accent = HerLavender,
      ),
    )
  }
}
