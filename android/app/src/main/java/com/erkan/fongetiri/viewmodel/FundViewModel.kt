package com.erkan.fongetiri.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.erkan.fongetiri.data.FundPreferences
import com.erkan.fongetiri.domain.ProjectionCalculator
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.Fund
import com.erkan.fongetiri.model.FundComparisonItem
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.model.RateBasis
import com.erkan.fongetiri.model.SimulationResult
import com.erkan.fongetiri.model.TaxPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FundViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = FundPreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(prefs.load())
    val uiState: StateFlow<FundUiState> = _uiState.asStateFlow()

    fun currentSimulation(state: FundUiState = _uiState.value): SimulationResult {
        return ProjectionCalculator.simulate(state)
    }

    fun currentComparison(state: FundUiState = _uiState.value): List<FundComparisonItem> {
        return ProjectionCalculator.compareAllFunds(state)
    }

    private fun updateAndSave(transform: (FundUiState) -> FundUiState) {
        _uiState.update { prev ->
            val next = transform(prev)
            prefs.save(next)
            next
        }
    }

    fun setMode(mode: CalculationMode) = updateAndSave { it.copy(mode = mode) }

    fun selectFund(fundId: String) = updateAndSave {
        if (it.mode == CalculationMode.SINGLE) {
            it.copy(selectedFundId = fundId)
        } else {
            val current = it.weights[fundId] ?: 0.0
            val updatedWeights = it.weights.toMutableMap().apply {
                this[fundId] = if (current > 0.0) 0.0 else 25.0
            }
            it.copy(weights = updatedWeights)
        }
    }

    fun setWeight(fundId: String, weight: Double) = updateAndSave {
        val updated = it.weights.toMutableMap().apply {
            this[fundId] = weight.coerceIn(0.0, 100.0)
        }
        it.copy(weights = updated)
    }

    fun updateInitialAmount(amount: Double) = updateAndSave {
        it.copy(initialAmount = amount.coerceAtLeast(0.0))
    }

    fun updateMonthlyAdd(amount: Double) = updateAndSave {
        it.copy(monthlyAdd = amount.coerceAtLeast(0.0))
    }

    fun updateHorizonMonths(months: Int) = updateAndSave {
        it.copy(horizonMonths = months.coerceIn(1, 120))
    }

    fun updateAnnualStepUp(pct: Double) = updateAndSave {
        it.copy(annualStepUpPct = pct.coerceIn(0.0, 100.0))
    }

    fun updateRateBasis(basis: RateBasis) = updateAndSave {
        it.copy(rateBasis = basis)
    }

    fun updateCustomMonthlyRate(pct: Double) = updateAndSave {
        it.copy(customMonthlyRatePct = pct.coerceIn(0.0, 30.0))
    }

    fun updateTaxPreset(preset: TaxPreset) = updateAndSave {
        it.copy(taxPreset = preset)
    }

    fun updateCustomTaxRate(pct: Double) = updateAndSave {
        it.copy(customTaxRatePct = pct.coerceIn(0.0, 50.0))
    }

    fun updateAnnualRateChange(pct: Double) = updateAndSave {
        it.copy(annualRateChangePct = pct.coerceIn(-5.0, 5.0))
    }

    fun updateFundMonthlyRate(fundId: String, newMonthlyRate: Double) = updateAndSave { state ->
        val clamped = newMonthlyRate.coerceIn(0.0, 30.0)
        val updatedFunds = state.funds.map { fund ->
            if (fund.id == fundId) fund.copy(monthly1m = clamped) else fund
        }
        val nextBasis = if (state.rateBasis == RateBasis.CUSTOM) RateBasis.MONTHLY_1M else state.rateBasis
        state.copy(funds = updatedFunds, rateBasis = nextBasis)
    }

    fun addCustomFund(
        code: String,
        bank: String,
        name: String,
        monthly1m: Double,
        annual1y: Double,
        tefasOpen: Boolean,
        fee: Double
    ) = updateAndSave { state ->
        val cleanCode = code.trim().uppercase()
        val id = "${cleanCode}_${System.currentTimeMillis()}"
        val newFund = Fund(
            id = id,
            code = cleanCode,
            name = name.trim(),
            bank = bank.trim().ifEmpty { "Özel Kurum" },
            tefasOpen = tefasOpen,
            monthly1m = monthly1m.coerceIn(0.0, 30.0),
            annual1y = annual1y.coerceIn(0.0, 300.0),
            fee = fee.coerceIn(0.0, 10.0),
            badgeColorHex = 0xFF7C3AED,
            isCustom = true
        )
        val updatedWeights = state.weights.toMutableMap().apply { this[id] = 20.0 }
        state.copy(
            funds = state.funds + newFund,
            selectedFundId = id,
            weights = updatedWeights
        )
    }

    fun deleteCustomFund(fundId: String) = updateAndSave { state ->
        val remaining = state.funds.filterNot { it.id == fundId && it.isCustom }
        if (remaining.isEmpty()) return@updateAndSave state
        val updatedWeights = state.weights.toMutableMap().apply { remove(fundId) }
        val nextSelected = if (state.selectedFundId == fundId) remaining.first().id else state.selectedFundId
        state.copy(funds = remaining, weights = updatedWeights, selectedFundId = nextSelected)
    }

    fun resetDefaults() = updateAndSave {
        FundUiState()
    }
}
