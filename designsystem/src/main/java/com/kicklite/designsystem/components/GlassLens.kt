package com.kicklite.designsystem.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.min

/**
 * Liquid glass "lens" options. Every value is 0..1 and comes from Settings.
 *
 * The lens shader is a Compose port of the AGSL model from QWEA0/Liquid-Glass-Android (MIT):
 * rounded-rect SDF -> bevel profile -> refraction along the normal -> per-channel dispersion ->
 * two-lobe specular rim lit by a light direction.
 */
@Stable
data class GlassConfig(
    val lens: Boolean = true,
    val refraction: Float = 0.65f,
    val thickness: Float = 0.6f,
    val blur: Float = 0.15f,
    val dispersion: Float = 0.35f,
    val highlight: Float = 0.75f,
    val tint: Float = 0.12f,
    val tilt: Boolean = false
)

val LocalGlassConfig = compositionLocalOf { GlassConfig() }

/** Direction pointing toward the light (x right, y down). Driven by the tilt sensor when enabled. */
class GlassLight {
    var x by mutableStateOf(-0.5f)
    var y by mutableStateOf(-0.85f)
}

val LocalGlassLight = compositionLocalOf { GlassLight() }

/** Holds the recorded screen content that lens-glass elements refract. */
class GlassBackdropState(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var host: Any? = null
    internal var recorded = false
}

val LocalGlassBackdrop = compositionLocalOf<GlassBackdropState?> { null }

@Composable
fun rememberGlassBackdrop(): GlassBackdropState {
    val layer = rememberGraphicsLayer()
    val view = LocalView.current
    return remember(layer) { GlassBackdropState(layer).also { it.host = view } }
}

/**
 * Marks the content that sits BEHIND lens-glass elements (the screen). Glass elements must be drawn
 * after (above) this node and must not be its descendants.
 */
fun Modifier.glassBackdropSource(state: GlassBackdropState): Modifier = this
    .onGloballyPositioned { state.origin = it.positionInWindow() }
    .drawWithContent {
        state.layer.record(this, layoutDirection, IntSize(size.width.toInt(), size.height.toInt())) {
            this@drawWithContent.drawContent()
        }
        state.recorded = true
        drawLayer(state.layer)
    }

/** True when real lens refraction can be drawn for this element. */
@Composable
internal fun rememberLensBackdrop(lens: Boolean): GlassBackdropState? {
    val cfg = LocalGlassConfig.current
    val backdrop = LocalGlassBackdrop.current
    val view = LocalView.current
    if (!lens || !cfg.lens || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    if (backdrop == null || backdrop.host !== view) return null
    return backdrop
}

/**
 * Draws a refracting glass body behind the element's content (API 33+).
 * Returns the modifier to apply; call only when [rememberLensBackdrop] returned non-null.
 */
@Composable
internal fun Modifier.lensGlassBody(
    backdrop: GlassBackdropState,
    shape: androidx.compose.ui.graphics.Shape,
    tint: Color,
    base: Color
): Modifier {
    val cfg = LocalGlassConfig.current
    val light = LocalGlassLight.current
    val glassLayer = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) GlassShaderHolder.create() else null
    }
    return this
        .onGloballyPositioned { pos = it.positionInWindow() }
        .drawWithContent {
            if (shader != null && backdrop.recorded && size.width > 2f && size.height > 2f) {
                runCatching {
                    drawLensApi33(shader, glassLayer, backdrop, shape, pos, tint, base, cfg, light.x, light.y)
                }
            }
            drawContent()
        }
}

