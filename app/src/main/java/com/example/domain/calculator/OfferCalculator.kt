package com.example.domain.calculator

import com.example.domain.model.BuyerOfferInput
import com.example.domain.model.CalculatedOffer
import com.example.domain.model.ComparisonResult
import kotlin.math.abs
import kotlin.math.roundToLong

object OfferCalculator {

    /**
     * Parses a user-entered non-negative decimal string safely.
     * Blank input defaults to 0.0 when [defaultZeroIfBlank] is true, or null otherwise.
     */
    fun parseNonNegativeDouble(raw: String, defaultZeroIfBlank: Boolean): Double? {
        val trimmed = raw.trim().replace(",", "")
        if (trimmed.isEmpty()) {
            return if (defaultZeroIfBlank) 0.0 else null
        }
        val parsed = trimmed.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < 0.0) return null
        return parsed
    }

    /**
     * Deterministic calculation for a single buyer offer:
     * gross = quantity * pricePerQuintal
     * net = gross - transportCost - commission
     */
    fun calculateOffer(
        input: BuyerOfferInput,
        quantityQuintals: Double,
        fallbackLabel: String,
    ): CalculatedOffer {
        val price = parseNonNegativeDouble(input.pricePerQuintalText, defaultZeroIfBlank = false)
        val transport = parseNonNegativeDouble(input.transportCostText, defaultZeroIfBlank = true) ?: 0.0
        val commission = parseNonNegativeDouble(input.commissionText, defaultZeroIfBlank = true) ?: 0.0

        val isValid = quantityQuintals > 0.0 && price != null && price > 0.0
        val safePrice = price ?: 0.0
        val gross = if (isValid) quantityQuintals * safePrice else 0.0
        val totalDeductions = if (isValid) transport + commission else 0.0
        val net = if (isValid) gross - totalDeductions else 0.0
        val effectiveNetPerQuintal = if (isValid && quantityQuintals > 0.0) net / quantityQuintals else 0.0

        return CalculatedOffer(
            id = input.id,
            buyerLabel = input.buyerLabel.trim().ifEmpty { fallbackLabel },
            pricePerQuintal = safePrice,
            transportCost = transport,
            commission = commission,
            grossValue = gross,
            totalDeductions = totalDeductions,
            netEarnings = net,
            effectiveNetPerQuintal = effectiveNetPerQuintal,
            isValid = isValid,
        )
    }

    /**
     * Compares all entered buyer offers deterministically and identifies the highest net earning offer.
     */
    fun compareOffers(
        cropName: String,
        quantityQuintals: Double,
        inputs: List<BuyerOfferInput>,
        fallbackLabelPrefix: String,
    ): ComparisonResult {
        val calculated = inputs.mapIndexed { index, input ->
            calculateOffer(
                input = input,
                quantityQuintals = quantityQuintals,
                fallbackLabel = "$fallbackLabelPrefix ${index + 1}",
            )
        }

        val validOffers = calculated.filter { it.isValid }
        if (validOffers.size < 2) {
            return ComparisonResult(
                cropName = cropName,
                quantityQuintals = quantityQuintals,
                offers = calculated,
                validOffersCount = validOffers.size,
                bestOfferId = validOffers.firstOrNull()?.id,
                secondBestOfferId = null,
                advantageAmount = 0.0,
                hasTie = false,
            )
        }

        val sortedByNet = validOffers.sortedByDescending { it.netEarnings }
        val top = sortedByNet[0]
        val second = sortedByNet[1]
        val diff = top.netEarnings - second.netEarnings
        val isTie = abs(diff) < 0.01

        return ComparisonResult(
            cropName = cropName,
            quantityQuintals = quantityQuintals,
            offers = calculated,
            validOffersCount = validOffers.size,
            bestOfferId = if (isTie) null else top.id,
            secondBestOfferId = if (isTie) null else second.id,
            advantageAmount = if (isTie) 0.0 else diff,
            hasTie = isTie,
        )
    }

    /**
     * Formats numbers in Indian numbering style (e.g. ₹1,25,400) for clear rural readability.
     */
    fun formatRupees(amount: Double): String {
        val isNegative = amount < -0.005
        val absVal = abs(amount)
        val roundedTwoDecimals = (absVal * 100.0).roundToLong()
        val wholePart = roundedTwoDecimals / 100L
        val paisePart = (roundedTwoDecimals % 100L).toInt()

        val formattedWhole = formatIndianInteger(wholePart)
        val prefix = if (isNegative) "-₹" else "₹"
        return if (paisePart == 0) {
            "$prefix$formattedWhole"
        } else {
            val paiseStr = paisePart.toString().padStart(2, '0')
            "$prefix$formattedWhole.$paiseStr"
        }
    }

    fun formatQuintals(quantity: Double): String {
        val roundedTwo = (quantity * 100.0).roundToLong()
        return if (roundedTwo % 100L == 0L) {
            (roundedTwo / 100L).toString()
        } else {
            val whole = roundedTwo / 100L
            val dec = (roundedTwo % 100L).toString().padStart(2, '0').trimEnd('0')
            "$whole.$dec"
        }
    }

    private fun formatIndianInteger(number: Long): String {
        val digits = number.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val groupedRemaining = remaining.reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        return "$groupedRemaining,$lastThree"
    }
}
