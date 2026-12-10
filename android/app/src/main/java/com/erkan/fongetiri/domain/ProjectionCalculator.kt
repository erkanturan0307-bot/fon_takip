package com.erkan.fongetiri.domain

import com.erkan.fongetiri.model.ActiveFundSlice
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.Fund
import com.erkan.fongetiri.model.FundComparisonItem
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.model.MonthRow
import com.erkan.fongetiri.model.RateBasis
import com.erkan.fongetiri.model.SimulationResult
import com.erkan.fongetiri.model.TaxPreset
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow

object ProjectionCalculator {

    private val trLocale = Locale("tr", "TR")
    private val turkishMonths = arrayOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )

    fun annualToMonthlyPct(annualPct: Double): Double {
        return ((1.0 + annualPct / 100.0).pow(1.0 / 12.0) - 1.0) * 100.0
    }

    fun monthlyToAnnualPct(monthlyPct: Double): Double {
        return ((1.0 + monthlyPct / 100.0).pow(12.0) - 1.0) * 100.0
    }

    fun getEffectiveMonthlyRate(fund: Fund, state: FundUiState): Double {
        return when (state.rateBasis) {
            RateBasis.CUSTOM -> state.customMonthlyRatePct.coerceAtLeast(0.0)
            RateBasis.ANNUAL_1Y -> annualToMonthlyPct(fund.annual1y)
            RateBasis.MONTHLY_1M -> fund.monthly1m.coerceAtLeast(0.0)
        }
    }

    fun getEffectiveTaxRate(state: FundUiState): Double {
        val raw = if (state.taxPreset == TaxPreset.CUSTOM) {
            state.customTaxRatePct
        } else {
            state.taxPreset.rate ?: 17.5
        }
        return raw.coerceIn(0.0, 50.0)
    }

    fun getMonthLabel(monthOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthOffset)
        val monthName = turkishMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$monthName $year"
    }

    fun simulateSingle(
        baseMonthlyRatePct: Double,
        initialAmount: Double,
        monthlyAdd: Double,
        horizonMonths: Int,
        annualStepUpPct: Double,
        annualRateChangePct: Double,
        taxRatePct: Double
    ): List<MonthRow> {
        val rows = ArrayList<MonthRow>(horizonMonths)
        var grossBalance = initialAmount
        var totalPrincipal = initialAmount

        for (m in 1..horizonMonths) {
            val yearIdx = (m - 1) / 12
            val startBalance = grossBalance
            val addition = monthlyAdd * (1.0 + annualStepUpPct / 100.0).pow(yearIdx)
            val monthlyRatePct = max(0.0, baseMonthlyRatePct + yearIdx * annualRateChangePct)

            val investedBase = startBalance + addition
            val grossGain = investedBase * (monthlyRatePct / 100.0)
            grossBalance = investedBase + grossGain
            totalPrincipal += addition

            val cumulativeGrossProfit = max(0.0, grossBalance - totalPrincipal)
            val cumulativeTax = cumulativeGrossProfit * (taxRatePct / 100.0)
            val netBalance = grossBalance - cumulativeTax

            rows.add(
                MonthRow(
                    month = m,
                    dateLabel = getMonthLabel(m),
                    monthlyRatePct = monthlyRatePct,
                    startBalance = startBalance,
                    addition = addition,
                    grossGain = grossGain,
                    grossBalance = grossBalance,
                    totalPrincipal = totalPrincipal,
                    cumulativeTax = cumulativeTax,
                    netBalance = netBalance,
                    netProfit = netBalance - totalPrincipal
                )
            )
        }
        return rows
    }

    fun simulate(state: FundUiState): SimulationResult {
        val initial = state.initialAmount.coerceAtLeast(0.0)
        val monthly = state.monthlyAdd.coerceAtLeast(0.0)
        val horizon = state.horizonMonths.coerceIn(1, 120)
        val stepUp = state.annualStepUpPct.coerceIn(0.0, 100.0)
        val rateChange = state.annualRateChangePct.coerceIn(-5.0, 5.0)
        val taxPct = getEffectiveTaxRate(state)

        if (state.mode == CalculationMode.SINGLE) {
            val fund = state.funds.firstOrNull { it.id == state.selectedFundId } ?: state.funds.first()
            val baseRate = getEffectiveMonthlyRate(fund, state)
            val rows = simulateSingle(baseRate, initial, monthly, horizon, stepUp, rateChange, taxPct)
            val last = rows.last()
            return SimulationResult(
                rows = rows,
                finalNet = last.netBalance,
                finalGross = last.grossBalance,
                totalPrincipal = last.totalPrincipal,
                totalAdded = last.totalPrincipal - initial,
                finalTax = last.cumulativeTax,
                finalNetProfit = last.netProfit,
                lastMonthNetGain = last.grossGain * (1.0 - taxPct / 100.0),
                activeSlices = listOf(ActiveFundSlice(fund, 1.0, baseRate))
            )
        }

        // Portfolio mode: simulate each fund slice independently and aggregate
        val weightedFunds = state.funds
            .map { it to (state.weights[it.id] ?: 0.0).coerceAtLeast(0.0) }
            .filter { it.second > 0.0 }

        val totalWeight = weightedFunds.sumOf { it.second }
        val normalized = if (totalWeight > 0.0) {
            weightedFunds.map { it.first to (it.second / totalWeight) }
        } else {
            listOf(state.funds.first() to 1.0)
        }

        val sliceSimulations = normalized.map { (fund, share) ->
            val baseRate = getEffectiveMonthlyRate(fund, state)
            val rows = simulateSingle(
                baseMonthlyRatePct = baseRate,
                initialAmount = initial * share,
                monthlyAdd = monthly * share,
                horizonMonths = horizon,
                annualStepUpPct = stepUp,
                annualRateChangePct = rateChange,
                taxRatePct = taxPct
            )
            Triple(fund, share, baseRate) to rows
        }

        val aggregatedRows = ArrayList<MonthRow>(horizon)
        for (i in 0 until horizon) {
            var startBalance = 0.0
            var addition = 0.0
            var grossGain = 0.0
            var grossBalance = 0.0
            var totalPrincipal = 0.0
            var cumulativeTax = 0.0
            var netBalance = 0.0
            var weightedRate = 0.0

            for ((meta, sliceRows) in sliceSimulations) {
                val r = sliceRows[i]
                startBalance += r.startBalance
                addition += r.addition
                grossGain += r.grossGain
                grossBalance += r.grossBalance
                totalPrincipal += r.totalPrincipal
                cumulativeTax += r.cumulativeTax
                netBalance += r.netBalance
                weightedRate += r.monthlyRatePct * meta.second
            }

            aggregatedRows.add(
                MonthRow(
                    month = i + 1,
                    dateLabel = getMonthLabel(i + 1),
                    monthlyRatePct = weightedRate,
                    startBalance = startBalance,
                    addition = addition,
                    grossGain = grossGain,
                    grossBalance = grossBalance,
                    totalPrincipal = totalPrincipal,
                    cumulativeTax = cumulativeTax,
                    netBalance = netBalance,
                    netProfit = netBalance - totalPrincipal
                )
            )
        }

        val last = aggregatedRows.last()
        return SimulationResult(
            rows = aggregatedRows,
            finalNet = last.netBalance,
            finalGross = last.grossBalance,
            totalPrincipal = last.totalPrincipal,
            totalAdded = last.totalPrincipal - initial,
            finalTax = last.cumulativeTax,
            finalNetProfit = last.netProfit,
            lastMonthNetGain = last.grossGain * (1.0 - taxPct / 100.0),
            activeSlices = sliceSimulations.map { (meta, _) ->
                ActiveFundSlice(meta.first, meta.second, meta.third)
            }
        )
    }

    fun compareAllFunds(state: FundUiState): List<FundComparisonItem> {
        val initial = state.initialAmount.coerceAtLeast(0.0)
        val monthly = state.monthlyAdd.coerceAtLeast(0.0)
        val horizon = state.horizonMonths.coerceIn(1, 120)
        val stepUp = state.annualStepUpPct.coerceIn(0.0, 100.0)
        val rateChange = state.annualRateChangePct.coerceIn(-5.0, 5.0)
        val taxPct = getEffectiveTaxRate(state)

        return state.funds.map { fund ->
            val rate = if (state.rateBasis == RateBasis.ANNUAL_1Y) {
                annualToMonthlyPct(fund.annual1y)
            } else {
                fund.monthly1m
            }
            val rows = simulateSingle(rate, initial, monthly, horizon, stepUp, rateChange, taxPct)
            val last = rows.last()
            FundComparisonItem(
                fund = fund,
                effectiveMonthlyRatePct = rate,
                finalNet = last.netBalance,
                finalNetProfit = last.netProfit,
                totalPrincipal = last.totalPrincipal
            )
        }.sortedByDescending { it.finalNet }
    }

    fun formatTRY(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(trLocale).apply {
            maximumFractionDigits = 0
        }
        return "${nf.format(amount)} ₺"
    }

    fun formatCompactTRY(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(trLocale).apply {
            maximumFractionDigits = 2
        }
        return when {
            amount >= 1_000_000.0 -> "${nf.format(amount / 1_000_000.0)} M ₺"
            amount >= 1_000.0 -> {
                nf.maximumFractionDigits = 0
                "${nf.format(amount / 1_000.0)} B ₺"
            }
            else -> "${amount.toInt()} ₺"
        }
    }

    fun formatPct(value: Double, decimals: Int = 2): String {
        val nf = NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return "%${nf.format(value)}"
    }

    fun buildCsvExport(rows: List<MonthRow>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Ay;Tarih;Aylik Oran (%);Donem Basi (TL);Aylik Ekleme (TL);Aylik Brut Getiri (TL);Ana Para (TL);Brut Bakiye (TL);Birikimli Stopaj (TL);Net Fon Tutari (TL)")
        rows.forEach { r ->
            sb.appendLine(
                listOf(
                    r.month.toString(),
                    r.dateLabel,
                    String.format(trLocale, "%.2f", r.monthlyRatePct),
                    String.format(trLocale, "%.2f", r.startBalance),
                    String.format(trLocale, "%.2f", r.addition),
                    String.format(trLocale, "%.2f", r.grossGain),
                    String.format(trLocale, "%.2f", r.totalPrincipal),
                    String.format(trLocale, "%.2f", r.grossBalance),
                    String.format(trLocale, "%.2f", r.cumulativeTax),
                    String.format(trLocale, "%.2f", r.netBalance)
                ).joinToString(";")
            )
        }
        return sb.toString()
    }
}
