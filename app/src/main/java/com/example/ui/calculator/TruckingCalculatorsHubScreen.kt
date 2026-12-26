package com.example.ui.calculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ParsedEarningDraft
import com.example.data.CarrierInvoiceProfile
import com.example.data.CostCalculatorQuoteHandoff
import com.example.data.Expense
import com.example.data.LedgerPeriodMode
import com.example.data.Truck
import com.example.data.TruckingCostProfile
import com.example.ui.fuel.FuelCalculatorScreen
import com.example.ui.quote.LoadQuoteScreen
import com.example.viewmodel.FleetUiData

enum class CalculatorHubMode(val label: String) {
    COST_CPM("Cost / Mi"),
    LOAD_QUOTE("Load Quote"),
    FUEL_MPG("Fuel MPG"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckingCalculatorsHubScreen(
    data: FleetUiData,
    activeMode: CalculatorHubMode,
    onSelectMode: (CalculatorHubMode) -> Unit,
    savedCostProfile: TruckingCostProfile,
    carrierProfile: CarrierInvoiceProfile,
    isSaving: Boolean,
    onSaveCostProfile: (TruckingCostProfile) -> Unit,
    onSelectPeriodMode: (LedgerPeriodMode) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleAllTime: () -> Unit,
    onSelectTruckFilter: (String?) -> Unit,
    onAcceptAndLogLoad: (ParsedEarningDraft) -> Unit,
    onSaveCalculatedFuelExpense: (Expense) -> Unit,
    onLogFuelForTruck: (Truck) -> Unit,
    onAddTruckClick: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var quoteHandoff by remember { mutableStateOf<CostCalculatorQuoteHandoff?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("trucking_calculators_hub"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Unified 3-mode Trucking Calculator Switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calculators_hub_switcher"),
            ) {
                CalculatorHubMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = activeMode == mode,
                        onClick = { onSelectMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = CalculatorHubMode.entries.size,
                        ),
                        icon = {
                            Icon(
                                imageVector = when (mode) {
                                    CalculatorHubMode.COST_CPM -> Icons.Rounded.Calculate
                                    CalculatorHubMode.LOAD_QUOTE -> Icons.Rounded.Route
                                    CalculatorHubMode.FUEL_MPG -> Icons.Rounded.LocalGasStation
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("calc_hub_mode_${mode.name.lowercase()}"),
                    ) {
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeMode) {
                CalculatorHubMode.COST_CPM -> TruckingCostCalculatorScreen(
                    data = data,
                    savedProfile = savedCostProfile,
                    carrierProfile = carrierProfile,
                    onSaveProfile = onSaveCostProfile,
                    onUseInLoadQuote = { handoff ->
                        quoteHandoff = handoff
                        onSelectMode(CalculatorHubMode.LOAD_QUOTE)
                        onShowMessage("Loaded custom CPM into Load Quote Evaluator")
                    },
                    onShowMessage = onShowMessage,
                )

                CalculatorHubMode.LOAD_QUOTE -> LoadQuoteScreen(
                    data = data,
                    onSelectPeriodMode = onSelectPeriodMode,
                    onPreviousPeriod = onPreviousPeriod,
                    onNextPeriod = onNextPeriod,
                    onToggleAllTime = onToggleAllTime,
                    onSelectTruckFilter = onSelectTruckFilter,
                    onAcceptAndLogLoad = onAcceptAndLogLoad,
                    onShowMessage = onShowMessage,
                    externalCostHandoff = quoteHandoff,
                )

                CalculatorHubMode.FUEL_MPG -> FuelCalculatorScreen(
                    data = data,
                    isSaving = isSaving,
                    onPreviousMonth = onPreviousPeriod,
                    onNextMonth = onNextPeriod,
                    onToggleAllTime = onToggleAllTime,
                    onSelectPeriodMode = onSelectPeriodMode,
                    onSaveCalculatedFuelExpense = onSaveCalculatedFuelExpense,
                    onLogFuelForTruck = onLogFuelForTruck,
                    onAddTruckClick = onAddTruckClick,
                )
            }
        }
    }
}
