package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CropAdvisorRepository
import com.example.data.ai.SampleCropAdvisorRepository
import com.example.domain.calculator.OfferCalculator
import com.example.domain.model.AdvisorUiState
import com.example.domain.model.AppLanguage
import com.example.domain.model.BiharCrops
import com.example.domain.model.BuyerOfferInput
import com.example.domain.model.ComparisonResult
import com.example.domain.model.FairDealStep
import com.example.ui.strings.AppStringsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FairDealUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val currentStep: FairDealStep = FairDealStep.HOME,
    val selectedCropId: String? = null,
    val customCropName: String = "",
    val quantityText: String = "",
    val offers: List<BuyerOfferInput> = emptyList(),
    val nextOfferId: Int = 3,
    val isSampleDemoData: Boolean = false,
    val showResetConfirmation: Boolean = false,
    val comparison: ComparisonResult = ComparisonResult(
        cropName = "",
        quantityQuintals = 0.0,
        offers = emptyList(),
        validOffersCount = 0,
        bestOfferId = null,
        secondBestOfferId = null,
        advantageAmount = 0.0,
        hasTie = false,
    ),
    val advisorState: AdvisorUiState = AdvisorUiState.Idle,
    val checkedQuestionIds: Set<String> = emptySet(),
) {
    val hasAnyEnteredData: Boolean
        get() = selectedCropId != null ||
            customCropName.isNotBlank() ||
            quantityText.isNotBlank() ||
            offers.size > 2 ||
            offers.any {
                it.buyerLabel.isNotBlank() ||
                    it.pricePerQuintalText.isNotBlank() ||
                    it.transportCostText.isNotBlank() ||
                    it.commissionText.isNotBlank()
            }

    val canAdvanceFromCrop: Boolean
        get() = selectedCropId != null &&
            (selectedCropId != BiharCrops.OTHER_CROP_ID || customCropName.isNotBlank())

    val canAdvanceFromQuantity: Boolean
        get() = comparison.quantityQuintals > 0.0

    val canAdvanceFromBuyers: Boolean
        get() = comparison.validOffersCount >= 2
}

