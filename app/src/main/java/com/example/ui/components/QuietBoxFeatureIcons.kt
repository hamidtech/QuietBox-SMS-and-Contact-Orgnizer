package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R

/** Built-in inbox categories have themed glyphs. Custom categories use the tag. */
@DrawableRes
internal fun categoryFeatureIcon(id: String): Int = when (id) {
    "bank" -> R.drawable.qb_feature_banking
    "operator" -> R.drawable.qb_feature_operator
    "store" -> R.drawable.qb_feature_shopping
    "promotions" -> R.drawable.qb_feature_promotions
    "spam" -> R.drawable.qb_feature_spam
    else -> R.drawable.qb_feature_category_badge
}
