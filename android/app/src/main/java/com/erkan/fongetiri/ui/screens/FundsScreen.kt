package com.erkan.fongetiri.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erkan.fongetiri.domain.ProjectionCalculator
import com.erkan.fongetiri.model.CalculationMode
import com.erkan.fongetiri.model.Fund
import com.erkan.fongetiri.model.FundUiState
import com.erkan.fongetiri.ui.theme.BlueSoft
import com.erkan.fongetiri.ui.theme.EmeraldPrimary
import com.erkan.fongetiri.ui.theme.EmeraldSoft
import com.erkan.fongetiri.ui.theme.NavyDark
import com.erkan.fongetiri.ui.theme.SlateBorder
import com.erkan.fongetiri.ui.theme.SlateMuted
import com.erkan.fongetiri.ui.theme.TefasAmberBg
import com.erkan.fongetiri.ui.theme.TefasAmberText
import com.erkan.fongetiri.ui.theme.TefasGreenBg
import com.erkan.fongetiri.ui.theme.TefasGreenText
import com.erkan.fongetiri.viewmodel.FundViewModel

@Composable
fun FundsScreen(
    state: FundUiState,
    viewModel: FundViewModel,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Yatırım Modu & Fon Listesi",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyDark
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = state.mode == CalculationMode.SINGLE,
                            onClick = { viewModel.setMode(CalculationMode.SINGLE) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("Tek Fon Seçimi")
                        }
                        SegmentedButton(
                            selected = state.mode == CalculationMode.PORTFOLIO,
                            onClick = { viewModel.setMode(CalculationMode.PORTFOLIO) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("Karma Portföy")
                        }
                    }

                    if (state.mode == CalculationMode.PORTFOLIO) {
                        val totalWeight = state.funds.sumOf { state.weights[it.id] ?: 0.0 }
                        val isExact = kotlin.math.abs(totalWeight - 100.0) < 0.01
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isExact) BlueSoft else Color(0xFFFEF2F2))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Toplam Portföy Payı",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isExact) NavyDark else Color(0xFF991B1B)
                            )
                            Text(
                                text = if (isExact) "%100" else "%${totalWeight.toInt()} (Orantılı normalize edilir)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isExact) EmeraldPrimary else Color(0xFF991B1B)
                            )
                        }
                    }
                }
            }

            items(state.funds, key = { it.id }) { fund ->
                val isSelected = if (state.mode == CalculationMode.SINGLE) {
                    state.selectedFundId == fund.id
                } else {
                    (state.weights[fund.id] ?: 0.0) > 0.0
                }

                FundItemCard(
                    fund = fund,
                    state = state,
                    isSelected = isSelected,
                    weight = state.weights[fund.id] ?: 0.0,
                    onClick = { viewModel.selectFund(fund.id) },
                    onRateEdit = { newRate -> viewModel.updateFundMonthlyRate(fund.id, newRate) },
                    onWeightChange = { newWeight -> viewModel.setWeight(fund.id, newWeight) },
                    onDelete = if (fund.isCustom) {
                        { viewModel.deleteCustomFund(fund.id) }
                    } else null
                )
            }

            item {
                Spacer(modifier = Modifier.height(74.dp))
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Özel Fon Ekle")
        }
    }

    if (showAddDialog) {
        AddCustomFundDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { code, bank, name, monthly, annual, tefasOpen, fee ->
                viewModel.addCustomFund(code, bank, name, monthly, annual, tefasOpen, fee)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun FundItemCard(
    fund: Fund,
    state: FundUiState,
    isSelected: Boolean,
    weight: Double,
    onClick: () -> Unit,
    onRateEdit: (Double) -> Unit,
    onWeightChange: (Double) -> Unit,
    onDelete: (() -> Unit)?
) {
    val activeMonthly = ProjectionCalculator.getEffectiveMonthlyRate(fund, state)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) EmeraldSoft else Color.White
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) EmeraldPrimary else SlateBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(fund.badgeColorHex))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = fund.code,
                            color = if (fund.code == "VK6") NavyDark else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    Column {
                        Text(
                            text = fund.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyDark
                        )
                        Text(
                            text = "${fund.bank} · Yön. Ücreti: ${ProjectionCalculator.formatPct(fund.fee)}",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (fund.tefasOpen) TefasGreenBg else TefasAmberBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (fund.tefasOpen) "TEFAS Açık" else "Banka İçi",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (fund.tefasOpen) TefasGreenText else TefasAmberText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "1 Aylık: ${ProjectionCalculator.formatPct(fund.monthly1m)}",
                    fontSize = 12.sp,
                    color = NavyDark,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "1 Yıllık: ${ProjectionCalculator.formatPct(fund.annual1y)}",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
                Text(
                    text = "Baz: ${ProjectionCalculator.formatPct(activeMonthly)}/ay",
                    fontSize = 12.sp,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NumericInputField(
                    label = "Aylık Getiri (%)",
                    value = fund.monthly1m,
                    allowDecimal = true,
                    onValueChange = onRateEdit,
                    modifier = Modifier.weight(1f)
                )

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Fonu Sil",
                            tint = Color(0xFFDC2626)
                        )
                    }
                }
            }

            if (state.mode == CalculationMode.PORTFOLIO) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Portföy Ağırlığı: %${weight.toInt()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
                Slider(
                    value = weight.toFloat(),
                    onValueChange = { onWeightChange((it / 5f).toInt() * 5.0) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun AddCustomFundDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Double, Double, Boolean, Double) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("2.85") }
    var annual by remember { mutableStateOf("44.50") }
    var fee by remember { mutableStateOf("1.00") }
    var tefasOpen by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Fon Ekle", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 8) code = it.uppercase() },
                    label = { Text("Fon Kodu (Örn: ZPP)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text("Banka / Kurum") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Fon Adı") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthly,
                        onValueChange = { monthly = it },
                        label = { Text("1 Ay %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = annual,
                        onValueChange = { annual = it },
                        label = { Text("1 Yıl %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("Yönetim Ücreti (%/yıl)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = tefasOpen, onCheckedChange = { tefasOpen = it })
                    Text("TEFAS'ta İşlem Görüyor", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isNotBlank() && name.isNotBlank()) {
                        onAdd(
                            code,
                            bank,
                            name,
                            monthly.replace(',', '.').toDoubleOrNull() ?: 2.85,
                            annual.replace(',', '.').toDoubleOrNull() ?: 44.50,
                            tefasOpen,
                            fee.replace(',', '.').toDoubleOrNull() ?: 1.0
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
