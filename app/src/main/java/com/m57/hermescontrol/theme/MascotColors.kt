package com.m57.hermescontrol.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.m57.hermescontrol.R

internal data class CatCoat(
    @DrawableRes val open: Int,
    @DrawableRes val closed: Int,
)

// Saved bot choices depend on this order.
internal val CatCoats =
    listOf(
        CatCoat(R.drawable.cat_hermes, R.drawable.cat_hermes_closed),
        CatCoat(R.drawable.cat_ginger, R.drawable.cat_ginger_closed),
        CatCoat(R.drawable.cat_tuxedo, R.drawable.cat_tuxedo_closed),
        CatCoat(R.drawable.cat_blue, R.drawable.cat_blue_closed),
        CatCoat(R.drawable.cat_calico, R.drawable.cat_calico_closed),
        CatCoat(R.drawable.cat_siamese, R.drawable.cat_siamese_closed),
        CatCoat(R.drawable.cat_strawberry, R.drawable.cat_strawberry_closed),
        CatCoat(R.drawable.cat_mint, R.drawable.cat_mint_closed),
        CatCoat(R.drawable.cat_lavender, R.drawable.cat_lavender_closed),
        CatCoat(R.drawable.cat_brown, R.drawable.cat_brown_closed),
    )

internal val CatSparkle = Color(0xFFF4C24E)
internal val CatWave = Color(0xFF7AA5E6)
internal val CatZ = Color(0xFF8A90A0)
