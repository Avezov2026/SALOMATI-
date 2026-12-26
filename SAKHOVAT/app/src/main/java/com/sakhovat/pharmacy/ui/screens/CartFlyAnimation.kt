package com.sakhovat.pharmacy.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.ui.theme.LocalSalomatiPalette
import com.sakhovat.pharmacy.ui.theme.SalomatiGreen
import com.sakhovat.pharmacy.ui.theme.SalomatiSurface
import com.sakhovat.pharmacy.ui.theme.SalomatiTextPrimary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Состояние анимации «товар летит в корзину».
 * Создаётся через [rememberCartFlyState] и живёт на уровне экрана.
 */
@Stable
class CartFlyState internal constructor(private val scope: CoroutineScope) {

    internal var target by mutableStateOf(Offset.Zero)
        private set

    internal var start by mutableStateOf(Offset.Zero)
        private set

    internal var isFlying by mutableStateOf(false)
        private set

    internal var rootOrigin by mutableStateOf(Offset.Zero)
        private set

    internal val progress = Animatable(0f)

    private var job: Job? = null

    /** Позиция корневого контейнера экрана в координатах окна. */
    fun updateRootOrigin(offset: Offset) {
        rootOrigin = offset
    }

    /** Центр иконки корзины в координатах корня экрана. */
    fun updateTarget(offset: Offset) {
        if (offset != Offset.Zero) target = offset
    }

    /**
     * Запускает полёт из точки нажатия к иконке корзины.
     * Если иконка ещё не измерена — анимация пропускается.
     */
    fun launch(from: Offset) {
        if (from == Offset.Zero || target == Offset.Zero) return
        job?.cancel()
        job = scope.launch {
            start = from
            progress.snapTo(0f)
            isFlying = true
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
            isFlying = false
        }
    }
}

@Composable
fun rememberCartFlyState(): CartFlyState {
    val scope = rememberCoroutineScope()
    return remember(scope) { CartFlyState(scope) }
}

/**
 * Помечает корневой контейнер экрана, чтобы координаты полёта
 * считались относительно него, а не окна.
 */
fun Modifier.cartFlyRoot(state: CartFlyState): Modifier = this.onGloballyPositioned { coordinates ->
    state.updateRootOrigin(coordinates.positionInRoot())
}

/**
 * Оверлей с летящей иконкой корзины.
 * Размещается поверх всего экрана (в корневом Box).
 */
@Composable
fun CartFlyHost(
    state: CartFlyState,
    modifier: Modifier = Modifier
) {
    if (!state.isFlying) return

    val density = LocalDensity.current
    val iconSize = 38.dp
    val iconSizePx = with(density) { iconSize.toPx() }
    val liftPx = with(density) { 120.dp.toPx() }

    val t = state.progress.value
    val origin = state.rootOrigin
    val start = state.start - origin
    val target = state.target - origin

    val x = start.x + (target.x - start.x) * t
    val baseY = start.y + (target.y - start.y) * t
    val arc = -liftPx * sin(PI * t).toFloat()
    val scale = 1f - 0.55f * t
    val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    (x - iconSizePx / 2f).roundToInt(),
                    (baseY + arc - iconSizePx / 2f).roundToInt()
                )
            }
            .size(iconSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
            .background(SalomatiGreen, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ShoppingCart,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Иконка корзины с бейджем-счётчиком.
 * При увеличении количества слегка «подпрыгивает», цифра меняется с анимацией.
 */
@Composable
fun CartIconWithBadge(
    cartCount: Int,
    onClick: () -> Unit,
    onPositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SalomatiSurface,
    iconTint: Color = SalomatiTextPrimary,
    size: Dp = 44.dp
) {
    val bounce = rememberCartBounce(cartCount)
    val isDark = LocalSalomatiPalette.current.isDark

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            onPositioned(coordinates.boundsInRoot().center)
        }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = bounce
                scaleY = bounce
            }
        ) {
            Surface(
                shape = CircleShape,
                color = containerColor,
                shadowElevation = if (isDark) 0.dp else 2.dp
            ) {
                IconButton(onClick = onClick, modifier = Modifier.size(size)) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = stringResource(R.string.cart_title),
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (cartCount > 0) {
                CartBadge(
                    cartCount = cartCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                )
            }
        }
    }
}

/** Зелёный бейдж со счётчиком и анимацией смены числа. */
@Composable
fun CartBadge(
    cartCount: Int,
    modifier: Modifier = Modifier
) {
    val label = if (cartCount > 9) "9+" else cartCount.toString()

    Box(
        modifier = modifier
            .size(20.dp)
            .background(SalomatiGreen, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith
                    (slideOutVertically { -it } + fadeOut())
            },
            label = "cart_badge_count"
        ) { value ->
            Text(
                text = value,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Возвращает масштаб для «подскока» при увеличении счётчика. */
@Composable
fun rememberCartBounce(count: Int): Float {
    val scale = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(count) }

    LaunchedEffect(count) {
        if (count > previous) {
            scale.snapTo(1f)
            scale.animateTo(
                targetValue = 1.28f,
                animationSpec = tween(durationMillis = 110, easing = LinearOutSlowInEasing)
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.35f, stiffness = 480f)
            )
        }
        previous = count
    }

    return scale.value
}
