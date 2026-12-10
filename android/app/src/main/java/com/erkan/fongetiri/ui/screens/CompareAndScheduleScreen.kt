package com.erkan.fongetiri.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erkan.fongetiri.domain.ProjectionCalculator
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.FundComparisonItem
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.model.MonthRow
import com.erkan.fongetiri.model.SimulationResult
import com.erkan.fongetiri.ui.theme.BlueAccent
import com.erkan.fongetiri.ui.theme.EmeraldPrimary
import com.erkan.fongetiri.ui.theme.EmeraldSoft
import com.erkan.fongetiri.ui.theme.NavyDark
import com.erkan.fongetiri.ui.theme.SlateBorder
import com.erkan.fongetiri.ui.theme.SlateMuted

@Composable
fun CompareAndScheduleScreen(
    state: FundUiState,
    sim: SimulationResult,
    comparison: List<FundComparisonItem>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAllMonths by remember { mutableStateOf(false) }

    val maxNet = comparison.maxOfOrNull { it.finalNet }?.coerceAtLeast(1.0) ?: 1.0
    val visibleRows = remember(sim.rows, showAllMonths) {
        if (showAllMonths) {
            sim.rows
        } else {
            sim.rows.filter { it.month <= 3 || it.month % 6 == 0 || it.month == sim.rows.size }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Banka Fonları Karşılaştırması (${state.horizonMonths} Ay Sonu)") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    comparison.forEach { item ->
                        val isActive = if (state.mode == CalculationMode.SINGLE) {
                            state.selectedFundId == item.fund.id
                        } else {
                            (state.weights[item.fund.id] ?: 0.0) > 0.0
                        }
                        ComparisonBarItem(
                            item = item,
                            maxNet = maxNet,
                            isActive = isActive
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ay-Ay Fon Durumu",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyDark
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showAllMonths = !showAllMonths }) {
                        Text(
                            text = if (showAllMonths) "Özet" else "Tümü (${sim.rows.size})",
                            fontSize = 12.sp
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val csv = ProjectionCalculator.buildCsvExport(sim.rows)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "FonGetiri ${state.horizonMonths} Aylık Projeksiyon")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Projeksiyon Tablosunu Paylaş"))
                        }
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paylaş / CSV", fontSize = 12.sp)
                    }
                }
            }
        }

        items(visibleRows, key = { it.month }) { row ->
            MonthScheduleCard(row = row)
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ComparisonBarItem(
    item: FundComparisonItem,
    maxNet: Double,
    isActive: Boolean
) {
    val totalFraction = (item.finalNet / maxNet).toFloat().coerceIn(0f, 1f)
    val principalFraction = (item.totalPrincipal / maxNet).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) EmeraldSoft else Color(0xFFF8FAFC))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.fund.code} · ${item.fund.bank}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyDark
                )
                Text(
                    text = "Aylık ${ProjectionCalculator.formatPct(item.effectiveMonthlyRatePct)} · ${if (item.fund.tefasOpen) "TEFAS" else "Banka İçi"}",
                    fontSize = 11.sp,
                    color = SlateMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ProjectionCalculator.formatTRY(item.finalNet),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NavyDark
                )
                Text(
                    text = "+${ProjectionCalculator.formatTRY(item.finalNetProfit)} net kâr",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldPrimary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SlateBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(totalFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(EmeraldPrimary)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(principalFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF93C5FD))
            )
        }
    }
}

@Composable
private fun MonthScheduleCard(row: MonthRow) {
    val isYearMilestone = row.month % 12 == 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isYearMilestone) EmeraldSoft else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isYearMilestone) EmeraldPrimary.copy(alpha = 0.45f) else SlateBorder
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isYearMilestone) "${row.month}. Ay (${row.month / 12}. Yıl) · ${row.dateLabel}"
                    else "${row.month}. Ay · ${row.dateLabel}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyDark
                )
                Text(
                    text = ProjectionCalculator.formatTRY(row.netBalance),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            HorizontalDivider(color = SlateBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Ekleme: +${ProjectionCalculator.formatTRY(row.addition)}", fontSize = 11.sp, color = SlateMuted)
                Text("Brüt Kâr: +${ProjectionCalculator.formatTRY(row.grossGain)}", fontSize = 11.sp, color = BlueAccent, fontWeight = FontWeight.SemiBold)
                Text("Stopaj: -${ProjectionCalculator.formatTRY(row.cumulativeTax)}", fontSize = 11.sp, color = SlateMuted)
            }
        }
    }
}
