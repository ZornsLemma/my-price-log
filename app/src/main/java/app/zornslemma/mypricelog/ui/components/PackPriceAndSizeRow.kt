package app.zornslemma.mypricelog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.domain.MeasurementUnit
import app.zornslemma.mypricelog.domain.Quantity
import app.zornslemma.mypricelog.domain.UnitPrice
import app.zornslemma.mypricelog.ui.common.AsyncOperationStatus
import app.zornslemma.mypricelog.ui.storePriceGridGutterWidth
import app.zornslemma.mypricelog.ui.storePriceGridLeftColumnWeight
import app.zornslemma.mypricelog.ui.storePriceGridRightColumnWeight

@Composable
fun PackPriceAndSizeRow(
    price: Double,
    count: Long,
    quantity: Quantity,
    unitPriceDenominator: MeasurementUnit,
    onUnitPriceDenominatorChange: (MeasurementUnit) -> Unit,
    dataSet: DataSet,
    asyncOperationStatus: AsyncOperationStatus,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(storePriceGridGutterWidth),
    ) {
        LabeledItem(
            label = stringResource(R.string.label_shelf_price),
            modifier = Modifier.weight(storePriceGridLeftColumnWeight),
        ) {
            PriceForQuantity(dataSet, price, count, quantity)
        }

        UnitPriceField(
            unitPrice =
                UnitPrice.calculate(price, count, quantity).withDenominator(unitPriceDenominator),
            dataSet = dataSet,
            enabled = true,
            modifier = Modifier.weight(storePriceGridRightColumnWeight),
            onItemSelected = onUnitPriceDenominatorChange,
        )
    }
}
