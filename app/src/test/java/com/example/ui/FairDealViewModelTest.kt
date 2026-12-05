package com.example.ui

import com.example.domain.model.AdvisorUiState
import com.example.domain.model.AppLanguage
import com.example.domain.model.FairDealStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FairDealViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultsToHindiHomeWithEmptyFieldsAndMinimumTwoOffers() {
        val vm = FairDealViewModel()
        val state = vm.uiState.value

        assertEquals(AppLanguage.HINDI, state.language)
        assertEquals(FairDealStep.HOME, state.currentStep)
        assertNull(state.selectedCropId)
        assertEquals("", state.customCropName)
        assertEquals("", state.quantityText)
        assertEquals(2, state.offers.size)
        state.offers.forEach { offer ->
            assertEquals("", offer.buyerLabel)
            assertEquals("", offer.pricePerQuintalText)
            assertEquals("", offer.transportCostText)
            assertEquals("", offer.commissionText)
        }
        assertEquals(0, state.comparison.validOffersCount)
        assertEquals(AdvisorUiState.Idle, state.advisorState)
        assertFalse(state.isSampleDemoData)
    }

    @Test
    fun stepByStepBackNavigationPreservesAllDataAndRecalculatesOnQuantityEdit() = runTest {
        val vm = FairDealViewModel()

        // Home -> Crop Selection
        vm.goNext()
        assertEquals(FairDealStep.CROP_SELECTION, vm.uiState.value.currentStep)
        vm.selectCrop("wheat")

        // Crop Selection -> Quantity
        vm.goNext()
        assertEquals(FairDealStep.QUANTITY, vm.uiState.value.currentStep)
        vm.updateQuantity("20")

        // Quantity -> Buyer Details
        vm.goNext()
        assertEquals(FairDealStep.BUYER_DETAILS, vm.uiState.value.currentStep)
        vm.updateOfferLabel(1, "Buyer A")
        vm.updateOfferPrice(1, "2200")
        vm.updateOfferTransport(1, "400")
        vm.updateOfferCommission(1, "0")
        vm.updateOfferLabel(2, "Buyer B")
        vm.updateOfferPrice(2, "2300")
        vm.updateOfferTransport(2, "1000")
        vm.updateOfferCommission(2, "500")

        // Buyer Details -> Results
        vm.goNext()
        assertEquals(FairDealStep.RESULTS, vm.uiState.value.currentStep)
        // Buyer A net: 20*2200 - 400 = 43600; Buyer B net: 20*2300 - 1500 = 44500
        assertEquals(2, vm.uiState.value.comparison.bestOfferId)
        assertEquals(900.0, vm.uiState.value.comparison.advantageAmount, 0.001)

        // Results -> Back -> Buyer Details -> Back -> Quantity (step-by-step, NOT Home)
        vm.goBack()
        assertEquals(FairDealStep.BUYER_DETAILS, vm.uiState.value.currentStep)
        vm.goBack()
        assertEquals(FairDealStep.QUANTITY, vm.uiState.value.currentStep)

        // Verify crop and buyer data remained preserved
        assertEquals("wheat", vm.uiState.value.selectedCropId)
        assertEquals("Buyer A", vm.uiState.value.offers[0].buyerLabel)
        assertEquals("2200", vm.uiState.value.offers[0].pricePerQuintalText)
        assertEquals("Buyer B", vm.uiState.value.offers[1].buyerLabel)
        assertEquals("2300", vm.uiState.value.offers[1].pricePerQuintalText)

        // Edit Quantity from 20 to 30 and continue forward
        vm.updateQuantity("30")
        vm.goNext()
        assertEquals(FairDealStep.BUYER_DETAILS, vm.uiState.value.currentStep)
        vm.goNext()
        assertEquals(FairDealStep.RESULTS, vm.uiState.value.currentStep)

        // Buyer A net: 30*2200 - 400 = 65600; Buyer B net: 30*2300 - 1500 = 67500 (advantage 1900)
        assertEquals(30.0, vm.uiState.value.comparison.quantityQuintals, 0.001)
        assertEquals(2, vm.uiState.value.comparison.bestOfferId)
        assertEquals(1900.0, vm.uiState.value.comparison.advantageAmount, 0.001)
    }

    @Test
    fun resetConfirmationOnlyClearsWhenConfirmed() = runTest {
        val vm = FairDealViewModel()
        vm.toggleLanguage() // English
        vm.loadSampleDemo()
        assertEquals(FairDealStep.RESULTS, vm.uiState.value.currentStep)
        vm.requestExplanation()
        advanceUntilIdle()
        vm.toggleQuestionChecked("q_payment")

        // Request reset then cancel -> nothing is cleared
        vm.requestResetConfirmation()
        assertTrue(vm.uiState.value.showResetConfirmation)
        vm.dismissResetConfirmation()
        assertFalse(vm.uiState.value.showResetConfirmation)
        assertEquals(FairDealStep.RESULTS, vm.uiState.value.currentStep)
        assertEquals("paddy", vm.uiState.value.selectedCropId)
        assertEquals("25", vm.uiState.value.quantityText)
        assertTrue(vm.uiState.value.advisorState is AdvisorUiState.Success)

        // Request reset and confirm -> returns to initial state preserving language
        vm.requestResetConfirmation()
        vm.confirmReset()

        val reset = vm.uiState.value
        assertEquals(AppLanguage.ENGLISH, reset.language)
        assertEquals(FairDealStep.HOME, reset.currentStep)
        assertFalse(reset.showResetConfirmation)
        assertNull(reset.selectedCropId)
        assertEquals("", reset.customCropName)
        assertEquals("", reset.quantityText)
        assertFalse(reset.isSampleDemoData)
        assertEquals(2, reset.offers.size)
        reset.offers.forEach { offer ->
            assertEquals("", offer.buyerLabel)
            assertEquals("", offer.pricePerQuintalText)
            assertEquals("", offer.transportCostText)
            assertEquals("", offer.commissionText)
        }
        assertEquals(0, reset.comparison.validOffersCount)
        assertEquals(AdvisorUiState.Idle, reset.advisorState)
        assertTrue(reset.checkedQuestionIds.isEmpty())
    }
}
