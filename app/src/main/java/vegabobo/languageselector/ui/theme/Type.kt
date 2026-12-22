package vegabobo.languageselector.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp

private val BaseTypography = Typography()

/** High-quality line breaking: lines are filled and the last one is kept from ending on one or two characters. */
private val Balanced =
    LineBreak(LineBreak.Strategy.HighQuality, LineBreak.Strictness.Strict, LineBreak.WordBreak.Default)

/** Material 3 type scale with Morphe's body line and CJK-friendly line heights (ported from DroidCar). */
val Typography =
    BaseTypography.copy(
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp,
            lineBreak = Balanced,
        ),
        bodyMedium = BaseTypography.bodyMedium.copy(lineHeight = 21.sp, lineBreak = Balanced),
        bodySmall = BaseTypography.bodySmall.copy(lineHeight = 18.sp, lineBreak = Balanced),
        titleMedium = BaseTypography.titleMedium.copy(lineBreak = Balanced),
        titleSmall = BaseTypography.titleSmall.copy(lineBreak = Balanced),
        labelLarge = BaseTypography.labelLarge.copy(lineBreak = Balanced),
        labelMedium = BaseTypography.labelMedium.copy(lineBreak = Balanced),
    )
