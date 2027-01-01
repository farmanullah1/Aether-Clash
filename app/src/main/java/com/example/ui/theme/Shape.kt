package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import com.example.model.CardShapeStyle

fun shapesFor(
    style: CardShapeStyle = CardShapeStyle.TACTICAL,
    cornerScale: Float = 1.0f
): Shapes {
    val s = cornerScale.coerceIn(0.5f, 1.5f)
    return Shapes(
        extraSmall = RoundedCornerShape((style.xsDp * s).dp),
        small = RoundedCornerShape((style.smDp * s).dp),
        medium = RoundedCornerShape((style.mdDp * s).dp),
        large = RoundedCornerShape((style.lgDp * s).dp),
        extraLarge = RoundedCornerShape((style.xlDp * s).dp)
    )
}

val AetherShapes: Shapes = shapesFor()
