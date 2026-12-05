package com.example.data.ai

import com.example.domain.model.AdvisorExplanation
import com.example.domain.model.AppLanguage
import com.example.domain.model.ComparisonResult

/**
 * Abstraction for generating plain-language crop selling explanations and buyer questions.
 * Keeps all AI calls behind a single interface so Firebase AI Logic can be plugged in cleanly
 * without changing ViewModel or UI code.
 */
interface CropAdvisorRepository {
    val isSamplePlaceholderMode: Boolean

    suspend fun explainComparison(
        comparison: ComparisonResult,
        language: AppLanguage,
    ): AdvisorExplanation
}
