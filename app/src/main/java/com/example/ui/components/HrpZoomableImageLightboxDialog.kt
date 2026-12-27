package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.tabularNums
import kotlin.math.roundToInt

data class HrpLightboxImageTarget(
    val imageUrl: String,
    val title: String
)

data class HrpImageLightboxTransformState(
    val scale: Float = MIN_ZOOM,
    val rotationDegrees: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val zoomPercent: Int
        get() = (scale * 100f).roundToInt()

    val isDefault: Boolean
        get() = scale == MIN_ZOOM && rotationDegrees == 0f && offsetX == 0f && offsetY == 0f

    fun applyGesture(
        zoomChange: Float,
        panX: Float,
        panY: Float
    ): HrpImageLightboxTransformState {
        val nextScale = clampZoom(scale * zoomChange)
        return if (nextScale <= MIN_ZOOM) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(
                scale = nextScale,
                offsetX = offsetX + panX,
                offsetY = offsetY + panY
            )
        }
    }

    fun stepZoomIn(): HrpImageLightboxTransformState = withZoom(scale + ZOOM_STEP)

    fun stepZoomOut(): HrpImageLightboxTransformState = withZoom(scale - ZOOM_STEP)

    fun toggleDoubleTapZoom(): HrpImageLightboxTransformState =
        if (scale > MIN_ZOOM + 0.05f) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(scale = DOUBLE_TAP_ZOOM)
        }

    fun withZoom(targetScale: Float): HrpImageLightboxTransformState {
        val clamped = clampZoom(targetScale)
        return if (clamped <= MIN_ZOOM) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(scale = clamped)
        }
    }

    fun rotate90(): HrpImageLightboxTransformState =
        copy(rotationDegrees = rotate90Degrees(rotationDegrees))

    fun reset(): HrpImageLightboxTransformState = HrpImageLightboxTransformState()

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
        const val DOUBLE_TAP_ZOOM = 2f
        const val ZOOM_STEP = 0.5f

        fun clampZoom(zoom: Float): Float {
            if (!zoom.isFinite()) return MIN_ZOOM
            return zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        }

        fun rotate90Degrees(currentDegrees: Float): Float {
            val normalized = ((currentDegrees % 360f) + 360f) % 360f
            val next = (normalized + 90f) % 360f
            return if (next == 360f) 0f else next
        }
    }
}

@Composable
fun HrpZoomableImageLightboxDialog(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit,
    imageModel: Any = imageUrl
) {
    var transform by remember(imageUrl) { mutableStateOf(HrpImageLightboxTransformState()) }
    val backdropColor = Color(0xF20F172A)
    val barColor = Color(0xE61E293B)
    val fgColor = Color(0xFFF8FAFC)
    val mutedFgColor = Color(0xFFCBD5E1)
    val outlineColor = Color(0x5594A3B8)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = backdropColor,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hrp_image_lightbox_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = barColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${transform.zoomPercent}% · ${transform.rotationDegrees.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = mutedFgColor,
                                modifier = Modifier.testTag("hrp_image_lightbox_status")
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("hrp_image_lightbox_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = fgColor
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                        .pointerInput(imageUrl) {
                            detectTapGestures(
                                onDoubleTap = {
                                    transform = transform.toggleDoubleTapZoom()
                                }
                            )
                        }
                        .pointerInput(imageUrl) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                transform = transform.applyGesture(
                                    zoomChange = zoom,
                                    panX = pan.x,
                                    panY = pan.y
                                )
                            }
                        }
                        .testTag("hrp_image_lightbox_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer {
                                scaleX = transform.scale
                                scaleY = transform.scale
                                rotationZ = transform.rotationDegrees
                                translationX = transform.offsetX
                                translationY = transform.offsetY
                            }
                    )
                }

                Surface(
                    color = barColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { transform = transform.stepZoomOut() },
                            enabled = transform.scale > HrpImageLightboxTransformState.MIN_ZOOM,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, outlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = fgColor,
                                disabledContentColor = mutedFgColor.copy(alpha = 0.45f)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hrp_image_lightbox_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomOut,
                                contentDescription = "Thu nhỏ",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { transform = transform.stepZoomIn() },
                            enabled = transform.scale < HrpImageLightboxTransformState.MAX_ZOOM,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, outlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = fgColor,
                                disabledContentColor = mutedFgColor.copy(alpha = 0.45f)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hrp_image_lightbox_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Phóng to",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { transform = transform.rotate90() },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, outlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = fgColor),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hrp_image_lightbox_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Xoay 90°", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { transform = transform.reset() },
                            enabled = !transform.isDefault,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, outlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = fgColor,
                                disabledContentColor = mutedFgColor.copy(alpha = 0.45f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hrp_image_lightbox_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Đặt lại", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, outlineColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = fgColor),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hrp_image_lightbox_bottom_close_button")
                        ) {
                            Text("Đóng", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