class FairDealViewModel(
    private val advisorRepository: CropAdvisorRepository = SampleCropAdvisorRepository(),
) : ViewModel() {

    private var advisorJob: Job? = null
    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<FairDealUiState> = _uiState.asStateFlow()

    private fun createInitialState(language: AppLanguage = AppLanguage.HINDI): FairDealUiState {
        val initialOffers = listOf(
            BuyerOfferInput(id = 1, buyerLabel = ""),
            BuyerOfferInput(id = 2, buyerLabel = ""),
        )
        return recalculate(
            FairDealUiState(
                language = language,
                currentStep = FairDealStep.HOME,
                selectedCropId = null,
                customCropName = "",
                quantityText = "",
                offers = initialOffers,
                nextOfferId = 3,
                isSampleDemoData = false,
                showResetConfirmation = false,
                advisorState = AdvisorUiState.Idle,
                checkedQuestionIds = emptySet(),
            )
        )
    }

    fun toggleLanguage() {
        val current = _uiState.value
        val newLang = if (current.language == AppLanguage.HINDI) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.HINDI
        }

        val updatedOffers = current.offers.map { offer ->
            val updatedLabel = when {
                current.isSampleDemoData && offer.id == 1 ->
                    if (newLang == AppLanguage.HINDI) "गाँव का व्यापारी (नमूना)" else "Village Trader (Sample)"
                current.isSampleDemoData && offer.id == 2 ->
                    if (newLang == AppLanguage.HINDI) "नज़दीकी मंडी (नमूना)" else "Nearby Mandi (Sample)"
                else -> offer.buyerLabel
            }
            offer.copy(buyerLabel = updatedLabel)
        }

        val wasShowingAdvisor = current.advisorState is AdvisorUiState.Success
        val nextState = recalculate(
            current.copy(
                language = newLang,
                offers = updatedOffers,
                advisorState = if (wasShowingAdvisor) current.advisorState else AdvisorUiState.Idle,
            )
        )
        _uiState.value = nextState
        if (wasShowingAdvisor && nextState.comparison.validOffersCount >= 2) {
            requestExplanation()
        }
    }

    fun selectCrop(cropId: String) {
        advisorJob?.cancel()
        _uiState.update { state ->
            recalculate(
                state.copy(
                    selectedCropId = cropId,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateCustomCropName(name: String) {
        advisorJob?.cancel()
        _uiState.update { state ->
            recalculate(
                state.copy(
                    customCropName = name,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateQuantity(raw: String) {
        val sanitized = sanitizeDecimalInput(raw) ?: return
        advisorJob?.cancel()
        _uiState.update { state ->
            recalculate(
                state.copy(
                    quantityText = sanitized,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun adjustQuantity(delta: Double) {
        advisorJob?.cancel()
        _uiState.update { state ->
            val currentQty = OfferCalculator.parseNonNegativeDouble(
                state.quantityText,
                defaultZeroIfBlank = true,
            ) ?: 0.0
            val updatedQty = (currentQty + delta).coerceAtLeast(0.0)
            val text = if (updatedQty == 0.0) "" else OfferCalculator.formatQuintals(updatedQty)
            recalculate(
                state.copy(
                    quantityText = text,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateOfferLabel(offerId: Int, label: String) {
        advisorJob?.cancel()
        _uiState.update { state ->
            val updated = state.offers.map {
                if (it.id == offerId) it.copy(buyerLabel = label) else it
            }
            recalculate(
                state.copy(
                    offers = updated,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateOfferPrice(offerId: Int, raw: String) {
        val sanitized = sanitizeDecimalInput(raw) ?: return
        advisorJob?.cancel()
        _uiState.update { state ->
            val updated = state.offers.map {
                if (it.id == offerId) it.copy(pricePerQuintalText = sanitized) else it
            }
            recalculate(
                state.copy(
                    offers = updated,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateOfferTransport(offerId: Int, raw: String) {
        val sanitized = sanitizeDecimalInput(raw) ?: return
        advisorJob?.cancel()
        _uiState.update { state ->
            val updated = state.offers.map {
                if (it.id == offerId) it.copy(transportCostText = sanitized) else it
            }
            recalculate(
                state.copy(
                    offers = updated,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun updateOfferCommission(offerId: Int, raw: String) {
        val sanitized = sanitizeDecimalInput(raw) ?: return
        advisorJob?.cancel()
        _uiState.update { state ->
            val updated = state.offers.map {
                if (it.id == offerId) it.copy(commissionText = sanitized) else it
            }
            recalculate(
                state.copy(
                    offers = updated,
                    isSampleDemoData = false,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun addOffer() {
        advisorJob?.cancel()
        _uiState.update { state ->
            if (state.offers.size >= 5) return@update state
            val newId = state.nextOfferId
            val newOffer = BuyerOfferInput(
                id = newId,
                buyerLabel = "",
            )
            recalculate(
                state.copy(
                    offers = state.offers + newOffer,
                    nextOfferId = newId + 1,
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun removeOffer(offerId: Int) {
        advisorJob?.cancel()
        _uiState.update { state ->
            if (state.offers.size <= 2) return@update state
            recalculate(
                state.copy(
                    offers = state.offers.filterNot { it.id == offerId },
                    advisorState = AdvisorUiState.Idle,
                )
            )
        }
    }

    fun goNext() {
        _uiState.update { state ->
            val next = when (state.currentStep) {
                FairDealStep.HOME -> FairDealStep.CROP_SELECTION
                FairDealStep.CROP_SELECTION ->
                    if (state.canAdvanceFromCrop) FairDealStep.QUANTITY else FairDealStep.CROP_SELECTION
                FairDealStep.QUANTITY ->
                    if (state.canAdvanceFromQuantity) FairDealStep.BUYER_DETAILS else FairDealStep.QUANTITY
                FairDealStep.BUYER_DETAILS ->
                    if (state.canAdvanceFromBuyers) FairDealStep.RESULTS else FairDealStep.BUYER_DETAILS
                FairDealStep.RESULTS -> FairDealStep.RESULTS
            }
            state.copy(currentStep = next)
        }
    }

    fun goBack() {
        _uiState.update { state ->
            val previous = when (state.currentStep) {
                FairDealStep.HOME -> FairDealStep.HOME
                FairDealStep.CROP_SELECTION -> FairDealStep.HOME
                FairDealStep.QUANTITY -> FairDealStep.CROP_SELECTION
                FairDealStep.BUYER_DETAILS -> FairDealStep.QUANTITY
                FairDealStep.RESULTS -> FairDealStep.BUYER_DETAILS
            }
            state.copy(currentStep = previous)
        }
    }

    fun loadSampleDemo() {
        advisorJob?.cancel()
        _uiState.update { state ->
            val isHindi = state.language == AppLanguage.HINDI
            val sampleOffers = listOf(
                BuyerOfferInput(
                    id = 1,
                    buyerLabel = if (isHindi) "गाँव का व्यापारी (नमूना)" else "Village Trader (Sample)",
                    pricePerQuintalText = "2150",
                    transportCostText = "400",
                    commissionText = "0",
                ),
                BuyerOfferInput(
                    id = 2,
                    buyerLabel = if (isHindi) "नज़दीकी मंडी (नमूना)" else "Nearby Mandi (Sample)",
                    pricePerQuintalText = "2260",
                    transportCostText = "1200",
                    commissionText = "650",
                ),
            )
            recalculate(
                state.copy(
                    currentStep = FairDealStep.RESULTS,
                    selectedCropId = "paddy",
                    customCropName = "",
                    quantityText = "25",
                    offers = sampleOffers,
                    nextOfferId = 3,
                    isSampleDemoData = true,
                    showResetConfirmation = false,
                    advisorState = AdvisorUiState.Idle,
                    checkedQuestionIds = emptySet(),
                )
            )
        }
    }

    fun requestResetConfirmation() {
        _uiState.update { state ->
            state.copy(showResetConfirmation = true)
        }
    }

    fun dismissResetConfirmation() {
        _uiState.update { state ->
            state.copy(showResetConfirmation = false)
        }
    }

    fun confirmReset() {
        advisorJob?.cancel()
        _uiState.update { state ->
            createInitialState(language = state.language)
        }
    }

    fun requestExplanation() {
        val current = _uiState.value
        if (current.comparison.validOffersCount < 2) return

        advisorJob?.cancel()
        advisorJob = viewModelScope.launch {
            _uiState.update { it.copy(advisorState = AdvisorUiState.Loading) }
            try {
                val explanation = advisorRepository.explainComparison(
                    comparison = current.comparison,
                    language = current.language,
                )
                _uiState.update {
                    it.copy(
                        advisorState = AdvisorUiState.Success(
                            explanation = explanation,
                            isSamplePlaceholder = advisorRepository.isSamplePlaceholderMode,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = if (current.language == AppLanguage.HINDI) {
                    "सलाह तैयार करने में समस्या आई। आपका कैलकुलेटर ऊपर पूरी तरह सही काम कर रहा है।"
                } else {
                    e.localizedMessage ?: "Unable to generate explanation right now. Your calculator results remain accurate."
                }
                _uiState.update { it.copy(advisorState = AdvisorUiState.Error(msg)) }
            }
        }
    }

    fun toggleQuestionChecked(questionId: String) {
        _uiState.update { state ->
            val updated = if (questionId in state.checkedQuestionIds) {
                state.checkedQuestionIds - questionId
            } else {
                state.checkedQuestionIds + questionId
            }
            state.copy(checkedQuestionIds = updated)
        }
    }

    private fun recalculate(state: FairDealUiState): FairDealUiState {
        val cropOption = state.selectedCropId?.let { id ->
            BiharCrops.defaultCrops.find { it.id == id }
        }
        val resolvedCropName = when (state.selectedCropId) {
            null -> ""
            BiharCrops.OTHER_CROP_ID -> state.customCropName.trim().ifEmpty {
                cropOption?.displayName(state.language) ?: ""
            }
            else -> cropOption?.displayName(state.language) ?: ""
        }

        val qty = OfferCalculator.parseNonNegativeDouble(
            state.quantityText,
            defaultZeroIfBlank = false,
        ) ?: 0.0

        val prefix = AppStringsProvider.forLanguage(state.language).buyerDefaultPrefix
        val comparison = OfferCalculator.compareOffers(
            cropName = resolvedCropName,
            quantityQuintals = qty,
            inputs = state.offers,
            fallbackLabelPrefix = prefix,
        )
        return state.copy(comparison = comparison)
    }

    private fun sanitizeDecimalInput(raw: String): String? {
        if (raw.isEmpty()) return ""
        val filtered = raw.filter { it.isDigit() || it == '.' }
        if (filtered.count { it == '.' } > 1) return null
        if (filtered.length > 10) return null
        return filtered
    }
}
