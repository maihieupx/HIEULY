package com.vn.hieuly.ui.glass

import org.intellij.lang.annotations.Language

/**
 * High-clarity AGSL GPU shaders for iOS 26 / ColorOS 17 Liquid Glass optical physics.
 */
object LiquidGlassShaders {

    @Language("AGSL")
    private const val ROUNDED_RECT_SDF = """
float radiusAt(float2 centeredCoord, float4 radii) {
    if (centeredCoord.x >= 0.0) {
        if (centeredCoord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (centeredCoord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0) + float2(0.0001));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}

float circleMap(float x) {
    float clamped = clamp(x, 0.0, 0.9999);
    return 1.0 - sqrt(1.0 - clamped * clamped);
}
"""

    @Language("AGSL")
    const val CRYSTAL_LIQUID_GLASS_SHADER = """
uniform shader content;

uniform float2 size;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;
uniform float saturation;
uniform float contrast;
layout(color) uniform half4 tint;
uniform float lightAngle;
uniform float innerShadowAlpha;

$ROUNDED_RECT_SDF

half3 adjustColor(half3 rgb) {
    float lum = dot(rgb, half3(0.2126, 0.7152, 0.0722));
    half3 sat = clamp(mix(half3(lum), rgb, saturation), half3(0.0), half3(1.0));
    return clamp((sat - half3(0.5)) * contrast + half3(0.5), half3(0.0), half3(1.0));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    float2 minC = float2(0.5);
    float2 maxC = max(size - float2(0.5), float2(1.0));

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 centerNorm = length(centeredCoord) > 0.001 ? normalize(centeredCoord) : float2(0.0);
    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * centerNorm + float2(0.0001));

    half4 color;
    if (-sd < refractionHeight && refractionAmount != 0.0) {
        float clampedSd = min(sd, 0.0);
        float d = circleMap(1.0 - (-clampedSd / max(refractionHeight, 0.001))) * refractionAmount;
        float2 refractedCoord = coord + d * grad;

        if (chromaticAberration > 0.01) {
            float edgeNorm = ((centeredCoord.x * centeredCoord.y) / max(halfSize.x * halfSize.y, 1.0));
            float dispersionIntensity = chromaticAberration * (0.35 + 0.65 * abs(edgeNorm)) * sign(edgeNorm + 0.0001);
            float2 dispersedCoord = d * grad * dispersionIntensity;
            half4 rSample = content.eval(clamp(refractedCoord + dispersedCoord, minC, maxC));
            half4 gSample = content.eval(clamp(refractedCoord, minC, maxC));
            half4 bSample = content.eval(clamp(refractedCoord - dispersedCoord, minC, maxC));
            color = half4(rSample.r, gSample.g, bSample.b, (rSample.a + gSample.a + bSample.a) / 3.0);
        } else {
            color = content.eval(clamp(refractedCoord, minC, maxC));
        }
    } else {
        color = content.eval(clamp(coord, minC, maxC));
    }

    color.rgb = adjustColor(color.rgb);
    color.rgb = mix(color.rgb, tint.rgb, tint.a);

    float edgeBand = max(refractionHeight * 0.55, 6.0);
    float edgeFactor = smoothstep(-edgeBand, 0.0, sd);
    float2 lightDir = float2(cos(lightAngle), sin(lightAngle));
    float nDotL = dot(grad, lightDir);
    float specular = edgeFactor * pow(max(nDotL, 0.0), 1.5) * 0.24;
    float backRim = edgeFactor * pow(max(-nDotL, 0.0), 2.0) * 0.12;
    color.rgb += half3(specular + backRim);

    float shadowBand = smoothstep(-8.0, 0.0, sd) * max(-nDotL, 0.0) * innerShadowAlpha;
    color.rgb *= (1.0 - shadowBand);

    return half4(clamp(color.rgb, half3(0.0), half3(1.0)), 1.0);
}
"""

    @Language("AGSL")
    const val SPECULAR_HIGHLIGHT_SHADER = """
uniform float2 size;
uniform float4 cornerRadii;
layout(color) uniform half4 color;
uniform float angle;
uniform float falloff;

$ROUNDED_RECT_SDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    return color * intensity;
}
"""

    @Language("AGSL")
    const val INTERACTIVE_GLOW_SHADER = """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    float dist = distance(coord, position);
    float intensity = smoothstep(radius, radius * 0.28, dist);
    return color * intensity;
}
"""
}

