package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.FairDealStep
import com.example.ui.screens.FairDealScreen
import com.example.ui.theme.FairDealTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FairDealScreenResetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun completeStepFlow_preservesDataOnBackAndRecalculatesAfterEditingQuantity() {
        val viewModel = FairDealViewModel()

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            FairDealTheme(useDevanagariTypography = uiState.language == AppLanguage.HINDI) {
                FairDealScreen(
                    uiState = uiState,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onNavigateNext = viewModel::goNext,
                    onNavigateBack = viewModel::goBack,
                    onSelectCrop = viewModel::selectCrop,
                    onCustomCropNameChange = viewModel::updateCustomCropName,
                    onQuantityChange = viewModel::updateQuantity,
                    onAdjustQuantity = viewModel::adjustQuantity,
                    onOfferLabelChange = viewModel::updateOfferLabel,
                    onOfferPriceChange = viewModel::updateOfferPrice,
                    onOfferTransportChange = viewModel::updateOfferTransport,
                    onOfferCommissionChange = viewModel::updateOfferCommission,
                    onAddOffer = viewModel::addOffer,
                    onRemoveOffer = viewModel::removeOffer,
                    onLoadSampleDemo = viewModel::loadSampleDemo,
                    onRequestReset = viewModel::requestResetConfirmation,
                    onDismissReset = viewModel::dismissResetConfirmation,
                    onConfirmReset = viewModel::confirmReset,
                    onRequestExplanation = viewModel::requestExplanation,
                    onToggleQuestion = viewModel::toggleQuestionChecked,
                )
            }
        }

        // 1. Home -> Crop Selection
        composeRule.onNodeWithTag("home_overview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("start_calculation_button").performClick()
        assertEquals(FairDealStep.CROP_SELECTION, viewModel.uiState.value.currentStep)

        // 2. Select Wheat -> Quantity
        composeRule.onNodeWithTag("crop_chip_wheat").performClick()
        composeRule.onNodeWithTag("crop_chip_wheat").assertIsSelected()
        composeRule.onNodeWithTag("step_next_button").performScrollTo().performClick()
        assertEquals(FairDealStep.QUANTITY, viewModel.uiState.value.currentStep)

        // 3. Enter Quantity 20 -> Buyer Details
        composeRule.onNodeWithTag("quantity_input").performTextInput("20")
        composeRule.onNodeWithTag("step_next_button").performScrollTo().performClick()
        assertEquals(FairDealStep.BUYER_DETAILS, viewModel.uiState.value.currentStep)

        // 4. Enter Buyer A & Buyer B -> Results
        composeRule.onNodeWithTag("buyer_name_input_1").performTextInput("Trader A")
        composeRule.onNodeWithTag("price_input_1").performTextInput("2200")
        composeRule.onNodeWithTag("transport_input_1").performTextInput("400")
        composeRule.onNodeWithTag("commission_input_1").performTextInput("0")

        composeRule.onNodeWithTag("buyer_name_input_2").performScrollTo().performTextInput("Mandi B")
        composeRule.onNodeWithTag("price_input_2").performScrollTo().performTextInput("2300")
        composeRule.onNodeWithTag("transport_input_2").performScrollTo().performTextInput("1000")
        composeRule.onNodeWithTag("commission_input_2").performScrollTo().performTextInput("500")

        composeRule.onNodeWithTag("step_next_button").performScrollTo().performClick()
        assertEquals(FairDealStep.RESULTS, viewModel.uiState.value.currentStep)
        composeRule.onNodeWithTag("comparison_winner_card").assertIsDisplayed()
        assertEquals(900.0, viewModel.uiState.value.comparison.advantageAmount, 0.001)

        // 5. System Back from Results -> Buyer Details (NOT Home, data preserved)
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertEquals(FairDealStep.BUYER_DETAILS, viewModel.uiState.value.currentStep)
        composeRule.onNodeWithTag("buyer_name_input_1").performScrollTo().assertTextContains("Trader A")
        composeRule.onNodeWithTag("price_input_2").performScrollTo().assertTextContains("2300")

        // 6. UI Back button from Buyer Details -> Quantity
        composeRule.onNodeWithTag("step_back_button").performScrollTo().performClick()
        assertEquals(FairDealStep.QUANTITY, viewModel.uiState.value.currentStep)
        composeRule.onNodeWithTag("quantity_input").assertTextContains("20")

        // 7. Edit Quantity -> Continue -> Buyer Details -> Continue -> Updated Results
        composeRule.onNodeWithTag("quantity_input").performTextReplacement("30")
        composeRule.onNodeWithTag("step_next_button").performScrollTo().performClick()
        assertEquals(FairDealStep.BUYER_DETAILS, viewModel.uiState.value.currentStep)
        // Verify Buyer A & B remained preserved
        composeRule.onNodeWithTag("buyer_name_input_1").performScrollTo().assertTextContains("Trader A")
        composeRule.onNodeWithTag("price_input_1").performScrollTo().assertTextContains("2200")
        composeRule.onNodeWithTag("buyer_name_input_2").performScrollTo().assertTextContains("Mandi B")
        composeRule.onNodeWithTag("price_input_2").performScrollTo().assertTextContains("2300")

        composeRule.onNodeWithTag("step_next_button").performScrollTo().performClick()
        assertEquals(FairDealStep.RESULTS, viewModel.uiState.value.currentStep)
        assertEquals(30.0, viewModel.uiState.value.comparison.quantityQuintals, 0.001)
        assertEquals(1900.0, viewModel.uiState.value.comparison.advantageAmount, 0.001)
    }

    @Test
    fun resetRequiresConfirmationAndClearsEverythingOnlyWhenConfirmed() {
        val viewModel = FairDealViewModel()

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            FairDealTheme(useDevanagariTypography = uiState.language == AppLanguage.HINDI) {
                FairDealScreen(
                    uiState = uiState,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onNavigateNext = viewModel::goNext,
                    onNavigateBack = viewModel::goBack,
                    onSelectCrop = viewModel::selectCrop,
                    onCustomCropNameChange = viewModel::updateCustomCropName,
                    onQuantityChange = viewModel::updateQuantity,
                    onAdjustQuantity = viewModel::adjustQuantity,
                    onOfferLabelChange = viewModel::updateOfferLabel,
                    onOfferPriceChange = viewModel::updateOfferPrice,
                    onOfferTransportChange = viewModel::updateOfferTransport,
                    onOfferCommissionChange = viewModel::updateOfferCommission,
                    onAddOffer = viewModel::addOffer,
                    onRemoveOffer = viewModel::removeOffer,
                    onLoadSampleDemo = viewModel::loadSampleDemo,
                    onRequestReset = viewModel::requestResetConfirmation,
                    onDismissReset = viewModel::dismissResetConfirmation,
                    onConfirmReset = viewModel::confirmReset,
                    onRequestExplanation = viewModel::requestExplanation,
                    onToggleQuestion = viewModel::toggleQuestionChecked,
                )
            }
        }

        // Load Sample Demo -> lands on Results, generate explanation
        composeRule.onNodeWithTag("load_sample_button").performClick()
        assertEquals(FairDealStep.RESULTS, viewModel.uiState.value.currentStep)
        composeRule.onNodeWithTag("explain_comparison_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("advisor_summary_text").performScrollTo().assertIsDisplayed()

        // Tap Start New Calculation -> shows confirmation dialog, cancel keeps data intact
        composeRule.onNodeWithTag("start_new_calculation_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("reset_confirmation_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_reset_button").performClick()
        composeRule.onNodeWithTag("reset_confirmation_dialog").assertDoesNotExist()
        assertEquals(FairDealStep.RESULTS, viewModel.uiState.value.currentStep)
        assertEquals("25", viewModel.uiState.value.quantityText)

        // Tap Start New Calculation -> confirm resets all inputs, results, AI, and returns Home
        composeRule.onNodeWithTag("start_new_calculation_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_reset_button").performClick()
        composeRule.waitForIdle()

        val state = viewModel.uiState.value
        assertEquals(FairDealStep.HOME, state.currentStep)
        assertFalse(state.isSampleDemoData)
        assertNull(state.selectedCropId)
        assertEquals("", state.quantityText)
        assertEquals("", state.offers[0].buyerLabel)
        assertEquals("", state.offers[0].pricePerQuintalText)
        assertEquals("", state.offers[1].buyerLabel)
        assertEquals("", state.offers[1].pricePerQuintalText)
        assertEquals(0, state.comparison.validOffersCount)
        assertTrue(state.checkedQuestionIds.isEmpty())
        composeRule.onNodeWithTag("home_overview_card").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun mobileLandingLayout_fillsWidthReducesEmptySpaceAndKeepsLargeButtons() {
        val viewModel = FairDealViewModel()

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            FairDealTheme(useDevanagariTypography = uiState.language == AppLanguage.HINDI) {
                FairDealScreen(
                    uiState = uiState,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onNavigateNext = viewModel::goNext,
                    onNavigateBack = viewModel::goBack,
                    onSelectCrop = viewModel::selectCrop,
                    onCustomCropNameChange = viewModel::updateCustomCropName,
                    onQuantityChange = viewModel::updateQuantity,
                    onAdjustQuantity = viewModel::adjustQuantity,
                    onOfferLabelChange = viewModel::updateOfferLabel,
                    onOfferPriceChange = viewModel::updateOfferPrice,
                    onOfferTransportChange = viewModel::updateOfferTransport,
                    onOfferCommissionChange = viewModel::updateOfferCommission,
                    onAddOffer = viewModel::addOffer,
                    onRemoveOffer = viewModel::removeOffer,
                    onLoadSampleDemo = viewModel::loadSampleDemo,
                    onRequestReset = viewModel::requestResetConfirmation,
                    onDismissReset = viewModel::dismissResetConfirmation,
                    onConfirmReset = viewModel::confirmReset,
                    onRequestExplanation = viewModel::requestExplanation,
                    onToggleQuestion = viewModel::toggleQuestionChecked,
                )
            }
        }

        composeRule.waitForIdle()

        val overviewBounds = composeRule.onNodeWithTag("home_overview_card")
            .assertIsDisplayed()
            .getBoundsInRoot()
        val infoBounds = composeRule.onNodeWithTag("home_info_card")
            .assertIsDisplayed()
            .getBoundsInRoot()

        // Uses available 360dp mobile width minus 12dp padding on both sides (336dp)
        assertTrue(
            "Expected overview card width >= 320.dp, got ${overviewBounds.width}",
            overviewBounds.width >= 320.dp,
        )
        // Landing content fills vertical viewport cleanly without large blank void below
        assertTrue(
            "Expected landing content bottom >= 620.dp on 780.dp screen, got ${infoBounds.bottom}",
            infoBounds.bottom >= 620.dp,
        )

        // Buttons stay large and easy to tap
        composeRule.onNodeWithTag("start_calculation_button").assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithTag("load_sample_button").assertHeightIsAtLeast(50.dp)
        composeRule.onNodeWithTag("language_toggle_button").assertHeightIsAtLeast(48.dp)

        // Language switch preserves landing layout cleanly
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.language)
        composeRule.onNodeWithTag("start_calculation_button").assertTextContains("Start Calculation")
        composeRule.onNodeWithTag("home_info_card").assertIsDisplayed()
    }
}
