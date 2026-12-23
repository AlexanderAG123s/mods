#version 150

#moj_import <fog.glsl>

// Pantallas de vídeo con croma: el color de fondo (verde o azul) se cambia por otro o se quita.
uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec3 KeyColor;
uniform vec4 ReplaceColor;
uniform float Tolerance;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// Solo el tono (Cb, Cr), sin la luz: así el verde claro y el oscuro del fondo cuentan igual.
vec2 cbcr(vec3 c) {
    return vec2(-0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b, 0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b);
}

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    float d = distance(cbcr(tex.rgb), cbcr(KeyColor));
    float keep = smoothstep(Tolerance, Tolerance + 0.06, d);
    if (ReplaceColor.a < 0.5) {
        if (keep < 0.5) discard;
    } else {
        tex.rgb = mix(ReplaceColor.rgb, tex.rgb, keep);
    }
    vec4 color = tex * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
