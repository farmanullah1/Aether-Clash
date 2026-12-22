package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.FighterSpec
import com.example.model.StageSpec

val FighterSpec.accentColor: Color
    get() = Color(accentColorArgb)

val StageSpec.badgeColor: Color
    get() = Color(badgeColorArgb)
