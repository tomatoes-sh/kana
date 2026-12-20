package app.kana.learn.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Gate 2 Single Source of Truth for Spacing, Sizes, Concentric Radii, Alphas,
 * and Japanese Study-Plate Glyph Scale (`Kana v4.0.0`).
 * Motion timings/curves and Tactile 3D button tones live in `KanaMotionTokens.kt`.
 * Zero hex literals here: all color values live strictly in KanaPalette (`Theme.kt`).
 */
object KanaSpacing {
    val none: Dp = 0.dp
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val smPlus: Dp = 10.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val section: Dp = 28.dp

    val minTouchTarget: Dp = 48.dp
    val puckDiameter: Dp = 74.dp
    val puckHalfDiameter: Dp = 37.dp
    val puckHalfTotalHeight: Dp = 40.dp
    val splashHaloDiameter: Dp = 148.dp
    val splashCastSize: Dp = 102.dp
    val hankoDefaultSize: Dp = 56.dp
    val iconStandard: Dp = 24.dp
    val iconNav: Dp = 22.dp
    val iconSm: Dp = 16.dp
    val closeGlyphSize: Dp = 18.dp
    val chipPillHeight: Dp = 34.dp
    val badgeHeroWell: Dp = 60.dp
    val badgeSlotThumb: Dp = 46.dp
    val badgeTileMinHeight: Dp = 106.dp
    val stickerThumb: Dp = 52.dp
    val darumaTrackThumb: Dp = 40.dp
    val darumaCardWidth: Dp = 104.dp
    val strokeCanvasHeight: Dp = 144.dp
    val lookalikeCanvasDefaultHeight: Dp = 152.dp
    val lookalikeGlyphHeaderInset: Dp = 34.dp
    val strokePadMin: Dp = 240.dp
    val strokePadMax: Dp = 312.dp
    val strokeGuideWidth: Dp = 5.dp
    val strokeInkWidth: Dp = 12.dp
    val strokeDotRadius: Dp = 6.dp
    val clearButtonMinWidth: Dp = 88.dp
    val flagRibbonRadius: Dp = 6.dp
    val scrollEdgeApronSm: Dp = 14.dp
    val searchTopClearance: Dp = 64.dp
    val searchBottomClearance: Dp = 108.dp
    val searchHeaderApron: Dp = 98.dp
    val mixupDividerInset: Dp = 100.dp
    val trackDividerInset: Dp = 64.dp
    val importShimmerHeight: Dp = 64.dp
    val errorArtHeight: Dp = 120.dp
    val gojuonCellMinHeight: Dp = 52.dp
    val quickChipMinWidth: Dp = 64.dp
    val buttonTallHeight: Dp = 52.dp
    val pathRowHeight: Dp = 118.dp
    val pathActiveRowHeight: Dp = 152.dp
    val pathRowHeightAx: Dp = 152.dp
    val pathActiveRowHeightAx: Dp = 188.dp
    val pathMedallionCenterY: Dp = 52.dp
    val pathActiveMedallionCenterY: Dp = 84.dp
    val pathCopyOffsetFromCenter: Dp = 50.dp
    val pathCopyMinWidth: Dp = 128.dp
    val pathCopyTopOffset: Dp = 20.dp
    val pathActiveCopyTopOffset: Dp = 52.dp
    val pathSpineStroke: Dp = 3.dp
    val pathTooltipTopPad: Dp = 8.dp
    val pathTooltipBobUp: Dp = (-3).dp
    val pathTooltipBobDown: Dp = 4.dp
    val pathHankoBadge: Dp = 28.dp
    val pathGateBarHeight: Dp = 8.dp
    val milestoneHeroHeight: Dp = 164.dp
    val progressBarLesson: Dp = 10.dp
    val progressTipPulse: Dp = 20.dp
    val burstMicroSize: Dp = 72.dp
    val burstStreakSize: Dp = 88.dp
    val contrastCardMinHeight: Dp = 116.dp
    val glyphKeycapMinHeight: Dp = 78.dp
    val textKeycapMinHeight: Dp = 64.dp
    val audioHeroOrbSize: Dp = 104.dp
    val reviewCardTopInset: Dp = 62.dp
    val flagRibbonWidth: Dp = 16.dp
    val flagRibbonHeight: Dp = 26.dp
    val masteryRingSize: Dp = 84.dp
    val masteryRingSizeAx: Dp = 128.dp
    val masteryRingStroke: Dp = 7.dp
    val statsStageBarHeight: Dp = 10.dp
    val bucketUnderlineWidth: Dp = 28.dp
    val bucketUnderlineHeight: Dp = 3.dp
    val dotBadgeSize: Dp = 7.dp
    val navBarHeight: Dp = 62.dp
    val navBarHeightAx: Dp = 74.dp
    val navInsetPad: Dp = 5.dp
    val navBottomClearance: Dp = 124.dp
    val navScrollApronExtra: Dp = 38.dp
    val topHeaderBarHeight: Dp = 56.dp
    val topHeaderClearance: Dp = 62.dp
    val topScrollApron: Dp = 116.dp
    val castAvatarCompact: Dp = 56.dp
    val castAvatarCard: Dp = 72.dp
    val castAvatarHero: Dp = 96.dp
    val castAvatarEmpty: Dp = 116.dp
    val bentoMinHeight: Dp = 104.dp
    val audioChipMinHeight: Dp = 60.dp
    val emblemTileSize: Dp = 44.dp
    val emblemInlineSize: Dp = 34.dp
    val searchIconBox: Dp = 36.dp
    val companionCardWidth: Dp = 86.dp
    val wakeBarHeightHome: Dp = 18.dp
    val wakeBarHeightSettings: Dp = 24.dp
    val progressBarThin: Dp = 6.dp
    val skeletonBarHeight: Dp = 16.dp
    val skeletonTitleHeight: Dp = 28.dp
    val skeletonCardHeight: Dp = 216.dp
    val skeletonRowHeight: Dp = 128.dp
    val gradeButtonMinHeight: Dp = 60.dp
    val inlineIconSize: Dp = 20.dp
    val hairline: Dp = 0.5.dp
    val strokeStandard: Dp = 1.dp
    val strokeDangerBanner: Dp = 1.5.dp
    val strokeActive: Dp = 2.dp
    val hairlineTextInset: Dp = 56.dp
    val hairlineEmblemInset: Dp = 68.dp

