package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.ui.HerCycleUiState
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.HerLavender
import com.example.ui.theme.HerRose
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings

@Composable
fun InsightsWellnessScreen(
  state: HerCycleUiState,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val prediction = state.prediction

  val wellnessArticles = remember(language) { buildWellnessArticles(language) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Text(
          text = strings.insightsTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          fontWeight = FontWeight.Bold,
        )
      }

      // 2x2 Analytics Cards
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightMetricCard(
              label = strings.avgCycleLengthLabel,
              value = "${LocaleFormatter.formatNumber(prediction.computedAverageCycleLength, language)} ${strings.daysUnit}",
              accent = HerRose,
              modifier = Modifier.weight(1f),
            )
            InsightMetricCard(
              label = strings.avgPeriodDurationLabel,
              value = "${LocaleFormatter.formatNumber(prediction.computedAveragePeriodDuration, language)} ${strings.daysUnit}",
              accent = HerLavender,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val minMaxText = if (prediction.shortestCycleLength != null && prediction.longestCycleLength != null) {
              "${LocaleFormatter.formatNumber(prediction.shortestCycleLength, language)} / ${LocaleFormatter.formatNumber(prediction.longestCycleLength, language)} ${strings.daysUnit}"
            } else {
              "—"
            }
            InsightMetricCard(
              label = strings.shortestLongestLabel,
              value = minMaxText,
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            InsightMetricCard(
              label = strings.cycleRegularityLabel,
              value = strings.regularityLabel(prediction.regularity),
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Cycle Length Trend Chart
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(strings.cycleTrendChartTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (prediction.historicalCycleLengths.isEmpty()) {
              Text(
                text = strings.insufficientChartData,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              CycleLineChart(
                values = prediction.historicalCycleLengths.takeLast(8),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(150.dp),
              )
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                prediction.historicalCycleLengths.takeLast(8).forEach { len ->
                  Text(
                    text = LocaleFormatter.formatNumber(len, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Symptom Frequency
      if (prediction.symptomCounts.isNotEmpty()) {
        item {
          val maxCount = prediction.symptomCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.symptomFrequencyTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              prediction.symptomCounts.entries.take(5).forEach { (symptom, count) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(strings.symptomLabel(symptom), style = MaterialTheme.typography.bodyMedium)
                    Text(
                      LocaleFormatter.formatNumber(count, language),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { count.toFloat() / maxCount.toFloat() },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(8.dp)
                      .clip(RoundedCornerShape(50)),
                  )
                }
              }
            }
          }
        }
      }

      // Wellness & Education Section
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_wellness_banner_1796266579032),
            contentDescription = strings.wellnessSectionTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(110.dp)
              .clip(RoundedCornerShape(22.dp)),
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = strings.wellnessSectionTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.wellnessSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(wellnessArticles, key = { it.title }) { article ->
        WellnessExpandableCard(article = article)
      }

      item {
        MedicalDisclaimerBanner(text = strings.medicalDisclaimerFull)
      }
    }
  }
}

@Composable
private fun InsightMetricCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(6.dp))
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
    }
  }
}

@Composable
private fun CycleLineChart(
  values: List<Int>,
  modifier: Modifier = Modifier,
) {
  val lineColor = HerRose
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
  Canvas(modifier = modifier) {
    val minV = (values.minOrNull() ?: 20) - 2
    val maxV = (values.maxOrNull() ?: 35) + 2
    val span = (maxV - minV).coerceAtLeast(4).toFloat()

    // Grid lines
    for (i in 0..2) {
      val y = size.height * (i / 2f)
      drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
    }

    if (values.size == 1) {
      val y = size.height * (1f - (values[0] - minV) / span)
      drawCircle(lineColor, radius = 6.dp.toPx(), center = Offset(size.width / 2f, y))
      return@Canvas
    }

    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
    val points = values.mapIndexed { idx, v ->
      val x = idx * stepX
      val y = size.height * (1f - (v - minV) / span)
      Offset(x, y)
    }

    val path = Path().apply {
      moveTo(points.first().x, points.first().y)
      for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val midX = (prev.x + curr.x) / 2f
        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
      }
    }
    drawPath(
      path = path,
      color = lineColor,
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )
    points.forEach { pt ->
      drawCircle(Color.White, radius = 6.dp.toPx(), center = pt)
      drawCircle(lineColor, radius = 4.dp.toPx(), center = pt)
    }
  }
}

private data class WellnessArticle(
  val title: String,
  val summary: String,
  val body: String,
  val icon: ImageVector,
)

