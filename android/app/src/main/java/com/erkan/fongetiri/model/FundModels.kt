package com.erkan.fongetiri.model

enum class CalculationMode {
    SINGLE,
    PORTFOLIO
}

enum class RateBasis(val label: String) {
    MONTHLY_1M("Son 1 Aylık Oran"),
    ANNUAL_1Y("Son 1 Yıllık Ortalama"),
    CUSTOM("Özel Aylık Oran")
}

enum class TaxPreset(val label: String, val rate: Double?) {
    INDIVIDUAL_17_5("%17,5 (Bireysel 2026)", 17.5),
    CORPORATE_10("%10 (Kurumsal)", 10.0),
    PREVIOUS_15("%15 (Önceki Dönem)", 15.0),
    GROSS_0("%0 (Brüt / Stopajsız)", 0.0),
    CUSTOM("Özel Stopaj", null)
}

data class Fund(
    val id: String,
    val code: String,
    val name: String,
    val bank: String,
    val tefasOpen: Boolean,
    val monthly1m: Double,
    val annual1y: Double,
    val fee: Double,
    val badgeColorHex: Long,
    val isCustom: Boolean = false
)

data class MonthRow(
    val month: Int,
    val dateLabel: String,
    val monthlyRatePct: Double,
    val startBalance: Double,
    val addition: Double,
    val grossGain: Double,
    val grossBalance: Double,
    val totalPrincipal: Double,
    val cumulativeTax: Double,
    val netBalance: Double,
    val netProfit: Double
)

data class ActiveFundSlice(
    val fund: Fund,
    val share: Double,
    val baseMonthlyRatePct: Double
)

data class SimulationResult(
    val rows: List<MonthRow>,
    val finalNet: Double,
    val finalGross: Double,
    val totalPrincipal: Double,
    val totalAdded: Double,
    val finalTax: Double,
    val finalNetProfit: Double,
    val lastMonthNetGain: Double,
    val activeSlices: List<ActiveFundSlice>
)

data class FundComparisonItem(
    val fund: Fund,
    val effectiveMonthlyRatePct: Double,
    val finalNet: Double,
    val finalNetProfit: Double,
    val totalPrincipal: Double
)

data class FundUiState(
    val mode: CalculationMode = CalculationMode.SINGLE,
    val selectedFundId: String = "VK6",
    val weights: Map<String, Double> = mapOf(
        "VK6" to 40.0,
        "PPI" to 30.0,
        "YPT" to 0.0,
        "TZL" to 30.0,
        "ZPO" to 0.0
    ),
    val initialAmount: Double = 100_000.0,
    val monthlyAdd: Double = 10_000.0,
    val horizonMonths: Int = 36,
    val annualStepUpPct: Double = 0.0,
    val rateBasis: RateBasis = RateBasis.MONTHLY_1M,
    val customMonthlyRatePct: Double = 2.85,
    val taxPreset: TaxPreset = TaxPreset.INDIVIDUAL_17_5,
    val customTaxRatePct: Double = 17.5,
    val annualRateChangePct: Double = 0.0,
    val funds: List<Fund> = DefaultFunds.list
)

object DefaultFunds {
    val list: List<Fund> = listOf(
        Fund(
            id = "VK6",
            code = "VK6",
            name = "V Portföy VakıfBank Para Piyasası (TL) Fonu",
            bank = "VakıfBank (V Portföy)",
            tefasOpen = false,
            monthly1m = 2.77,
            annual1y = 45.04,
            fee = 1.30,
            badgeColorHex = 0xFFEAB308
        ),
        Fund(
            id = "PPI",
            code = "PPI",
            name = "Yapı Kredi Portföy Üçüncü Para Piyasası (TL) Fonu",
            bank = "Yapı Kredi Portföy",
            tefasOpen = true,
            monthly1m = 2.79,
            annual1y = 44.50,
            fee = 0.70,
            badgeColorHex = 0xFF1D4ED8
        ),
        Fund(
            id = "YPT",
            code = "YPT",
            name = "Yapı Kredi Portföy Para Piyasası Serbest (TL) Fonu",
            bank = "Yapı Kredi Portföy",
            tefasOpen = false,
            monthly1m = 2.96,
            annual1y = 45.34,
            fee = 1.00,
            badgeColorHex = 0xFF1E40AF
        ),
        Fund(
            id = "TZL",
            code = "TZL",
            name = "Ziraat Portföy Para Piyasası (TL) Fonu",
            bank = "Ziraat Portföy",
            tefasOpen = true,
            monthly1m = 2.88,
            annual1y = 44.88,
            fee = 1.20,
            badgeColorHex = 0xFFDC2626
        ),
        Fund(
            id = "ZPO",
            code = "ZPO",
            name = "Ziraat Portföy Para Piyasası Katılım (TL) Fonu",
            bank = "Ziraat Portföy (Faizsiz)",
            tefasOpen = true,
            monthly1m = 2.72,
            annual1y = 42.10,
            fee = 1.15,
            badgeColorHex = 0xFFB91C1C
        )
    )
}
