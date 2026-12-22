/*
 * UI kit ported from DroidCar (ezn24/DroidCar, phone/ui: Foundation.kt, SettingComponents.kt, FloatingPillBar.kt),
 * which in turn ports Morphe Manager (GPL-3.0), https://github.com/MorpheApp/morphe-manager.
 * Adapted for Language Selector: vector icons, no haze blur (solid glass), rows shaped by first / last.
 */
@file:Suppress("ktlint:standard:function-naming", "ktlint:standard:property-naming")

package vegabobo.languageselector.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/** Sizes and spacing shared by every screen (Morphe's Defaults). */
object Defaults {
    val CornerSmall = 8.dp
    val CornerMedium = 12.dp
    val CornerLarge = 16.dp
    val CornerLargeIncreased = 20.dp
    val CornerExtraLarge = 28.dp
    val IconSize = 24.dp
    val MinTouchTarget = 48.dp
    val TallTouchTarget = 52.dp
    val PillHeight = 36.dp
    val PillShape = RoundedCornerShape(50)
    val ContentMaxWidth = 560.dp
    val SpaceSmall = 8.dp
    val SpaceMedium = 12.dp
    val SpaceLarge = 16.dp
    val SpaceExtraLarge = 24.dp
    const val DISABLED_ALPHA = 0.38f
}

/** Gap between the members of a connected group. */
val SegmentGap = 3.dp

// ---- Colours ----

/** Whether the theme in use is dark, read from its background. */
@Composable
@ReadOnlyComposable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Fill of every card (Morphe cardFill). */
@Composable
@ReadOnlyComposable
fun cardFill(): Color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)

/** Hairline of a card: the outline at low alpha, so cards hold apart from a black background too. */
@Composable
fun cardBorder(): BorderStroke =
    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkTheme()) 0.5f else 0.7f))

// ---- Press feedback (Morphe PressFeedback.kt) ----

/** How far a control sinks while held, shared so every button pushes back the same. */
const val PressedScale = 0.97f
private const val PressedCornerScale = 0.5f

@Composable
fun rememberPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = PressedScale,
): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press_scale",
    )
}

/** Sinks the node while [interactionSource] reports a press, read in the layer so holding only repaints. */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = PressedScale,
): Modifier {
    val scale = rememberPressScale(interactionSource, enabled, pressedScale)
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** [shape] with its corners rounding down while pressed, so the button answers with its outline too. */
@Composable
fun rememberPressShape(
    interactionSource: InteractionSource,
    shape: Shape,
    enabled: Boolean = true,
): Shape {
    val pressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (enabled && pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "press_progress",
    )
    return remember(shape, progress) { shape.pressed(progress) }
}

fun Shape.pressed(progress: Float): Shape {
    if (this !is CornerBasedShape || progress == 0f) return this
    val scale = lerp(1f, PressedCornerScale, progress)
    return copy(
        topStart = ScaledCornerSize(topStart, scale),
        topEnd = ScaledCornerSize(topEnd, scale),
        bottomEnd = ScaledCornerSize(bottomEnd, scale),
        bottomStart = ScaledCornerSize(bottomStart, scale),
    )
}

private data class ScaledCornerSize(
    val base: CornerSize,
    val scale: Float,
) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = base.toPx(shapeSize, density) * scale
}

/** [onClick] preceded by a key-press haptic tick. */
@Composable
fun rememberHapticClick(onClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    return remember(view, onClick) {
        {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        }
    }
}

/** Clickable on [shape]: clipped, rippled, sinking and with a haptic tick, the way every Morphe control answers. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressClickable(
    shape: Shape,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressedShape = rememberPressShape(source, shape, enabled)
    val click = rememberHapticClick(onClick)
    val view = LocalView.current
    return this
        .pressScale(source, enabled)
        .clip(pressedShape)
        .combinedClickable(
            interactionSource = source,
            indication = ripple(),
            enabled = enabled,
            role = role,
            onLongClick = onLongClick?.let { long ->
                {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    long()
                }
            },
            onClick = click,
        )
}

// ---- Connected shapes (Morphe ConnectedShapes.kt) ----

private val InnerCorner = CornerSize(4.dp)

/** Shapes of the members of a connected group: outer corners on the group's edges, nearly square where two meet. */
@Immutable
class ConnectedShapes private constructor(outer: CornerSize) {
    private val single = RoundedCornerShape(outer)
    val top = RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = InnerCorner, bottomEnd = InnerCorner)
    val middle = RoundedCornerShape(InnerCorner)
    val bottom = RoundedCornerShape(topStart = InnerCorner, topEnd = InnerCorner, bottomStart = outer, bottomEnd = outer)

    fun inColumn(first: Boolean, last: Boolean): RoundedCornerShape =
        when {
            first && last -> single
            first -> top
            last -> bottom
            else -> middle
        }

    companion object {
        val Card = ConnectedShapes(CornerSize(Defaults.CornerLargeIncreased))
    }
}

