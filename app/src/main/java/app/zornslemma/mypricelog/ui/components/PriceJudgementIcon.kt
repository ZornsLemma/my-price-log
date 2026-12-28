package app.zornslemma.mypricelog.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.zornslemma.mypricelog.R
import app.zornslemma.mypricelog.domain.AgeClass
import app.zornslemma.mypricelog.domain.AugmentedPrice
import app.zornslemma.mypricelog.domain.PriceJudgement

@Composable
fun PriceJudgementIcon(augmentedPrice: AugmentedPrice) {
    if (augmentedPrice.ageClass != AgeClass.ANCIENT) {
        when (augmentedPrice.priceJudgement) {
            PriceJudgement.NONE -> {}
            PriceJudgement.GOOD -> GoodPriceIcon()
            PriceJudgement.OK -> OkPriceIcon()
            PriceJudgement.BAD -> BadPriceIcon()
        }
    }
}

// ENHANCE: We use primary/secondary/tertiary for good/OK/bad here. This isn't necessarily ideal
// but it does avoid problem where a fixed green/grey-or-amber/red set of colours clashes with
// a Material You-generated colour scheme.

@Composable
fun GoodPriceIcon() {
    Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = stringResource(R.string.content_description_good_price),
        tint = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun OkPriceIcon() {
    Icon(
        // ENHANCE: Maybe we could have a better icon for this. There is a vague hint of the UK "no
        // entry" road sign about this one which doesn't quite fit with "OK" for me.
        painter = painterResource(R.drawable.baseline_remove_circle_24),
        contentDescription = stringResource(R.string.content_description_ok_price),
        tint = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
fun BadPriceIcon() {
    Icon(
        painter = painterResource(R.drawable.baseline_cancel_24),
        contentDescription = stringResource(R.string.content_description_bad_price),
        tint = MaterialTheme.colorScheme.tertiary,
    )
}
