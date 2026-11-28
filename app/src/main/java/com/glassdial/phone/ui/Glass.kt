package com.glassdial.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle

/**
 * Liquid glass. One LayerBackdrop per screen captures the content behind;
 * every glass chip/dock samples that layer, blurs it and bends it at the rim
 * with an AGSL lens shader. When glass is disabled in Settings the same
 * modifiers degrade to plain frosted tint, still sharp and readable.
 */

@Composable
fun rememberGlassLayer(): LayerBackdrop = rememberLayerBackdrop()

/** Put on the container that holds everything drawn BEHIND the glass. */
fun Modifier.glassLayer(backdrop: LayerBackdrop): Modifier = this.layerBackdrop(backdrop)

// Edge refraction lens: within `band` px of the rounded-rect edge the sampled
// background is pushed outward along the surface normal, the way iOS 26 bends
// content under a glass slab.
private const val LENS_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float band;
uniform float amount;

half4 main(float2 fragCoord) {
    float2 halfSize = size * 0.5;
    float2 q = abs(fragCoord - halfSize) - (halfSize - radius);
    float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float inside = -sdf;
    if (inside < band) {
        float t = 1.0 - clamp(inside / band, 0.0, 1.0);
        float curve = t * t * (3.0 - 2.0 * t);
        float2 dir = normalize(fragCoord - halfSize);
        return content.eval(fragCoord + dir * curve * amount);
    }
    return content.eval(fragCoord);
}
"""

fun Modifier.glassSurface(
    backdrop: LayerBackdrop?,
    shape: Shape = RoundedCornerShape(24.dp),
    dark: Boolean,
    enabled: Boolean = true,
    blurRadius: Dp = 22.dp,
    tint: Color? = null
): Modifier {
    val tintColor = tint ?: if (dark) Color.White.copy(alpha = 0.10f)
    else Color.White.copy(alpha = 0.55f)
    val borderColor = if (dark) Color.White.copy(alpha = 0.22f)
    else Color.Black.copy(alpha = 0.06f)

    if (backdrop == null || !enabled) {
        return this
            .clip(shape)
            .background(tintColor, shape)
            .border(1.dp, borderColor, shape)
    }
    val corner = (shape as? RoundedCornerShape)?.topStart ?: androidx.compose.foundation.shape.CornerSize(0)
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = 1.4f)
                blur(blurRadius.toPx())
                if (enabled) {
                    try {
                        val r = corner.toPx(size, this)
                        val band = minOf(r, 22.dp.toPx())
                        if (band > 0f) {
                            runtimeShaderEffect("GlassDialLens", LENS_SHADER, "content") {
                                setFloatUniform("size", size.width, size.height)
                                setFloatUniform("radius", r)
                                setFloatUniform("band", band)
                                setFloatUniform("amount", band * 0.9f)
                            }
                        }
                    } catch (_: Throwable) { /* blur-only fallback */ }
                }
            },
            highlight = {
                Highlight(width = 1.dp, alpha = 0.5f, style = HighlightStyle.Default(angle = 45f))
            },
            shadow = null,
            onDrawSurface = { drawRect(tintColor) }
        )
        .border(1.dp, borderColor, shape)
}
