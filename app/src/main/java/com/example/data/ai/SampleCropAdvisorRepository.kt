package com.example.data.ai

import com.example.domain.calculator.OfferCalculator.formatQuintals
import com.example.domain.calculator.OfferCalculator.formatRupees
import com.example.domain.model.AdvisorExplanation
import com.example.domain.model.AdvisorQuestion
import com.example.domain.model.AppLanguage
import com.example.domain.model.CalculatedOffer
import com.example.domain.model.ComparisonResult

/**
 * Sample / demonstration fallback used when Firebase AI Logic is not enabled.
 * Strictly grounded ONLY in the farmer's supplied inputs and deterministic calculator results —
 * never invents live mandi prices, government schemes, MSP rates, or external market facts.
 */
class SampleCropAdvisorRepository : CropAdvisorRepository {

    override val isSamplePlaceholderMode: Boolean = true

    override suspend fun explainComparison(
        comparison: ComparisonResult,
        language: AppLanguage,
    ): AdvisorExplanation {
        val validOffers = comparison.offers.filter { it.isValid }
        val sorted = validOffers.sortedByDescending { it.netEarnings }
        val qtyText = formatQuintals(comparison.quantityQuintals)
        val cropName = comparison.cropName.ifBlank {
            if (language == AppLanguage.HINDI) "फसल" else "crop"
        }

        return if (language == AppLanguage.HINDI) {
            buildHindiSampleExplanation(cropName, qtyText, comparison, sorted)
        } else {
            buildEnglishSampleExplanation(cropName, qtyText, comparison, sorted)
        }
    }

    private fun buildHindiSampleExplanation(
        cropName: String,
        qtyText: String,
        comparison: ComparisonResult,
        sorted: List<CalculatedOffer>,
    ): AdvisorExplanation {
        val top = sorted.first()
        val second = sorted.getOrNull(1)

        val summary = if (comparison.hasTie && second != null) {
            "आपकी $qtyText क्विंटल $cropName की फसल के लिए \"${top.buyerLabel}\" और \"${second.buyerLabel}\" दोनों से बराबर शुद्ध कमाई (${formatRupees(top.netEarnings)}) मिल रही है।"
        } else if (second != null) {
            "आपके भरे गए नंबरों के अनुसार, $qtyText क्विंटल $cropName बेचने पर \"${top.buyerLabel}\" से सबसे ज़्यादा ${formatRupees(top.netEarnings)} शुद्ध कमाई हो रही है — यह \"${second.buyerLabel}\" से ${formatRupees(comparison.advantageAmount)} ज़्यादा है।"
        } else {
            "\"${top.buyerLabel}\" से कुल ${formatRupees(top.grossValue)} में से खर्च घटाकर ${formatRupees(top.netEarnings)} शुद्ध कमाई निकल रही है।"
        }

        val detailBuilder = StringBuilder()
        if (second != null) {
            detailBuilder.append(
                "\"${top.buyerLabel}\" में भाव ${formatRupees(top.pricePerQuintal)}/क्विंटल है, कुल कीमत ${formatRupees(top.grossValue)} बनती है, और भाड़ा व कमीशन (${formatRupees(top.totalDeductions)}) घटाने के बाद असल भाव ${formatRupees(top.effectiveNetPerQuintal)}/क्विंटल पड़ता है।"
            )
            if (top.pricePerQuintal < second.pricePerQuintal && !comparison.hasTie) {
                detailBuilder.append(
                    " ध्यान दें: \"${second.buyerLabel}\" का भाव ज़्यादा (${formatRupees(second.pricePerQuintal)}/क्विंटल) है, लेकिन वहाँ भाड़ा व कमीशन (${formatRupees(second.totalDeductions)}) ज़्यादा होने से हाथ में कम पैसे बच रहे हैं।"
                )
            } else if (top.totalDeductions > second.totalDeductions && !comparison.hasTie) {
                detailBuilder.append(
                    " हालांकि \"${top.buyerLabel}\" में भाड़ा व कमीशन (${formatRupees(top.totalDeductions)}) ज़्यादा है, फिर भी ऊँचे भाव की वजह से आपकी शुद्ध कमाई ज़्यादा है।"
                )
            }
        }
        if (top.netEarnings <= 0.0) {
            detailBuilder.append(" चेतावनी: खर्च घटाने के बाद शुद्ध कमाई शून्य या नुकसान में है, इसलिए बेचने से पहले खर्च की दोबारा जाँच करें।")
        }

        val questions = buildList {
            add(
                AdvisorQuestion(
                    id = "q_payment",
                    text = "पैसे कब और कैसे मिलेंगे — तुरंत नकद/UPI/बैंक खाते में, या कुछ दिन बाद?",
                )
            )
            add(
                AdvisorQuestion(
                    id = "q_weight",
                    text = "तौल इलेक्ट्रॉनिक काँटे पर होगी या पुराने बाट से, और क्या बोरी का वज़न अलग से काटा जाएगा?",
                )
            )
            add(
                AdvisorQuestion(
                    id = "q_moisture",
                    text = "क्या नमी, दाना या कचरे के नाम पर तय भाव (${formatRupees(top.pricePerQuintal)}/क्विंटल) से कोई अलग से कटौती होगी?",
                )
            )
            if (sorted.any { it.transportCost > 0.0 }) {
                add(
                    AdvisorQuestion(
                        id = "q_loading",
                        text = "तय भाड़े के अलावा पल्लेदारी, उतराई या बोरी सिलाई का खर्च कौन देगा?",
                    )
                )
            }
            if (sorted.any { it.commission > 0.0 }) {
                add(
                    AdvisorQuestion(
                        id = "q_receipt",
                        text = "क्या आढ़त/कमीशन और कुल वज़न की पक्की पर्ची (बिल) तुरंत मिलेगी?",
                    )
                )
            }
        }

        return AdvisorExplanation(
            summaryText = summary,
            comparisonDetail = detailBuilder.toString().trim(),
            questions = questions,
            groundingNote = "नमूना डेमो सलाह: यह जानकारी केवल आपके भरे गए भाव, क्विंटल, भाड़ा और कमीशन पर आधारित है। इसमें कोई बाहरी मंडी भाव या सरकारी योजना नहीं जोड़ी गई है।",
        )
    }