    val bevelLipButton: Dp = 4.dp
    val bevelLipKeycap: Dp = 3.dp
    val bevelLipPuck: Dp = 6.dp
}

object KanaRadii {
    val micro: Dp = 4.dp
    val badge: Dp = 8.dp
    val control: Dp = 14.dp
    val keycap: Dp = 16.dp
    val card: Dp = 20.dp
    val sheet: Dp = 24.dp
    val pill: Dp = 999.dp

    /**
     * Exact call-site concentric corner radius: r_inner = max(0.dp, r_outer - exactPadding).
     * Always pass the exact same KanaSpacing token used on the outer container's padding.
     */
    fun concentric(outer: Dp, padding: Dp): Dp = (outer - padding).coerceAtLeast(KanaSpacing.none)
}

object KanaAlphas {
    const val disabledFill: Float = 0.45f
    const val disabledText: Float = 0.55f
    const val modalScrim: Float = 0.72f
    const val reduceMotionPressShift: Float = 0.16f
    const val accessibilityFontScaleThreshold: Float = 1.30f
    const val specularLight: Float = 0.34f
    const val specularDark: Float = 0.14f
    const val peekCardText: Float = 0.34f
    const val dividerScrollFactor: Float = 0.70f
    const val skeletonLow: Float = 0.55f
    const val skeletonStatic: Float = 0.85f
    const val pulseRingStart: Float = 0.85f
    const val candyFacetTint: Float = 0.42f
    const val candySpecular: Float = 0.72f
    const val candyGlossBright: Float = 0.84f
    const val hankoWash: Float = 0.10f
    const val hankoInnerStroke: Float = 0.55f
    const val duotoneIcon: Float = 0.16f
    const val duotoneIconSoft: Float = 0.14f
    const val chevronMuted: Float = 0.72f
    const val softBadgeWell: Float = 0.65f
    const val spineCompleted: Float = 0.85f
    const val gateMinProgress: Float = 0.05f
    const val lessonStageDim: Float = 0.16f
    const val flagInactive: Float = 0.35f
    const val strokeGuideWater: Float = 0.14f
    const val strokeGuideMuted: Float = 0.34f
    const val strokeGuideActive: Float = 0.62f
    const val tilePlaceholder: Float = 0.50f
    const val pairScaleMatch: Float = 1.03f
    const val pairScaleDone: Float = 0.94f
}

/**
 * Dedicated Japanese study-plate glyph typography (strictly for kana/kanji specimens on opaque StudyPlate).
 * Kept separate from KanaType's locked 4-size UI chrome scale (32/22/16/13sp).
 */
object KanaStudyGlyphType {
    val strokeGuide: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 156.sp, lineHeight = 164.sp)
    val heroXl: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 104.sp, lineHeight = 114.sp)
    val hero: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 96.sp, lineHeight = 104.sp)
    val heroLg: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 84.sp, lineHeight = 94.sp)
    val heroMd: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 68.sp, lineHeight = 76.sp)
    val romajiHero: TextStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 58.sp, lineHeight = 66.sp)
    val wordLg: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 60.sp)
    val wordMd: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 50.sp)
    val preview: TextStyle = TextStyle(fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp)
    val tile: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp)
    val pair: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp)
    val sentencePrompt: TextStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 23.sp, lineHeight = 32.sp)
    val cell: TextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp)
    val rubyInline: TextStyle = TextStyle(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp)
}