// ---- Cards and rows (Morphe SettingComponents.kt) ----

/** Base card: [cardFill] surface, outlined, clickable with Morphe's press answer when [onClick] is set. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Defaults.CornerLarge),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    color: Color = cardFill(),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.pressClickable(shape, enabled, onLongClick = onLongClick, onClick = onClick)
                else Modifier,
            ),
        shape = shape,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = cardBorder(),
        content = content,
    )
}

/** A card that is a member of a connected group: [first] / [last] pick its corners. */
@Composable
fun SegmentCard(
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    SurfaceCard(
        modifier = modifier.padding(top = if (first) 0.dp else SegmentGap),
        shape = ConnectedShapes.Card.inColumn(first, last),
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        content = content,
    )
}

/** Title over a section, lighter than the cards below so they carry the weight. */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Defaults.SpaceLarge, end = Defaults.SpaceSmall, top = Defaults.SpaceLarge, bottom = Defaults.SpaceSmall)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke(this)
    }
}

/** Large page title with an optional mark in front. */
@Composable
fun PageHeading(text: String, modifier: Modifier = Modifier, mark: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = Defaults.SpaceExtraLarge, bottom = Defaults.SpaceMedium)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium),
    ) {
        mark?.invoke()
        Text(
            keepTail(text),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 24dp icon in the primary colour (Morphe ThemedIcon). */
@Composable
fun ThemedIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = Defaults.IconSize,
    tint: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String? = null,
) {
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}

@Composable
fun ForwardChevron(tint: Color = MaterialTheme.colorScheme.primary) {
    ThemedIcon(Icons.Outlined.ChevronRight, tint = tint, size = 22.dp)
}

/** Icon, title over a description, and a trailing slot (Morphe IconTextRow). */
@Composable
fun IconTextRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    singleLineTitle: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceMedium + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                keepTail(title),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = if (singleLineTitle) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
            if (!description.isNullOrEmpty()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/** Standard settings row: icon, title, subtitle, a trailing chevron or [status]. */
@Composable
fun SettingsItem(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = if (onClick != null) ({ ForwardChevron() }) else null,
) {
    SegmentCard(modifier = modifier, first = first, last = last, onClick = onClick, enabled = enabled) {
        IconTextRow(
            title = title,
            description = subtitle,
            modifier = Modifier.padding(Defaults.SpaceLarge),
            leading = icon?.let { { ThemedIcon(it) } },
            trailing = trailing,
        )
    }
}

/** Switch with a check / close icon in the thumb (Morphe ToggleSwitch). */
@Composable
fun ToggleSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(checkedIconColor = MaterialTheme.colorScheme.primary),
        thumbContent = {
            Icon(
                if (checked) Icons.Outlined.Check else Icons.Outlined.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        },
    )
}

/** Settings row trailed by a switch; tapping anywhere on the row toggles it. */
@Composable
fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    first: Boolean = true,
    last: Boolean = true,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    SegmentCard(
        modifier = modifier,
        first = first,
        last = last,
        enabled = enabled,
        onClick = { onToggle(!checked) },
    ) {
        IconTextRow(
            title = title,
            description = subtitle,
            modifier = Modifier.padding(Defaults.SpaceLarge),
            leading = icon?.let { { ThemedIcon(it) } },
            trailing = { ToggleSwitch(checked = checked, onCheckedChange = null, enabled = enabled) },
        )
    }
}

/** Small filled circle with an icon, a compact status mark. */
@Composable
fun StatusCircleIcon(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    size: Dp = 24.dp,
) {
    Box(modifier = Modifier.size(size).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.6f))
    }
}

