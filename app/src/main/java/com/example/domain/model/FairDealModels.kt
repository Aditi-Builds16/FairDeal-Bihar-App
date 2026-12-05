package com.example.domain.model

enum class AppLanguage {
    HINDI,
    ENGLISH,
}

enum class FairDealStep {
    HOME,
    CROP_SELECTION,
    QUANTITY,
    BUYER_DETAILS,
    RESULTS,
}

data class CropOption(
    val id: String,
    val nameHi: String,
    val nameEn: String,
) {
    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.HINDI) nameHi else nameEn
}

object BiharCrops {
    const val OTHER_CROP_ID = "other"

    val defaultCrops: List<CropOption> = listOf(
        CropOption(id = "paddy", nameHi = "धान", nameEn = "Paddy (Rice)"),
        CropOption(id = "wheat", nameHi = "गेहूँ", nameEn = "Wheat"),
        CropOption(id = "maize", nameHi = "मक्का", nameEn = "Maize (Corn)"),
        CropOption(id = "lentil", nameHi = "मसूर", nameEn = "Lentil (Masoor)"),
        CropOption(id = "mustard", nameHi = "सरसों", nameEn = "Mustard"),
        CropOption(id = "chickpea", nameHi = "चना", nameEn = "Chickpea (Chana)"),
        CropOption(id = "pigeon_pea", nameHi = "अरहर / तूर", nameEn = "Pigeon Pea (Arhar)"),
        CropOption(id = "potato", nameHi = "आलू", nameEn = "Potato"),
        CropOption(id = OTHER_CROP_ID, nameHi = "अन्य फसल", nameEn = "Other Crop"),
    )
}

data class BuyerOfferInput(
    val id: Int,
    val buyerLabel: String,
    val pricePerQuintalText: String = "",
    val transportCostText: String = "",
    val commissionText: String = "",
)

data class CalculatedOffer(
    val id: Int,
    val buyerLabel: String,
    val pricePerQuintal: Double,
    val transportCost: Double,
    val commission: Double,
    val grossValue: Double,
    val totalDeductions: Double,
    val netEarnings: Double,
    val effectiveNetPerQuintal: Double,
    val isValid: Boolean,
)

data class ComparisonResult(
    val cropName: String,
    val quantityQuintals: Double,
    val offers: List<CalculatedOffer>,
    val validOffersCount: Int,
    val bestOfferId: Int?,
    val secondBestOfferId: Int?,
    val advantageAmount: Double,
    val hasTie: Boolean,
)

data class AdvisorQuestion(
    val id: String,
    val text: String,
)

data class AdvisorExplanation(
    val summaryText: String,
    val comparisonDetail: String,
    val questions: List<AdvisorQuestion>,
    val groundingNote: String,
)

sealed interface AdvisorUiState {
    data object Idle : AdvisorUiState
    data object Loading : AdvisorUiState
    data class Success(
        val explanation: AdvisorExplanation,
        val isSamplePlaceholder: Boolean,
    ) : AdvisorUiState
    data class Error(val message: String) : AdvisorUiState
}
