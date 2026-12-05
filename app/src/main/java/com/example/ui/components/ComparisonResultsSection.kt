package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.OfferCalculator.formatQuintals
import com.example.domain.calculator.OfferCalculator.formatRupees
import com.example.domain.model.CalculatedOffer
import com.example.domain.model.ComparisonResult
import com.example.ui.strings.UiStrings
import com.example.ui.theme.WinnerBorder
import com.example.ui.theme.WinnerSurface
import com.example.ui.theme.WinnerText

@Composable
fun ComparisonResultsSection(
    comparison: ComparisonResult,
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Balance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = strings.step3Heading,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }

        val validOffers = comparison.offers.filter { it.isValid }
        if (validOffers.size < 2) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comparison_empty_card"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.needTwoOffersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.needTwoOffersHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return
        }

        // Highest Net Earning Banner
        val bestOffer = validOffers.find { it.id == comparison.bestOfferId }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("comparison_winner_card"),
            colors = CardDefaults.cardColors(containerColor = WinnerSurface),
            border = BorderStroke(1.5.dp, WinnerBorder),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = WinnerBorder,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = if (comparison.hasTie) {
                            strings.tieHeadline
                        } else {
                            "${strings.bestOfferHeadlinePrefix} ${bestOffer?.buyerLabel.orEmpty()}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WinnerText,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val topNet = validOffers.maxOf { it.netEarnings }
                val cropSuffix = if (comparison.cropName.isNotBlank()) " ${comparison.cropName}" else ""
                Text(
                    text = "${formatRupees(topNet)}  (${formatQuintals(comparison.quantityQuintals)} ${strings.quantityUnit}$cropSuffix)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = WinnerText,
                )

                if (!comparison.hasTie && comparison.advantageAmount > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.extraEarningsFormat(formatRupees(comparison.advantageAmount)),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = WinnerBorder,
                    )
                }
            }
        }

        val maxGrossOrNet = validOffers
            .maxOf { maxOf(it.grossValue, it.netEarnings, 1.0) }
            .coerceAtLeast(1.0)

        // Detailed breakdown cards sorted by Net Earnings descending
        val sortedOffers = validOffers.sortedByDescending { it.netEarnings }
        sortedOffers.forEach { offer ->
            val isWinner = !comparison.hasTie && offer.id == comparison.bestOfferId
            val isTiedTop = comparison.hasTie && offer.netEarnings == sortedOffers.first().netEarnings
            OfferBreakdownCard(
                offer = offer,
                isHighest = isWinner,
                isTiedTop = isTiedTop,
                maxScale = maxGrossOrNet,
                strings = strings,
            )
        }

        // Neutrality & No-Verification Disclaimer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trust_disclaimer_banner"),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.trustDisclaimer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun OfferBreakdownCard(
    offer: CalculatedOffer,
    isHighest: Boolean,
    isTiedTop: Boolean,
    maxScale: Double,
    strings: UiStrings,
) {
    val borderColor = if (isHighest || isTiedTop) WinnerBorder else MaterialTheme.colorScheme.outline
    val containerColor = if (isHighest || isTiedTop) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("breakdown_card_${offer.id}"),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isHighest || isTiedTop) 1.5.dp else 1.dp, borderColor),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = offer.buyerLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if (isHighest || isTiedTop) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WinnerBorder)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (isHighest) strings.highestNetBadge else strings.tieBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Visual Net vs Gross Bar
            val netRatio by animateFloatAsState(
                targetValue = (offer.netEarnings / maxScale).toFloat().coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 220),
                label = "netBar",
            )
            val barColor = if (isHighest || isTiedTop) WinnerBorder else MaterialTheme.colorScheme.secondary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
            ) {
                drawRoundRect(
                    color = trackColor,
                    size = size,
                    cornerRadius = CornerRadius(12f, 12f),
                )
                if (netRatio > 0f) {
                    drawRoundRect(
                        color = barColor,
                        size = Size(width = size.width * netRatio, height = size.height),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            BreakdownRow(
                label = strings.grossValueLabel,
                value = formatRupees(offer.grossValue),
                valueColor = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            BreakdownRow(
                label = "${strings.deductionsLabel} (${strings.transportShort} ${formatRupees(offer.transportCost)} + ${strings.commissionShort} ${formatRupees(offer.commission)})",
                value = "- ${formatRupees(offer.totalDeductions)}",
                valueColor = MaterialTheme.colorScheme.error,
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outline,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.netEarningsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formatRupees(offer.netEarnings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (offer.netEarnings < 0) MaterialTheme.colorScheme.error else WinnerBorder,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            BreakdownRow(
                label = strings.effectiveRateLabel,
                value = "${formatRupees(offer.effectiveNetPerQuintal)} ${strings.perQuintalSuffix}",
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}
