package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.calculator.OfferCalculator.formatQuintals
import com.example.domain.model.AppLanguage
import com.example.domain.model.FairDealStep
import com.example.ui.FairDealUiState
import com.example.ui.components.AdvisorSection
import com.example.ui.components.BuyerOfferCard
import com.example.ui.components.ComparisonResultsSection
import com.example.ui.components.CropSelectionSection
import com.example.ui.components.QuantityInputSection
import com.example.ui.strings.AppStringsProvider
import com.example.ui.strings.UiStrings
import com.example.ui.theme.HarvestGreen
import com.example.ui.theme.HarvestGreenDark

@Composable
fun FairDealScreen(
    uiState: FairDealUiState,
    onToggleLanguage: () -> Unit,
    onNavigateNext: () -> Unit,
    onNavigateBack: () -> Unit,
    onSelectCrop: (String) -> Unit,
    onCustomCropNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onAdjustQuantity: (Double) -> Unit,
    onOfferLabelChange: (Int, String) -> Unit,
    onOfferPriceChange: (Int, String) -> Unit,
    onOfferTransportChange: (Int, String) -> Unit,
    onOfferCommissionChange: (Int, String) -> Unit,
    onAddOffer: () -> Unit,
    onRemoveOffer: (Int) -> Unit,
    onLoadSampleDemo: () -> Unit,
    onRequestReset: () -> Unit,
    onDismissReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onRequestExplanation: () -> Unit,
    onToggleQuestion: (String) -> Unit,
) {
    val strings = AppStringsProvider.forLanguage(uiState.language)

    // System Back navigation: dismiss dialog if open, otherwise step backward one step at a time
    BackHandler(enabled = uiState.showResetConfirmation || uiState.currentStep != FairDealStep.HOME) {
        if (uiState.showResetConfirmation) {
            onDismissReset()
        } else {
            onNavigateBack()
        }
    }

    if (uiState.showResetConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissReset,
            modifier = Modifier.testTag("reset_confirmation_dialog"),
            title = {
                Text(
                    text = strings.resetConfirmTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = strings.resetConfirmMessage,
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmReset,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_reset_button"),
                ) {
                    Text(strings.resetConfirmAction, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissReset,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_reset_button"),
                ) {
                    Text(strings.resetCancelAction, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            FairDealHeader(
                language = uiState.language,
                strings = strings,
                onToggleLanguage = onToggleLanguage,
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isCompact = maxWidth < 600.dp
            val isMedium = maxWidth >= 600.dp && maxWidth < 840.dp
            val isWideTablet = maxWidth >= 840.dp
            val horizontalPadding = when {
                isCompact -> 12.dp
                isMedium -> 20.dp
                else -> 24.dp
            }
            val verticalPadding = if (isCompact) 10.dp else 14.dp
            val containerMaxWidth = when {
                isWideTablet -> 1160.dp
                isMedium -> 760.dp
                else -> maxWidth
            }
            val availableContentHeight = (maxHeight - verticalPadding * 2).coerceAtLeast(0.dp)
            val scrollState = rememberScrollState()

            LaunchedEffect(uiState.currentStep) {
                scrollState.scrollTo(0)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = containerMaxWidth)
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 14.dp),
            ) {
                if (uiState.currentStep != FairDealStep.HOME) {
                    StepTopNavBar(
                        currentStep = uiState.currentStep,
                        strings = strings,
                        onBack = onNavigateBack,
                        onReset = onRequestReset,
                    )
                }

                if (uiState.isSampleDemoData && uiState.currentStep != FairDealStep.HOME) {
                    SampleDataNoticeBanner(strings = strings)
                }

                when (uiState.currentStep) {
                    FairDealStep.HOME -> {
                        HomeStepContent(
                            uiState = uiState,
                            strings = strings,
                            isCompact = isCompact,
                            isWideTablet = isWideTablet,
                            availableHeight = availableContentHeight,
                            onStartOrContinue = onNavigateNext,
                            onLoadSampleDemo = onLoadSampleDemo,
                            onRequestReset = onRequestReset,
                        )
                    }

                    FairDealStep.CROP_SELECTION -> {
                        CropSelectionSection(
                            language = uiState.language,
                            strings = strings,
                            selectedCropId = uiState.selectedCropId,
                            customCropName = uiState.customCropName,
                            onSelectCrop = onSelectCrop,
                            onCustomCropNameChange = onCustomCropNameChange,
                        )
                        StepBottomActions(
                            backLabel = strings.backButton,
                            nextLabel = strings.nextButton,
                            nextEnabled = uiState.canAdvanceFromCrop,
                            onBack = onNavigateBack,
                            onNext = onNavigateNext,
                        )
                    }

                    FairDealStep.QUANTITY -> {
                        ContextSummaryPill(
                            text = "${strings.selectedCropLabel}: ${uiState.comparison.cropName}",
                        )
                        QuantityInputSection(
                            strings = strings,
                            quantityText = uiState.quantityText,
                            onQuantityChange = onQuantityChange,
                            onAdjustQuantity = onAdjustQuantity,
                        )
                        StepBottomActions(
                            backLabel = strings.backButton,
                            nextLabel = strings.nextButton,
                            nextEnabled = uiState.canAdvanceFromQuantity,
                            onBack = onNavigateBack,
                            onNext = onNavigateNext,
                        )
                    }

                    FairDealStep.BUYER_DETAILS -> {
                        val qtyStr = formatQuintals(uiState.comparison.quantityQuintals)
                        ContextSummaryPill(
                            text = "${uiState.comparison.cropName}  •  $qtyStr ${strings.quantityUnit}",
                        )
                        BuyerDetailsStepContent(
                            uiState = uiState,
                            strings = strings,
                            onOfferLabelChange = onOfferLabelChange,
                            onOfferPriceChange = onOfferPriceChange,
                            onOfferTransportChange = onOfferTransportChange,
                            onOfferCommissionChange = onOfferCommissionChange,
                            onAddOffer = onAddOffer,
                            onRemoveOffer = onRemoveOffer,
                        )
                        StepBottomActions(
                            backLabel = strings.backButton,
                            nextLabel = strings.seeResultsButton,
                            nextEnabled = uiState.canAdvanceFromBuyers,
                            onBack = onNavigateBack,
                            onNext = onNavigateNext,
                        )
                    }

                    FairDealStep.RESULTS -> {
                        if (isWideTablet) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                ComparisonResultsSection(
                                    comparison = uiState.comparison,
                                    strings = strings,
                                    modifier = Modifier.weight(1f),
                                )
                                AdvisorSection(
                                    canExplain = uiState.comparison.validOffersCount >= 2,
                                    advisorState = uiState.advisorState,
                                    checkedQuestionIds = uiState.checkedQuestionIds,
                                    strings = strings,
                                    onRequestExplanation = onRequestExplanation,
                                    onToggleQuestion = onToggleQuestion,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            ComparisonResultsSection(
                                comparison = uiState.comparison,
                                strings = strings,
                            )
                            AdvisorSection(
                                canExplain = uiState.comparison.validOffersCount >= 2,
                                advisorState = uiState.advisorState,
                                checkedQuestionIds = uiState.checkedQuestionIds,
                                strings = strings,
                                onRequestExplanation = onRequestExplanation,
                                onToggleQuestion = onToggleQuestion,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("bottom_back_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(strings.backButton, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = onRequestReset,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .testTag("start_new_calculation_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(strings.startNewCalculationButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (uiState.currentStep != FairDealStep.HOME) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun FairDealHeader(
    language: AppLanguage,
    strings: UiStrings,
    onToggleLanguage: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(HarvestGreen, HarvestGreenDark),
                )
            )
            .statusBarsPadding()
    ) {
        val isCompactHeader = maxWidth < 600.dp
        val headerHorizontalPad = if (isCompactHeader) 12.dp else 20.dp
        val headerVerticalPad = if (isCompactHeader) 10.dp else 14.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1160.dp)
                .align(Alignment.Center)
                .padding(horizontal = headerHorizontalPad, vertical = headerVerticalPad),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactHeader) 10.dp else 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.fairdeal_icon_fg),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (isCompactHeader) 40.dp else 44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = strings.appSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }

            val toggleAccDesc = if (language == AppLanguage.HINDI) {
                "Switch language to English"
            } else {
                "भाषा हिंदी में बदलें"
            }
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = onToggleLanguage,
                    )
                    .semantics(mergeDescendants = true) {
                        contentDescription = toggleAccDesc
                    }
                    .testTag("language_toggle_button"),
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (language == AppLanguage.HINDI) {
                            strings.languageToggleEnglish
                        } else {
                            strings.languageToggleHindi
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepTopNavBar(
    currentStep: FairDealStep,
    strings: UiStrings,
    onBack: () -> Unit,
    onReset: () -> Unit,
) {
    val stepIndex = when (currentStep) {
        FairDealStep.HOME -> 0
        FairDealStep.CROP_SELECTION -> 1
        FairDealStep.QUANTITY -> 2
        FairDealStep.BUYER_DETAILS -> 3
        FairDealStep.RESULTS -> 4
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("step_back_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backButton,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = strings.backButton,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = strings.stepProgressFormat(stepIndex, 4),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("step_progress_label"),
            )

            OutlinedButton(
                onClick = onReset,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("clear_all_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = strings.clearAllButton,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        LinearProgressIndicator(
            progress = { stepIndex / 4f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .semantics {
                    contentDescription = strings.stepProgressFormat(stepIndex, 4)
                },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun HomeStepContent(
    uiState: FairDealUiState,
    strings: UiStrings,
    isCompact: Boolean,
    isWideTablet: Boolean,
    availableHeight: Dp,
    onStartOrContinue: () -> Unit,
    onLoadSampleDemo: () -> Unit,
    onRequestReset: () -> Unit,
) {
    if (isWideTablet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HomeOverviewCard(
                uiState = uiState,
                strings = strings,
                isCompact = false,
                minCardHeight = 0.dp,
                onStartOrContinue = onStartOrContinue,
                onLoadSampleDemo = onLoadSampleDemo,
                onRequestReset = onRequestReset,
                modifier = Modifier.weight(1.25f),
            )
            HomeFormulaAndTrustCard(
                strings = strings,
                isCompact = false,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        val overviewMinHeight = if (availableHeight > 560.dp) {
            (availableHeight - 210.dp).coerceIn(0.dp, 540.dp)
        } else {
            0.dp
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HomeOverviewCard(
                uiState = uiState,
                strings = strings,
                isCompact = isCompact,
                minCardHeight = overviewMinHeight,
                onStartOrContinue = onStartOrContinue,
                onLoadSampleDemo = onLoadSampleDemo,
                onRequestReset = onRequestReset,
                modifier = Modifier.fillMaxWidth(),
            )
            HomeFormulaAndTrustCard(
                strings = strings,
                isCompact = isCompact,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HomeOverviewCard(
    uiState: FairDealUiState,
    strings: UiStrings,
    isCompact: Boolean,
    minCardHeight: Dp,
    onStartOrContinue: () -> Unit,
    onLoadSampleDemo: () -> Unit,
    onRequestReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.testTag("home_overview_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minCardHeight)
                .padding(if (isCompact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Grass,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = strings.homeTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Text(
                    text = strings.homeDescription,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = strings.homeBullet1,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.homeBullet2,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.homeBullet3,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onStartOrContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("start_calculation_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (uiState.hasAnyEnteredData) {
                            strings.continueCalculationButton
                        } else {
                            strings.startCalculationButton
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onLoadSampleDemo,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("load_sample_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = strings.loadSampleButton,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (uiState.hasAnyEnteredData) {
                        OutlinedButton(
                            onClick = onRequestReset,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("clear_all_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = strings.clearAllButton,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFormulaAndTrustCard(
    strings: UiStrings,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.testTag("home_info_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.homeFormulaTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.homeFormulaGross,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = strings.homeFormulaNet,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                )
                Text(
                    text = strings.trustDisclaimer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SampleDataNoticeBanner(strings: UiStrings) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sample_data_banner"),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = strings.sampleBannerText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ContextSummaryPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("context_summary_pill"),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun BuyerDetailsStepContent(
    uiState: FairDealUiState,
    strings: UiStrings,
    onOfferLabelChange: (Int, String) -> Unit,
    onOfferPriceChange: (Int, String) -> Unit,
    onOfferTransportChange: (Int, String) -> Unit,
    onOfferCommissionChange: (Int, String) -> Unit,
    onAddOffer: () -> Unit,
    onRemoveOffer: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = strings.step2Heading,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = strings.step2Subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    uiState.offers.forEachIndexed { index, offer ->
        key(offer.id) {
            val calculated = uiState.comparison.offers.find { it.id == offer.id }
            BuyerOfferCard(
                index = index,
                offer = offer,
                calculated = calculated,
                canRemove = uiState.offers.size > 2,
                strings = strings,
                onLabelChange = { onOfferLabelChange(offer.id, it) },
                onPriceChange = { onOfferPriceChange(offer.id, it) },
                onTransportChange = { onOfferTransportChange(offer.id, it) },
                onCommissionChange = { onOfferCommissionChange(offer.id, it) },
                onRemove = { onRemoveOffer(offer.id) },
            )
        }
    }

    if (uiState.offers.size < 5) {
        OutlinedButton(
            onClick = onAddOffer,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("add_offer_button"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = strings.addOfferButton.removePrefix("+ "),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StepBottomActions(
    backLabel: String,
    nextLabel: String,
    nextEnabled: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 54.dp)
                .testTag("bottom_back_button"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = backLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        Button(
            onClick = onNext,
            enabled = nextEnabled,
            modifier = Modifier
                .weight(1.4f)
                .defaultMinSize(minHeight = 54.dp)
                .testTag("step_next_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = nextLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.size(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