    private fun buildEnglishSampleExplanation(
        cropName: String,
        qtyText: String,
        comparison: ComparisonResult,
        sorted: List<CalculatedOffer>,
    ): AdvisorExplanation {
        val top = sorted.first()
        val second = sorted.getOrNull(1)

        val summary = if (comparison.hasTie && second != null) {
            "For your $qtyText quintals of $cropName, both \"${top.buyerLabel}\" and \"${second.buyerLabel}\" give the exact same net earning of ${formatRupees(top.netEarnings)}."
        } else if (second != null) {
            "Based on the numbers you entered, selling $qtyText quintals of $cropName to \"${top.buyerLabel}\" gives the highest net earning of ${formatRupees(top.netEarnings)} — which is ${formatRupees(comparison.advantageAmount)} more than \"${second.buyerLabel}\"."
        } else {
            "\"${top.buyerLabel}\" gives ${formatRupees(top.netEarnings)} net earnings from ${formatRupees(top.grossValue)} gross."
        }

        val detailBuilder = StringBuilder()
        if (second != null) {
            detailBuilder.append(
                "At \"${top.buyerLabel}\", the rate is ${formatRupees(top.pricePerQuintal)}/quintal (gross ${formatRupees(top.grossValue)}). After subtracting ${formatRupees(top.totalDeductions)} in transport and commission, your effective net rate is ${formatRupees(top.effectiveNetPerQuintal)}/quintal."
            )
            if (top.pricePerQuintal < second.pricePerQuintal && !comparison.hasTie) {
                detailBuilder.append(
                    " Note: \"${second.buyerLabel}\" offered a higher headline rate (${formatRupees(second.pricePerQuintal)}/quintal), but higher deductions (${formatRupees(second.totalDeductions)}) reduce your take-home cash."
                )
            } else if (top.totalDeductions > second.totalDeductions && !comparison.hasTie) {
                detailBuilder.append(
                    " Even though \"${top.buyerLabel}\" has higher transport and commission (${formatRupees(top.totalDeductions)}), the higher rate still leaves you with more net cash."
                )
            }
        }
        if (top.netEarnings <= 0.0) {
            detailBuilder.append(" Warning: Net earnings are zero or negative after expenses. Double-check your transport and commission numbers before selling.")
        }

        val questions = buildList {
            add(
                AdvisorQuestion(
                    id = "q_payment",
                    text = "When and how will payment be made — immediate cash, UPI, or bank transfer, or after a delay?",
                )
            )
            add(
                AdvisorQuestion(
                    id = "q_weight",
                    text = "Will weighing be done on a digital scale, and is sack weight deducted separately?",
                )
            )
            add(
                AdvisorQuestion(
                    id = "q_moisture",
                    text = "Will there be any extra quality or moisture cut below the quoted rate of ${formatRupees(top.pricePerQuintal)}/quintal?",
                )
            )
            if (sorted.any { it.transportCost > 0.0 }) {
                add(
                    AdvisorQuestion(
                        id = "q_loading",
                        text = "Apart from transport cost, who pays for loading, unloading (paldari), and bag stitching?",
                    )
                )
            }
            if (sorted.any { it.commission > 0.0 }) {
                add(
                    AdvisorQuestion(
                        id = "q_receipt",
                        text = "Will I get a written receipt (parchi) clearly showing total weight and all commission deductions?",
                    )
                )
            }
        }

        return AdvisorExplanation(
            summaryText = summary,
            comparisonDetail = detailBuilder.toString().trim(),
            questions = questions,
            groundingNote = "Sample Demo Guide: Based strictly on the crop quantity, buyer rates, transport, and commission you entered. No live mandi prices or external schemes are assumed.",
        )
    }
}