private object GlassShaderHolder {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun create(): RuntimeShader = RuntimeShader(LENS_AGSL)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawLensApi33(
    shader: RuntimeShader,
    glassLayer: GraphicsLayer,
    backdrop: GlassBackdropState,
    shape: androidx.compose.ui.graphics.Shape,
    pos: Offset,
    tint: Color,
    base: Color,
    cfg: GlassConfig,
    lightX: Float,
    lightY: Float
) {
    val w = size.width
    val h = size.height
    val dp = density
    val half = min(w, h) / 2f
    var rTL = half; var rTR = half; var rBR = half; var rBL = half
    when (val o = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rounded -> {
            val rr = o.roundRect
            rTL = min(rr.topLeftCornerRadius.x, half)
            rTR = min(rr.topRightCornerRadius.x, half)
            rBR = min(rr.bottomRightCornerRadius.x, half)
            rBL = min(rr.bottomLeftCornerRadius.x, half)
        }
        is Outline.Rectangle -> { rTL = 0f; rTR = 0f; rBR = 0f; rBL = 0f }
        else -> {}
    }
    val bevel = max(2f, min((8f + 26f * cfg.thickness) * dp, half))
    val refractPx = (4f + 34f * cfg.refraction) * dp
    val len = kotlin.math.sqrt(lightX * lightX + lightY * lightY).coerceAtLeast(0.001f)

    glassLayer.record(this, layoutDirection, IntSize(w.toInt(), h.toInt())) {
        drawRect(base)
        translate(-(pos.x - backdrop.origin.x), -(pos.y - backdrop.origin.y)) {
            drawLayer(backdrop.layer)
        }
    }

    shader.setFloatUniform("viewSize", w, h)
    shader.setFloatUniform("radii", rTL, rTR, rBR, rBL)
    shader.setFloatUniform("bevel", bevel)
    shader.setFloatUniform("refractPx", refractPx)
    shader.setFloatUniform("falloff", 2f)
    shader.setFloatUniform("dispersion", cfg.dispersion * 0.3f)
    shader.setFloatUniform("lightDir", lightX / len, lightY / len)
    shader.setFloatUniform("specStrength", cfg.highlight * 1.25f)
    shader.setFloatUniform("rimBandMax", 6f * dp)
    shader.setFloatUniform("glassTint", tint.red, tint.green, tint.blue, cfg.tint * 0.6f)
    shader.setFloatUniform("satFactor", 1.5f)
    val shaderFx = RenderEffect.createRuntimeShaderEffect(shader, "content")
    val blurPx = cfg.blur * 20f * dp
    val fx = if (blurPx > 0.5f) {
        RenderEffect.createChainEffect(
            shaderFx,
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        )
    } else shaderFx
    glassLayer.renderEffect = fx.asComposeRenderEffect()
    drawLayer(glassLayer)
}

/** Trimmed port of the lens shader from QWEA0/Liquid-Glass-Android (MIT). */
private const val LENS_AGSL = """
uniform shader content;
uniform float2 viewSize;
uniform float4 radii;
uniform float  bevel;
uniform float  refractPx;
uniform float  falloff;
uniform float  dispersion;
uniform float2 lightDir;
uniform float  specStrength;
uniform float  rimBandMax;
uniform float4 glassTint;
uniform float  satFactor;

float sdRoundedBox4(float2 p, float2 b, float4 r) {
    float rx = (p.x > 0.0) ? ((p.y > 0.0) ? r.z : r.y) : ((p.y > 0.0) ? r.w : r.x);
    float2 q = abs(p) - b + rx;
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - rx;
}

float sdf(float2 p) {
    float2 c = viewSize * 0.5;
    return sdRoundedBox4(p - c, c, radii);
}

half4 main(float2 coord) {
    float2 p = coord;
    float d = sdf(p);
    float cov = clamp(0.5 - d / 1.5, 0.0, 1.0);
    if (cov <= 0.004) { return half4(0.0); }

    float2 n = float2(
        sdf(p + float2(1.0, 0.0)) - sdf(p - float2(1.0, 0.0)),
        sdf(p + float2(0.0, 1.0)) - sdf(p - float2(0.0, 1.0))
    );
    float nLen = length(n);
    if (nLen > 0.0001) { n = n / nLen; } else { n = float2(0.0, -1.0); }

    float t = clamp(-d / max(bevel, 1.0), 0.0, 1.0);
    float gB = pow(5.0, -falloff);
    float slope = (pow(1.0 + 4.0 * t, -falloff) - gB) / (1.0 - gB);

    float2 offset = n * (-slope * refractPx);
    float2 lo = float2(0.0);
    float2 hi = viewSize - float2(1.0);
    float2 cR = clamp(coord + offset * (1.0 - dispersion * slope), lo, hi);
    float2 cG = clamp(coord + offset, lo, hi);
    float2 cB = clamp(coord + offset * (1.0 + dispersion * slope), lo, hi);
    float3 col = float3(content.eval(cR).r, content.eval(cG).g, content.eval(cB).b);

    float lum = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = clamp(mix(float3(lum), col, satFactor), float3(0.0), float3(1.0));

    if (glassTint.a > 0.002) {
        float lumTint = dot(col, float3(0.2126, 0.7152, 0.0722));
        float3 absorbed = col * mix(float3(1.0), glassTint.rgb, 0.85);
        float3 scattered = glassTint.rgb * (0.38 * (1.0 - lumTint));
        col = mix(col, clamp(absorbed + scattered, float3(0.0), float3(1.0)), glassTint.a);
    }

    float facing = dot(n, lightDir);
    float lobeF = pow(max(facing, 0.0), 4.5);
    float lobeB = pow(max(-facing, 0.0), 4.5);
    float bandW = clamp(bevel * 0.3, 2.0, rimBandMax);
    float glowIn = clamp((-d - 1.0) / 2.0, 0.0, 1.0);
    float glow = glowIn * pow(clamp(1.0 - (-d - 3.0) / bandW, 0.0, 1.0), 1.5) * cov;
    float hair = clamp(1.0 - abs(d + 1.0) / 2.0, 0.0, 1.0) * cov;
    // iOS-style depth: soft darkening on the shadow side of the bevel and a faint top sheen
    float inner = pow(clamp(1.0 - (-d) / max(bevel * 0.9, 1.0), 0.0, 1.0), 2.0) * cov;
    col *= 1.0 - 0.14 * inner * (1.0 - lobeF);
    col += float3(0.05) * (1.0 - clamp(coord.y / viewSize.y, 0.0, 1.0)) * cov;
    float spec = (hair * 0.70 * (lobeF + lobeB) + glow * 0.10 * lobeF) * specStrength;
    col = clamp(col + float3(spec), float3(0.0), float3(1.0));
    return half4(half3(col * cov), half(cov));
}
"""
