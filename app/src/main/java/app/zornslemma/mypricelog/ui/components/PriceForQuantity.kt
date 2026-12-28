package app.zornslemma.mypricelog.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.data.DataSet
import app.zornslemma.mypricelog.domain.Quantity
import app.zornslemma.mypricelog.ui.common.formatPrice

@Composable
fun PriceForQuantity(
    dataSet: DataSet,
    price: Double,
    count: Long,
    quantity: Quantity,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    color: Color = Color.Unspecified,
    textDecoration: TextDecoration? = null,
) {
    val context = LocalContext.current

    val formattedPrice = formatPrice(price, dataSet, LocalConfiguration.current.locales[0])
    val formattedMeasure = quantity.toDisplayString(context, LocalConfiguration.current.locales[0])
    Text(
        modifier = modifier,
        textAlign = textAlign,
        color = color,
        textDecoration = textDecoration,
        text =
            if (count == 1L) {
                stringResource(
                    R.string.message_price_for_quantity,
                    formattedPrice,
                    formattedMeasure,
                )
            } else {
                stringResource(
                    R.string.message_price_for_count_quantity,
                    formattedPrice,
                    count,
                    formattedMeasure,
                )
            },
    )
}