/** A short state chip. */
@Composable
fun StateChip(
    text: String,
    container: Color = MaterialTheme.colorScheme.tertiaryContainer,
    content: Color = MaterialTheme.colorScheme.onTertiaryContainer,
) {
    Box(
        modifier = Modifier.heightIn(min = 22.dp).background(container, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Selectable pill (filters): outlined when off, tonal when on. */
@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) scheme.secondaryContainer else Color.Transparent, label = "pill_fill")
    val content by animateColorAsState(if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant, label = "pill_content")
    val shape = Defaults.PillShape
    Row(
        modifier = modifier
            .height(Defaults.PillHeight)
            .pressClickable(shape, role = Role.Checkbox, onClick = onClick)
            .background(fill, shape)
            .border(1.dp, if (selected) Color.Transparent else scheme.outline.copy(alpha = 0.6f), shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = content)
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

// ---- Floating pill bar (Morphe FloatingPillBar) ----

private val FloatingPillHeight = 64.dp
private val PillActionHeight = 52.dp
private val PillInset = 6.dp
private val PillSlotMaxWidth = 96.dp

/** Height the bar takes from the bottom edge (without the navigation bar inset). */
val FloatingPillClearance = FloatingPillHeight + Defaults.SpaceMedium

/** One tab of a [FloatingPillBar]. */
@Immutable
class FloatingPillItem(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** What the bars floating over a page blur, handed down from the page they float over (null = solid). */
val LocalBackdropHaze = staticCompositionLocalOf<HazeState?> { null }

/** Tint of a floating surface, translucent: the blurred page shows through it. */
@Composable
private fun glassTint(selected: Boolean = false): Color {
    val dark = isDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val base = if (selected) scheme.primaryContainer else scheme.surfaceVariant
    val alpha = if (selected) (if (dark) 0.55f else 0.72f) else (if (dark) 0.35f else 0.6f)
    return base.copy(alpha = alpha)
}

/** [glassTint] laid on the page colour, opaque. */
@Composable
private fun glassColor(selected: Boolean = false): Color =
    glassTint(selected).compositeOver(MaterialTheme.colorScheme.background)

@Composable
private fun glassBorder(selected: Boolean = false): Color {
    val dark = isDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return if (selected) scheme.primary.copy(alpha = if (dark) 0.55f else 0.45f)
    else scheme.outline.copy(alpha = if (dark) 0.4f else 0.6f)
}

/** Fills a floating surface with the blurred page under its tint, or the tint on the background without a haze. */
@Composable
fun Modifier.glassFill(
    shape: Shape,
    haze: HazeState? = LocalBackdropHaze.current,
): Modifier {
    val screen = MaterialTheme.colorScheme.background
    val solid = glassColor()
    if (haze == null) return background(solid, shape)
    return clip(shape).hazeEffect(
        state = haze,
        style = HazeStyle(
            backgroundColor = screen,
            tints = listOf(HazeTint(solid.copy(alpha = 0.55f))),
            blurRadius = 24.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(solid),
        ),
    )
}

/** Colour and outline of a floating surface, for the ones that are not a pill bar (the search button). */
@Composable
fun Modifier.glassSurface(shape: Shape, haze: HazeState? = LocalBackdropHaze.current): Modifier =
    glassFill(shape, haze).border(1.dp, glassBorder(), shape)

/**
 * Tabs on a pill floating over the bottom of the content, which scrolls on beneath it. One indicator springs
 * from the old tab to the new one instead of each tab swapping a highlight of its own.
 */
@Composable
fun FloatingPillBar(
    items: List<FloatingPillItem>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(bottom = Defaults.SpaceMedium, start = Defaults.SpaceLarge, end = Defaults.SpaceLarge)
                .widthIn(max = PillInset * 2 + PillSlotMaxWidth * items.size)
                .fillMaxWidth()
                .height(FloatingPillHeight)
                .glassFill(CircleShape)
                .border(1.dp, glassBorder(), CircleShape)
                .padding(horizontal = PillInset),
        ) {
            val slots = remember { mutableStateMapOf<Int, IntRange>() }
            SelectionIndicator(
                span = slots[items.indexOfFirst { it.selected }],
                modifier = Modifier.align(AbsoluteAlignment.CenterLeft),
            )
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { index, item ->
                    PillAction(
                        item = item,
                        modifier = Modifier.onPlaced { c ->
                            val left = c.positionInParent().x.roundToInt()
                            slots[index] = left until left + c.size.width
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionIndicator(span: IntRange?, modifier: Modifier = Modifier) {
    span ?: return
    val spec = spring<Int>(stiffness = 400f, dampingRatio = 0.8f)
    val left by animateIntAsState(span.first, spec, label = "pill_indicator_left")
    val width by animateIntAsState(span.last + 1 - span.first, spec, label = "pill_indicator_width")
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .absoluteOffset { IntOffset(left, 0) }
            .width(with(density) { width.toDp() })
            .height(PillActionHeight)
            .background(glassColor(selected = true), CircleShape)
            .border(1.dp, glassBorder(selected = true), CircleShape),
    )
}

@Composable
private fun RowScope.PillAction(item: FloatingPillItem, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val content by animateColorAsState(
        if (item.selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        tween(200),
        label = "pill_action_content",
    )
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .weight(1f)
            .height(PillActionHeight)
            .pressScale(source)
            .clip(CircleShape)
            .clickable(source, ripple(), role = Role.Tab, onClick = rememberHapticClick(item.onClick))
            .semantics {
                contentDescription = item.label
                selected = item.selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(item.icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

// ---- CJK-friendly line ends (DroidCar Theme.kt) ----

private fun isCjk(c: Char) =
    c.code in 0x2E80..0x9FFF || c.code in 0xF900..0xFAFF || c.code in 0xFF00..0xFFEF && c.isLetterOrDigit()

private fun isWordChar(c: Char) = c.isLetterOrDigit() && !isCjk(c)

/**
 * Keeps the last two words of a text on one line: a CJK paragraph otherwise may end on a line of one character,
 * and a bracket may be split inside. Word joiners go between those characters; a long last word is left alone.
 */
fun keepTail(text: String): String {
    var end = text.length
    while (end > 0 && !text[end - 1].isLetterOrDigit()) end--
    if (end < 2) return text

    fun unitStart(e: Int): Int {
        if (isCjk(text[e - 1])) return e - 1
        var s = e
        while (s > 0 && isWordChar(text[s - 1])) s--
        return s
    }
    val last = unitStart(end)
    if (end - last > 12) return text
    var p = last
    while (p > 0 && !text[p - 1].isLetterOrDigit()) {
        if (text[p - 1] == '\n') return text
        p--
    }
    if (p == 0) return text
    var first = unitStart(p)
    if (p - first > 12) return text
    val open = maxOf(text.lastIndexOf('（', first), text.lastIndexOf('(', first))
    if (open >= 0 && first - open <= 10 && text.indexOfAny(charArrayOf('）', ')'), open) >= end) first = open + 1
    val out = StringBuilder(text.length + 16).append(text, 0, first)
    for (i in first until text.length) {
        val c = text[i]
        if (i > first) {
            val prev = text[i - 1]
            val bothWord = isWordChar(prev) && isWordChar(c)
            if (!bothWord && !c.isLowSurrogate() && c != ' ' && prev != ' ') out.append('⁠')
        }
        out.append(c)
    }
    return out.toString()
}

// ---- Screen transitions (DroidCar Foundation.kt) ----

private const val SHARED_AXIS_DURATION = 300
private const val SHARED_AXIS_FADE_OUT = 90
private const val SHARED_AXIS_FADE_IN = SHARED_AXIS_DURATION - SHARED_AXIS_FADE_OUT
private val SharedAxisScale = tween<Float>(SHARED_AXIS_DURATION, easing = FastOutSlowInEasing)
private val SharedAxisFadeIn = fadeIn(tween(SHARED_AXIS_FADE_IN, delayMillis = SHARED_AXIS_FADE_OUT, easing = LinearOutSlowInEasing))
private val SharedAxisFadeOut = fadeOut(tween(SHARED_AXIS_FADE_OUT, easing = FastOutLinearInEasing))

/** Material's shared Z axis for a screen opened deeper than the one it came from; back runs it in reverse. */
fun sharedAxisZEnter(forward: Boolean): EnterTransition =
    scaleIn(SharedAxisScale, initialScale = if (forward) 0.8f else 1.1f) + SharedAxisFadeIn

/** The screen making way in a [sharedAxisZEnter]. */
fun sharedAxisZExit(forward: Boolean): ExitTransition =
    scaleOut(SharedAxisScale, targetScale = if (forward) 1.1f else 0.8f) + SharedAxisFadeOut

// ---- Dialog (DroidCar dialogs: card surface, scale + fade in) ----

/** Dialog on the card surface that scales and fades in like DroidCar's dialogs. */
@Composable
fun MorpheDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val visible = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(220, easing = LinearOutSlowInEasing)) +
                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.95f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.95f),
        ) {
            Surface(
                modifier = modifier.padding(horizontal = Defaults.SpaceExtraLarge).widthIn(max = 480.dp).fillMaxWidth(),
                shape = RoundedCornerShape(Defaults.CornerExtraLarge),
                color = cardFill(),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = cardBorder(),
            ) {
                Column(Modifier.padding(Defaults.SpaceExtraLarge)) {
                    Text(
                        keepTail(title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(Modifier.padding(top = Defaults.SpaceLarge, bottom = Defaults.SpaceSmall)) { content() }
                    Row(
                        Modifier.fillMaxWidth().padding(top = Defaults.SpaceSmall),
                        horizontalArrangement = Arrangement.spacedBy(Defaults.SpaceSmall, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}
