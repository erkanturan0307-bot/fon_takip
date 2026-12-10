package com.erkan.fongetiri.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erkan.fongetiri.domain.ProjectionCalculator
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.model.RateBasis
import com.erkan.fongetiri.model.SimulationResult
import com.erkan.fongetiri.model.TaxPreset
import com.erkan.fongetiri.ui.components.GrowthChart
import com.erkan.fongetiri.ui.theme.BlueAccent
import com.erkan.fongetiri.ui.theme.EmeraldPrimary
import com.erkan.fongetiri.ui.theme.EmeraldSoft
import com.erkan.fongetiri.ui.theme.NavyDark
import com.erkan.fongetiri.ui.theme.SlateBorder
import com.erkan.fongetiri.ui.theme.SlateMuted
import com.erkan.fongetiri.viewmodel.FundViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: FundUiState,
    sim: SimulationResult,
    viewModel: FundViewModel,
    onNavigateToFunds: () -> Unit,
    modifier: Modifier = Modifier
) {
    val taxPct = ProjectionCalculator.getEffectiveTaxRate(state)
    val horizon = state.horizonMonths
    val yearsStr = if (horizon % 12 == 0) "${horizon / 12} Yıl" else "$horizon Ay"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Fund Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(NavyDark, Color(0xFF134E4A))
                    )
                )
                .clickable { onNavigateToFunds() }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val title = if (state.mode == CalculationMode.SINGLE) {
                    val f = sim.activeSlices.first().fund
                    "${f.code} · ${f.name}"
                } else {
                    "Karma Portföy (${sim.activeSlices.size} Fon)"
                }
                val subtitle = if (state.mode == CalculationMode.SINGLE) {
                    val f = sim.activeSlices.first().fund
                    "${f.bank} · $yearsStr Projeksiyonu · Değiştirmek için dokunun"
                } else {
                    sim.activeSlices.joinToString(" + ") { "${it.fund.code} %${(it.share * 100).toInt()}" }
                }
                val avgMonthly = sim.activeSlices.sumOf { it.baseMonthlyRatePct * it.share }

                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = subtitle,
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BannerPill("Aylık: ${ProjectionCalculator.formatPct(avgMonthly)}")
                    BannerPill("Yıllık Bileşik: ${ProjectionCalculator.formatPct(ProjectionCalculator.monthlyToAnnualPct(avgMonthly), 1)}")
                    BannerPill("Stopaj: ${ProjectionCalculator.formatPct(taxPct, 1)}")
                }
            }
        }

        // KPI 2x2 Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                title = "$horizon. Ay Net Tutar",
                value = ProjectionCalculator.formatTRY(sim.finalNet),
                sub = "Brüt: ${ProjectionCalculator.formatTRY(sim.finalGross)}",
                valueColor = EmeraldPrimary,
                highlighted = true,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Toplam Ana Para",
                value = ProjectionCalculator.formatTRY(sim.totalPrincipal),
                sub = "Ekleme: ${ProjectionCalculator.formatCompactTRY(sim.totalAdded)}",
                valueColor = NavyDark,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                title = "Net Fon Kazancı",
                value = "+${ProjectionCalculator.formatTRY(sim.finalNetProfit)}",
                sub = "Stopaj: ${ProjectionCalculator.formatTRY(sim.finalTax)}",
                valueColor = EmeraldPrimary,
                modifier = Modifier.weight(1f)
            )
            val multiplier = if (sim.totalPrincipal > 0) sim.finalNet / sim.totalPrincipal else 1.0
            KpiCard(
                title = "$horizon. Ay Pasif Getiri",
                value = "${ProjectionCalculator.formatTRY(sim.lastMonthNetGain)}/ay",
                sub = "Büyüme: ${String.format("%.2f", multiplier)}x",
                valueColor = BlueAccent,
                modifier = Modifier.weight(1f)
            )
        }

        // Growth Chart Card
        SectionCard(title = "Birikim & Bileşik Getiri Grafiği") {
            GrowthChart(rows = sim.rows)
        }

        // Investment Plan Inputs
        SectionCard(title = "Birikim & Aylık Ekleme Planı") {
            NumericInputField(
                label = "Mevcut Birikim (TL)",
                value = state.initialAmount,
                onValueChange = { viewModel.updateInitialAmount(it) }
            )

            QuickValueRow(
                options = listOf(50_000.0 to "50 B", 100_000.0 to "100 B", 250_000.0 to "250 B", 500_000.0 to "500 B", 1_000_000.0 to "1 M"),
                selectedValue = state.initialAmount,
                onSelect = { viewModel.updateInitialAmount(it) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            NumericInputField(
                label = "Aylık Düzenli Ekleme (TL)",
                value = state.monthlyAdd,
                onValueChange = { viewModel.updateMonthlyAdd(it) }
            )

            QuickValueRow(
                options = listOf(5_000.0 to "5 B", 10_000.0 to "10 B", 20_000.0 to "20 B", 35_000.0 to "35 B", 50_000.0 to "50 B"),
                selectedValue = state.monthlyAdd,
                onSelect = { viewModel.updateMonthlyAdd(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Vade Süresi: ${state.horizonMonths} Ay (${String.format("%.1f", state.horizonMonths / 12.0)} Yıl)",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = NavyDark
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(12 to "1 Yıl", 24 to "2 Yıl", 36 to "3 Yıl (36 Ay)", 60 to "5 Yıl").forEach { (months, label) ->
                    FilterChip(
                        selected = state.horizonMonths == months,
                        onClick = { viewModel.updateHorizonMonths(months) },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSoft,
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }
            Slider(
                value = state.horizonMonths.toFloat(),
                onValueChange = { viewModel.updateHorizonMonths(it.toInt()) },
                valueRange = 1f..60f,
                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NumericInputField(
                    label = "Yıllık Ekleme Artışı (%)",
                    value = state.annualStepUpPct,
                    allowDecimal = true,
                    onValueChange = { viewModel.updateAnnualStepUp(it) },
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    label = "Yıllık Faiz Değişimi (puan)",
                    value = state.annualRateChangePct,
                    allowDecimal = true,
                    allowNegative = true,
                    onValueChange = { viewModel.updateAnnualRateChange(it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Return Basis & Tax Card
        SectionCard(title = "Getiri Bazı & Stopaj") {
            Text("Getiri Hesaplama Bazı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RateBasis.entries.forEach { basis ->
                    FilterChip(
                        selected = state.rateBasis == basis,
                        onClick = { viewModel.updateRateBasis(basis) },
                        label = { Text(basis.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSoft,
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }

            if (state.rateBasis == RateBasis.CUSTOM) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Özel Aylık Getiri: ${ProjectionCalculator.formatPct(state.customMonthlyRatePct)} (~${ProjectionCalculator.formatPct(ProjectionCalculator.monthlyToAnnualPct(state.customMonthlyRatePct), 1)}/yıl)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )
                Slider(
                    value = state.customMonthlyRatePct.toFloat(),
                    onValueChange = { viewModel.updateCustomMonthlyRate(it.toDouble()) },
                    valueRange = 0.5f..5.5f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Stopaj Oranı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaxPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.taxPreset == preset,
                        onClick = { viewModel.updateTaxPreset(preset) },
                        label = { Text(preset.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSoft,
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }

            if (state.taxPreset == TaxPreset.CUSTOM) {
                Spacer(modifier = Modifier.height(8.dp))
                NumericInputField(
                    label = "Özel Stopaj Oranı (%)",
                    value = state.customTaxRatePct,
                    allowDecimal = true,
                    onValueChange = { viewModel.updateCustomTaxRate(it) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun BannerPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    sub: String,
    valueColor: Color,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) EmeraldSoft else Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) EmeraldPrimary.copy(alpha = 0.4f) else SlateBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
            Text(text = sub, fontSize = 11.sp, color = SlateMuted)
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = NavyDark
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun QuickValueRow(
    options: List<Pair<Double, String>>,
    selectedValue: Double,
    onSelect: (Double) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (valNum, label) ->
            val selected = kotlin.math.abs(selectedValue - valNum) < 0.01
            FilterChip(
                selected = selected,
                onClick = { onSelect(valNum) },
                label = { Text(label, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
fun NumericInputField(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    allowDecimal: Boolean = false,
    allowNegative: Boolean = false
) {
    var text by remember {
        mutableStateOf(
            if (allowDecimal) value.toString() else value.toLong().toString()
        )
    }

    LaunchedEffect(value) {
        val parsed = text.replace(',', '.').toDoubleOrNull()
        if (parsed == null || kotlin.math.abs(parsed - value) > 0.001) {
            text = if (allowDecimal) {
                if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
            } else {
                value.toLong().toString()
            }
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { next ->
            val filtered = next.filter { ch ->
                ch.isDigit() ||
                    (allowDecimal && (ch == '.' || ch == ',')) ||
                    (allowNegative && ch == '-')
            }
            text = filtered
            filtered.replace(',', '.').toDoubleOrNull()?.let(onValueChange)
        },
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal || allowNegative) KeyboardType.Decimal else KeyboardType.Number
        ),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp)
    )
}
