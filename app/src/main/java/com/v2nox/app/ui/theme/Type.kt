package com.v2nox.app.ui.theme

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.v2nox.app.R

/**
 * Expected variable font filenames in res/font/ for Google Sans Flex.
 * When present, they are automatically loaded with full wght/opsz/GRAD/ROND axes;
 * otherwise the bundled variable Inter font (R.font.inter_variable) is used cleanly.
 */
internal val GoogleSansFlexResNames = listOf("google_sans_flex", "google_sans_flex_variable")

private fun resolveGoogleSansFlexResId(context: Context?): Int {
    if (context == null) return 0
    for (name in GoogleSansFlexResNames) {
        val id = context.resources.getIdentifier(name, "font", context.packageName)
        if (id != 0) return id
    }
    return 0
}

private fun variableFontFamily(
    context: Context?,
    opticalSize: Float,
    grade: Float = 0f,
    roundness: Float = 0f,
): FontFamily {
    val googleSansResId = resolveGoogleSansFlexResId(context)
    val weights = listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
    )
    return if (googleSansResId != 0) {
        FontFamily(
            weights.map { weight ->
                Font(
                    resId = googleSansResId,
                    weight = weight,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(weight.weight),
                        FontVariation.Setting("opsz", opticalSize),
                        FontVariation.Setting("GRAD", grade),
                        FontVariation.Setting("ROND", roundness),
                    ),
                )
            }
        )
    } else {
        FontFamily(
            weights.map { weight ->
                Font(
                    resId = R.font.inter_variable,
                    weight = weight,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(weight.weight),
                        FontVariation.Setting("opsz", opticalSize),
                    ),
                )
            }
        )
    }
}

val Inter: FontFamily = variableFontFamily(context = null, opticalSize = 14f)
private val InterDisplay: FontFamily = variableFontFamily(context = null, opticalSize = 32f)

private fun solaceTextStyle(
    size: Int,
    height: Int,
    weight: FontWeight,
    tracking: Float = 0f,
    family: FontFamily,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = height.sp,
    letterSpacing = tracking.sp,
)

/** Builds the complete 30-style Material 3 Expressive Typography scale (15 standard + 15 Emphasized). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun buildSolaceTypography(context: Context? = null): Typography {
    val bodyFamily = variableFontFamily(context, opticalSize = 14f, grade = 0f, roundness = 0f)
    val displayFamily = variableFontFamily(context, opticalSize = 32f, grade = 0f, roundness = 50f)
    val emphasizedBodyFamily = variableFontFamily(context, opticalSize = 14f, grade = 25f, roundness = 50f)
    val emphasizedDisplayFamily = variableFontFamily(context, opticalSize = 32f, grade = 50f, roundness = 100f)

    val base = Typography(
        fontFamily = bodyFamily,
        displayLarge = solaceTextStyle(57, 64, FontWeight.Bold, -0.5f, displayFamily),
        displayMedium = solaceTextStyle(45, 52, FontWeight.Bold, -0.35f, displayFamily),
        displaySmall = solaceTextStyle(36, 44, FontWeight.Bold, -0.25f, displayFamily),
        headlineLarge = solaceTextStyle(32, 40, FontWeight.Bold, -0.25f, displayFamily),
        headlineMedium = solaceTextStyle(28, 36, FontWeight.Bold, -0.15f, displayFamily),
        headlineSmall = solaceTextStyle(24, 32, FontWeight.SemiBold, 0f, displayFamily),
        titleLarge = solaceTextStyle(22, 28, FontWeight.SemiBold, 0f, displayFamily),
        titleMedium = solaceTextStyle(16, 24, FontWeight.SemiBold, 0.1f, bodyFamily),
        titleSmall = solaceTextStyle(14, 20, FontWeight.SemiBold, 0.1f, bodyFamily),
        bodyLarge = solaceTextStyle(16, 24, FontWeight.Normal, 0.1f, bodyFamily),
        bodyMedium = solaceTextStyle(14, 20, FontWeight.Normal, 0.1f, bodyFamily),
        bodySmall = solaceTextStyle(12, 16, FontWeight.Normal, 0.1f, bodyFamily),
        labelLarge = solaceTextStyle(14, 20, FontWeight.SemiBold, 0.1f, bodyFamily),
        labelMedium = solaceTextStyle(12, 16, FontWeight.SemiBold, 0.2f, bodyFamily),
        labelSmall = solaceTextStyle(11, 16, FontWeight.SemiBold, 0.2f, bodyFamily),
    )

    return base.copy(
        displayLargeEmphasized = base.displayLarge.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
        ),
        displayMediumEmphasized = base.displayMedium.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
        ),
        displaySmallEmphasized = base.displaySmall.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
        ),
        headlineLargeEmphasized = base.headlineLarge.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
        ),
        headlineMediumEmphasized = base.headlineMedium.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.ExtraBold,
        ),
        headlineSmallEmphasized = base.headlineSmall.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.Bold,
        ),
        titleLargeEmphasized = base.titleLarge.copy(
            fontFamily = emphasizedDisplayFamily,
            fontWeight = FontWeight.Bold,
        ),
        titleMediumEmphasized = base.titleMedium.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.Bold,
        ),
        titleSmallEmphasized = base.titleSmall.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.Bold,
        ),
        bodyLargeEmphasized = base.bodyLarge.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyMediumEmphasized = base.bodyMedium.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.SemiBold,
        ),
        bodySmallEmphasized = base.bodySmall.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.SemiBold,
        ),
        labelLargeEmphasized = base.labelLarge.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.Bold,
        ),
        labelMediumEmphasized = base.labelMedium.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.Bold,
        ),
        labelSmallEmphasized = base.labelSmall.copy(
            fontFamily = emphasizedBodyFamily,
            fontWeight = FontWeight.Bold,
        ),
    )
}

val Typography: Typography = buildSolaceTypography(context = null)
