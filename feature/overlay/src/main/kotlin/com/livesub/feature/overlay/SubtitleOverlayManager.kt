package com.livesub.feature.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.livesub.core.model.LiveSubtitle
import com.livesub.core.model.SubtitleStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class SubtitleOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var subtitleView: ComposeView? = null
    private var subtitleParams: WindowManager.LayoutParams? = null
    private var subtitleOwner: OverlayLifecycleOwner? = null

    private var handleView: ComposeView? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var handleOwner: OverlayLifecycleOwner? = null

    private val _unlocked = MutableStateFlow(false)
    private var currentStyle = SubtitleStyle()
    private var onStylePositionUpdated: ((xFraction: Float, yFraction: Float, widthFraction: Float) -> Unit)? = null

    fun show(
        subtitleFlow: StateFlow<LiveSubtitle>,
        styleFlow: StateFlow<SubtitleStyle>,
        dualLineFlow: StateFlow<Boolean>,
        showFloatingBubble: Boolean,
        onTogglePause: () -> Unit,
        onPositionChanged: (xFrac: Float, yFrac: Float, wFrac: Float) -> Unit
    ) {
        if (subtitleView != null) return
        onStylePositionUpdated = onPositionChanged
        currentStyle = styleFlow.value

        val metrics = context.resources.displayMetrics
        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        subtitleOwner = owner

        val params = createSubtitleLayoutParams(currentStyle, metrics.widthPixels, metrics.heightPixels, unlocked = false)
        subtitleParams = params

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val sub by subtitleFlow.collectAsState()
                val style by styleFlow.collectAsState()
                val dualLine by dualLineFlow.collectAsState()
                val unlocked by _unlocked.collectAsState()
                var visible by remember { mutableStateOf(true) }

                LaunchedEffect(style) {
                    currentStyle = style
                    repositionForCurrentMetrics()
                }

                LaunchedEffect(sub.timestampMs, style.autoHideSeconds) {
                    visible = sub.translatedText.isNotBlank() || sub.originalText.isNotBlank()
                    if (visible && style.autoHideSeconds > 0) {
                        delay(style.autoHideSeconds * 1000L)
                        visible = false
                    }
                }

                SubtitleBannerContent(
                    subtitle = sub,
                    style = style,
                    showDualLine = dualLine,
                    visible = visible,
                    isUnlocked = unlocked,
                    onDragDelta = { dx, dy -> shiftOverlay(dx, dy) },
                    onResizeWidthDelta = { dx -> resizeWidth(dx) },
                    onLockToggle = { setUnlocked(false) }
                )
            }
        }
        subtitleView = view
        windowManager.addView(view, params)

        attachHandleBubble(showFloatingBubble, onTogglePause)
    }

    private fun attachHandleBubble(showBubble: Boolean, onTogglePause: () -> Unit) {
        if (!showBubble && !_unlocked.value) return
        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        handleOwner = owner

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = context.resources.displayMetrics.heightPixels / 2
        }
        handleParams = params

        val bubble = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val unlocked by _unlocked.collectAsState()
                IconButton(
                    onClick = {
                        if (showBubble) setUnlocked(!unlocked) else onTogglePause()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (unlocked) Color(0xDD1976D2) else Color(0xAA212121))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                params.x += dragAmount.x.roundToInt()
                                params.y += dragAmount.y.roundToInt()
                                runCatching { windowManager.updateViewLayout(this@apply, params) }
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.Tune else Icons.Default.Subtitles,
                        contentDescription = "Unlock subtitle position",
                        tint = Color.White
                    )
                }
            }
        }
        handleView = bubble
        windowManager.addView(bubble, params)
    }

    fun setUnlocked(unlocked: Boolean) {
        _unlocked.value = unlocked
        val view = subtitleView ?: return
        val params = subtitleParams ?: return
        params.flags = if (unlocked) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    fun onConfigurationChanged() = repositionForCurrentMetrics()

    private fun repositionForCurrentMetrics() {
        val view = subtitleView ?: return
        val params = subtitleParams ?: return
        val metrics = context.resources.displayMetrics
        val newWidth = (metrics.widthPixels * currentStyle.widthFraction.coerceIn(0.4f, 0.98f)).roundToInt()
        params.width = newWidth
        params.x = ((metrics.widthPixels - newWidth) * currentStyle.positionXFraction).roundToInt()
        params.y = (metrics.heightPixels * currentStyle.positionYFraction).roundToInt()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun shiftOverlay(dx: Float, dy: Float) {
        val view = subtitleView ?: return
        val params = subtitleParams ?: return
        val metrics = context.resources.displayMetrics
        params.x = (params.x + dx.roundToInt()).coerceIn(0, (metrics.widthPixels - params.width).coerceAtLeast(0))
        params.y = (params.y + dy.roundToInt()).coerceIn(0, (metrics.heightPixels - 120).coerceAtLeast(0))
        runCatching { windowManager.updateViewLayout(view, params) }

        val maxX = (metrics.widthPixels - params.width).coerceAtLeast(1)
        val xFrac = params.x.toFloat() / maxX
        val yFrac = params.y.toFloat() / metrics.heightPixels.coerceAtLeast(1)
        onStylePositionUpdated?.invoke(xFrac, yFrac, currentStyle.widthFraction)
    }

    private fun resizeWidth(dx: Float) {
        val metrics = context.resources.displayMetrics
        val newFrac = (currentStyle.widthFraction + (dx / metrics.widthPixels)).coerceIn(0.45f, 0.98f)
        currentStyle = currentStyle.copy(widthFraction = newFrac)
        repositionForCurrentMetrics()
        onStylePositionUpdated?.invoke(currentStyle.positionXFraction, currentStyle.positionYFraction, newFrac)
    }

    fun hide() {
        subtitleView?.let { runCatching { windowManager.removeView(it) } }
        handleView?.let { runCatching { windowManager.removeView(it) } }
        subtitleOwner?.onDestroy()
        handleOwner?.onDestroy()
        subtitleView = null
        handleView = null
        subtitleOwner = null
        handleOwner = null
        _unlocked.value = false
    }

    private fun createSubtitleLayoutParams(
        style: SubtitleStyle,
        screenW: Int,
        screenH: Int,
        unlocked: Boolean
    ): WindowManager.LayoutParams {
        val widthPx = (screenW * style.widthFraction.coerceIn(0.4f, 0.98f)).roundToInt()
        val flags = if (unlocked) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((screenW - widthPx) * style.positionXFraction).roundToInt()
            y = (screenH * style.positionYFraction).roundToInt()
        }
    }
}
