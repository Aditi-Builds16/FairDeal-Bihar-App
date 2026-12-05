package com.example.domain.calculator

import com.example.domain.model.BuyerOfferInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfferCalculatorTest {

    @Test
    fun calculateOffer_computesGrossAndNetDeterministically() {
        val offer = BuyerOfferInput(
            id = 1,
            buyerLabel = "Mandi Trader",
            pricePerQuintalText = "2260",
            transportCostText = "1200",
            commissionText = "650",
        )

        val result = OfferCalculator.calculateOffer(
            input = offer,
            quantityQuintals = 25.0,
            fallbackLabel = "Buyer 1",
        )

        assertTrue(result.isValid)
        assertEquals(56500.0, result.grossValue, 0.001)
        assertEquals(1850.0, result.totalDeductions, 0.001)
        assertEquals(54650.0, result.netEarnings, 0.001)
        assertEquals(2186.0, result.effectiveNetPerQuintal, 0.001)
    }

    @Test
    fun compareOffers_identifiesHighestNetEvenWhenRateIsLower() {
        val offers = listOf(
            BuyerOfferInput(
                id = 1,
                buyerLabel = "Village Buyer",
                pricePerQuintalText = "2180",
                transportCostText = "200",
                commissionText = "0",
            ),
            BuyerOfferInput(
                id = 2,
                buyerLabel = "Far Mandi",
                pricePerQuintalText = "2250",
                transportCostText = "2500",
                commissionText = "700",
            ),
        )

        val comparison = OfferCalculator.compareOffers(
            cropName = "धान",
            quantityQuintals = 20.0,
            inputs = offers,
            fallbackLabelPrefix = "खरीदार",
        )

        // Offer 1: 20*2180 - 200 = 43400
        // Offer 2: 20*2250 - 3200 = 41800
        assertEquals(2, comparison.validOffersCount)
        assertEquals(1, comparison.bestOfferId)
        assertEquals(2, comparison.secondBestOfferId)
        assertEquals(1600.0, comparison.advantageAmount, 0.001)
        assertFalse(comparison.hasTie)
    }

    @Test
    fun compareOffers_handlesExactTieCorrectly() {
        val offers = listOf(
            BuyerOfferInput(id = 1, buyerLabel = "A", pricePerQuintalText = "2000", transportCostText = "500"),
            BuyerOfferInput(id = 2, buyerLabel = "B", pricePerQuintalText = "2050", transportCostText = "1000"),
        )

        val comparison = OfferCalculator.compareOffers(
            cropName = "गेहूँ",
            quantityQuintals = 10.0,
            inputs = offers,
            fallbackLabelPrefix = "खरीदार",
        )

        assertTrue(comparison.hasTie)
        assertNull(comparison.bestOfferId)
        assertEquals(0.0, comparison.advantageAmount, 0.001)
    }

    @Test
    fun formatRupees_formatsIndianNumberingSystem() {
        assertEquals("₹54,650", OfferCalculator.formatRupees(54650.0))
        assertEquals("₹1,25,400", OfferCalculator.formatRupees(125400.0))
        assertEquals("-₹500", OfferCalculator.formatRupees(-500.0))
        assertEquals("₹2,150.50", OfferCalculator.formatRupees(2150.5))
    }
}