@Composable
private fun WellnessExpandableCard(article: WellnessArticle) {
  var expanded by remember { mutableStateOf(false) }
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
      .clickable { expanded = !expanded },
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(article.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(article.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(article.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = null,
        )
      }
      AnimatedVisibility(visible = expanded) {
        Text(
          text = article.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 10.dp),
        )
      }
    }
  }
}

private fun buildWellnessArticles(language: AppLanguage): List<WellnessArticle> {
  return if (language == AppLanguage.BN) {
    listOf(
      WellnessArticle(
        "মাসিক স্বাস্থ্য সচেতনতা",
        "কখন চিকিৎসকের পরামর্শ নেবেন",
        "অস্বাভাবিক অতিরিক্ত রক্তপাত, তীব্র ব্যথা যা দৈনন্দিন কাজে বাধা দেয়, বা দীর্ঘদিন পিরিয়ড অনিয়মিত হলে গাইনোকলজিস্টের পরামর্শ নেওয়া উচিত।",
        Icons.Rounded.FavoriteBorder,
      ),
      WellnessArticle(
        "পুষ্টি ও আয়রন",
        "শক্তি ধরে রাখতে সুষম খাদ্য",
        "পিরিয়ডের সময় পালংশাক, ডাল, খেজুর, বাদাম এবং ভিটামিন সি সমৃদ্ধ ফল আয়রন শোষণে সাহায্য করে।",
        Icons.Rounded.Restaurant,
      ),
      WellnessArticle(
        "হাইড্রেশন ও পানি পান",
        "পেট ফাঁপা ও মাথাব্যথা কমান",
        "দৈনিক ৬–৮ গ্লাস পানি এবং আদা বা ক্যামোমাইল চা পেশির টান কমাতে সহায়ক হতে পারে।",
        Icons.Rounded.LocalDrink,
      ),
      WellnessArticle(
        "হালকা ব্যায়াম ও যোগাসন",
        "রক্তসঞ্চালন ও মুড ভালো রাখুন",
        "হালকা হাঁটা ও স্ট্রেচিং এন্ডোরফিন নিঃসরণ বাড়ায়, যা পিরিয়ডের অস্বস্তি ও ক্লান্তি কমায়।",
        Icons.Rounded.DirectionsRun,
      ),
      WellnessArticle(
        "ঘুম ও বিশ্রাম",
        "হরমোন ভারসাম্যের জন্য পর্যাপ্ত ঘুম",
        "প্রতিদিন নির্দিষ্ট সময়ে ৭–৮ ঘণ্টা ঘুমানোর চেষ্টা করুন এবং ঘুমের আগে স্ক্রিন টাইম কমান।",
        Icons.Rounded.Bedtime,
      ),
      WellnessArticle(
        "মানসিক প্রশান্তি ও সেলফ-কেয়ার",
        "স্ট্রেস কমানোর সহজ উপায়",
        "গভীর শ্বাস-প্রশ্বাস, ডায়েরি লেখা এবং নিজের জন্য কিছুটা নিরিবিলি সময় রাখা লুটিয়াল পর্বের চাপ কমায়।",
        Icons.Rounded.Psychology,
      ),
    )
  } else {
    listOf(
      WellnessArticle(
        "Menstrual Health Basics",
        "Knowing when to seek medical care",
        "Speak with a healthcare professional if you experience soaking through pads every hour, severe pain disrupting daily life, or sudden cycle changes.",
        Icons.Rounded.FavoriteBorder,
      ),
      WellnessArticle(
        "Cycle Nutrition",
        "Iron, magnesium & balanced meals",
        "Leafy greens, lentils, seeds, and vitamin-C rich fruits help replenish iron during menstruation while complex carbs stabilize energy.",
        Icons.Rounded.Restaurant,
      ),
      WellnessArticle(
        "Hydration Support",
        "Ease bloating and fatigue",
        "Aim for 6–8 glasses of water daily. Warm water or caffeine-free herbal teas can feel comforting during cramps.",
        Icons.Rounded.LocalDrink,
      ),
      WellnessArticle(
        "Gentle Movement",
        "Tailor exercise to your phase",
        "Restorative yoga and walking suit menstrual days; higher-intensity workouts often feel easier in the follicular phase.",
        Icons.Rounded.DirectionsRun,
      ),
      WellnessArticle(
        "Restorative Sleep",
        "Support hormonal balance",
        "Keep a consistent bedtime and aim for 7–8 hours of sleep, especially during the late luteal phase.",
        Icons.Rounded.Bedtime,
      ),
      WellnessArticle(
        "Mental Wellness & Self-Care",
        "Mindfulness & mood tracking",
        "Deep breathing, journaling, and tracking mood patterns help you notice how your cycle influences stress and rest.",
        Icons.Rounded.SelfImprovement,
      ),
    )
  }
}
