package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AidContribution
import com.example.data.model.FoundationLabels

data class MemberAidShare(
  val memberCode: String,
  val memberName: String,
  val totalAmountBdt: Long,
  val count: Int,
)

fun aggregateAidContributions(contributions: List<AidContribution>): List<MemberAidShare> {
  return contributions
    .groupBy { it.memberCode.ifBlank { it.memberName } }
    .map { (_, items) ->
      val first = items.first()
      MemberAidShare(
        memberCode = first.memberCode,
        memberName = first.memberName.ifBlank { first.memberCode },
        totalAmountBdt = items.sumOf { it.amountBdt },
        count = items.size,
      )
    }
    .sortedByDescending { it.totalAmountBdt }
}

val ChartJewelPalette: List<Color> = listOf(
  Color(0xFF0EA58C), // Vibrant Emerald Teal
  Color(0xFF4F46E5), // Royal Indigo
  Color(0xFFF59E0B), // Warm Amber Gold
  Color(0xFFE11D48), // Coral Rose
  Color(0xFF0284C7), // Ocean Sky Blue
  Color(0xFF9333EA), // Vivid Violet
  Color(0xFFEA580C), // Sunset Tangerine
  Color(0xFF16A34A), // Fresh Leaf Green
)

@Composable
fun MemberAidContributionChartCard(
  title: String,
  subtitle: String,
  badgeText: String,
  headerGradient: List<Color>,
  accentColor: Color,
  contributions: List<AidContribution>,
  modifier: Modifier = Modifier,
  maxItems: Int = 10,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  testTag: String = "aid_contribution_chart",
) {
  val shares = remember(contributions) { aggregateAidContributions(contributions) }
  val grandTotal = remember(shares) { shares.sumOf { it.totalAmountBdt } }
  val displayedShares = remember(shares, maxItems) { shares.take(maxItems) }

  Card(
    modifier = modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Vibrant Gradient Header
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(headerGradient))
            .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.PieChart,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.22f),
          ) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (shares.isEmpty() || grandTotal <= 0L) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "এই বিভাগে এখনো কোনো সদস্যের সহায়তা রেকর্ড করা হয়নি।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          // Colorful Donut Ring Chart centered with total BDT
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier.size(144.dp),
              contentAlignment = Alignment.Center,
            ) {
              Canvas(modifier = Modifier.size(136.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f
                val gapDegrees = if (displayedShares.size > 1) 3.5f else 0f

                displayedShares.forEachIndexed { index, item ->
                  val sweep = (item.totalAmountBdt.toFloat() / grandTotal.toFloat()) * 360f
                  val color = ChartJewelPalette[index % ChartJewelPalette.size]
                  drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - gapDegrees).coerceAtLeast(2f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                  )
                  startAngle += sweep
                }
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "${shares.size} জন সদস্য",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = FoundationLabels.formatBdt(grandTotal),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                  maxLines = 1,
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          // Clean Member-wise Contribution Legend (No horizontal bars, no percentages)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            displayedShares.forEachIndexed { index, share ->
              val itemColor = ChartJewelPalette[index % ChartJewelPalette.size]
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = itemColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier = Modifier.size(10.dp).clip(CircleShape).background(itemColor)
                    )
                    if (share.memberCode.isNotBlank()) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = itemColor.copy(alpha = 0.16f),
                      ) {
                        Text(
                          text = share.memberCode,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = itemColor,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Text(
                      text = share.memberName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = FoundationLabels.formatBdt(share.totalAmountBdt),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = itemColor,
                  )
                }
              }
            }
          }
        }

        if (actionLabel != null && onAction != null) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onAction) {
              Text(text = actionLabel, color = accentColor, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
