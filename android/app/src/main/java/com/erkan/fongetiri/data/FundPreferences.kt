package com.erkan.fongetiri.data

import android.content.Context
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.DefaultFunds
import com.erkan.fongetiri.model.Fund
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.model.RateBasis
import com.erkan.fongetiri.model.TaxPreset
import org.json.JSONArray
import org.json.JSONObject

class FundPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("fongetiri_prefs", Context.MODE_PRIVATE)

    fun load(): FundUiState {
        val raw = prefs.getString(KEY_STATE, null) ?: return FundUiState()
        return try {
            val json = JSONObject(raw)
            val fundsArray = json.optJSONArray("funds")
            val funds = if (fundsArray != null && fundsArray.length() > 0) {
                (0 until fundsArray.length()).map { idx ->
                    val f = fundsArray.getJSONObject(idx)
                    Fund(
                        id = f.getString("id"),
                        code = f.getString("code"),
                        name = f.getString("name"),
                        bank = f.getString("bank"),
                        tefasOpen = f.optBoolean("tefasOpen", true),
                        monthly1m = f.optDouble("monthly1m", 2.8),
                        annual1y = f.optDouble("annual1y", 44.0),
                        fee = f.optDouble("fee", 1.0),
                        badgeColorHex = f.optLong("badgeColorHex", 0xFF7C3AED),
                        isCustom = f.optBoolean("isCustom", false)
                    )
                }
            } else {
                DefaultFunds.list
            }

            val weightsJson = json.optJSONObject("weights")
            val weights = mutableMapOf<String, Double>()
            if (weightsJson != null) {
                val keys = weightsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    weights[key] = weightsJson.optDouble(key, 0.0)
                }
            } else {
                weights.putAll(FundUiState().weights)
            }

            FundUiState(
                mode = CalculationMode.valueOf(json.optString("mode", CalculationMode.SINGLE.name)),
                selectedFundId = json.optString("selectedFundId", "VK6"),
                weights = weights,
                initialAmount = json.optDouble("initialAmount", 100_000.0),
                monthlyAdd = json.optDouble("monthlyAdd", 10_000.0),
                horizonMonths = json.optInt("horizonMonths", 36),
                annualStepUpPct = json.optDouble("annualStepUpPct", 0.0),
                rateBasis = RateBasis.valueOf(json.optString("rateBasis", RateBasis.MONTHLY_1M.name)),
                customMonthlyRatePct = json.optDouble("customMonthlyRatePct", 2.85),
                taxPreset = TaxPreset.valueOf(json.optString("taxPreset", TaxPreset.INDIVIDUAL_17_5.name)),
                customTaxRatePct = json.optDouble("customTaxRatePct", 17.5),
                annualRateChangePct = json.optDouble("annualRateChangePct", 0.0),
                funds = funds
            )
        } catch (_: Exception) {
            FundUiState()
        }
    }

    fun save(state: FundUiState) {
        val json = JSONObject().apply {
            put("mode", state.mode.name)
            put("selectedFundId", state.selectedFundId)
            put("initialAmount", state.initialAmount)
            put("monthlyAdd", state.monthlyAdd)
            put("horizonMonths", state.horizonMonths)
            put("annualStepUpPct", state.annualStepUpPct)
            put("rateBasis", state.rateBasis.name)
            put("customMonthlyRatePct", state.customMonthlyRatePct)
            put("taxPreset", state.taxPreset.name)
            put("customTaxRatePct", state.customTaxRatePct)
            put("annualRateChangePct", state.annualRateChangePct)

            val weightsObj = JSONObject()
            state.weights.forEach { (k, v) -> weightsObj.put(k, v) }
            put("weights", weightsObj)

            val fundsArr = JSONArray()
            state.funds.forEach { fund ->
                fundsArr.put(
                    JSONObject().apply {
                        put("id", fund.id)
                        put("code", fund.code)
                        put("name", fund.name)
                        put("bank", fund.bank)
                        put("tefasOpen", fund.tefasOpen)
                        put("monthly1m", fund.monthly1m)
                        put("annual1y", fund.annual1y)
                        put("fee", fund.fee)
                        put("badgeColorHex", fund.badgeColorHex)
                        put("isCustom", fund.isCustom)
                    }
                )
            }
            put("funds", fundsArr)
        }
        prefs.edit().putString(KEY_STATE, json.toString()).apply()
    }

    companion object {
        private const val KEY_STATE = "ui_state_v1"
    }
}
