package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AppLanguage
import com.example.ui.FairDealViewModel
import com.example.ui.screens.FairDealScreen
import com.example.ui.theme.FairDealTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FairDealViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            FairDealTheme(
                useDevanagariTypography = uiState.language == AppLanguage.HINDI,
            ) {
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
    }
}
