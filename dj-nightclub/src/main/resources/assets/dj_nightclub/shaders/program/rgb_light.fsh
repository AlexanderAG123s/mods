#version 150

// DJ Nightclub - iluminación RGB diferida en espacio de pantalla.
// Reconstruye la posición de cada píxel desde la profundidad y la re-ilumina con
// las luces de color cercanas. Coordenadas relativas a la cámara.

#define MAX_LIGHTS 64
#define SHADOW_STEPS 6

uniform sampler2D ColorSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 LightPos[MAX_LIGHTS];    // xyz = posición, w = radio
uniform vec4 LightColor[MAX_LIGHTS];  // rgb = color, a = intensidad
uniform int LightCount;
uniform float Strength;
uniform int Shadows;
uniform vec2 TexelSize;

in vec2 texCoord;
out vec4 fragColor;

vec3 positionAt(vec2 uv, float depth) {
    vec4 ndc = vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 p = InvViewProj * ndc;
    return p.xyz / p.w;
}

vec3 positionAt(vec2 uv) {
    return positionAt(uv, texture(DepthSampler, uv).r);
}

// Sombra aproximada: avanza desde la superficie hacia la luz y comprueba si
// algún punto intermedio queda detrás de la geometría visible en pantalla.
float shadow(vec3 p, vec3 lightPos) {
    vec3 toLight = lightPos - p;
    float dist = length(toLight);
    vec3 dir = toLight / dist;
    // La marcha se detiene antes del bloque emisor: su propia geometría no debe ocluirlo.
    float span = dist - 0.9;
    if (span <= 0.3) return 1.0;
    for (int s = 1; s <= SHADOW_STEPS; s++) {
        vec3 q = p + dir * (span * float(s) / float(SHADOW_STEPS));
        vec4 clip = ViewProj * vec4(q, 1.0);
        if (clip.w <= 0.05) return 1.0;
        vec3 ndc = clip.xyz / clip.w;
        vec2 uv = ndc.xy * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) continue;
        float sceneDepth = texture(DepthSampler, uv).r;
        if (sceneDepth >= 1.0) continue;
        float sceneDist = length(positionAt(uv, sceneDepth));
        float qDist = length(q);
        float diff = qDist - sceneDist;
        // Ocluido si hay geometría delante del punto de la marcha, con un grosor razonable.
        if (diff > 0.25 && diff < 0.8) return 0.2;
    }
    return 1.0;
}

void main() {
    vec4 base = texture(ColorSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    if (depth >= 1.0 || LightCount == 0) {
        fragColor = base;
        return;
    }

    vec3 p = positionAt(texCoord, depth);

    // Normal a partir de los vecinos; se elige el lado con menor salto de
    // profundidad para no mezclar superficies distintas en los bordes.
    vec3 pr = positionAt(texCoord + vec2(TexelSize.x, 0.0));
    vec3 pl = positionAt(texCoord - vec2(TexelSize.x, 0.0));
    vec3 pu = positionAt(texCoord + vec2(0.0, TexelSize.y));
    vec3 pd = positionAt(texCoord - vec2(0.0, TexelSize.y));
    vec3 dx = (length(pr - p) < length(p - pl)) ? pr - p : p - pl;
    vec3 dy = (length(pu - p) < length(p - pd)) ? pu - p : p - pd;
    vec3 n = normalize(cross(dx, dy));
    if (dot(n, -p) < 0.0) n = -n;

    vec3 acc = vec3(0.0);
    float weight = 0.0;
    for (int i = 0; i < MAX_LIGHTS; i++) {
        if (i >= LightCount) break;
        vec3 toLight = LightPos[i].xyz - p;
        float d = length(toLight);
        float radius = LightPos[i].w;
        if (d >= radius) continue;
        float att = 1.0 - d / radius;
        att *= att;
        float ndl = d < 0.7 ? 1.0 : max(dot(n, toLight / d), 0.0);
        float w = att * (0.2 + 0.8 * ndl) * LightColor[i].a;
        if (Shadows == 1 && w > 0.02 && d > 1.2) {
            w *= shadow(p + n * 0.05, LightPos[i].xyz);
        }
        acc += LightColor[i].rgb * w;
        weight += w;
    }

    if (weight <= 0.0005) {
        fragColor = base;
        return;
    }

    // Modelo aditivo: la luz de color se SUMA a la iluminación existente (como en la
    // realidad), en lugar de sustituirla. Como el framebuffer solo contiene el color ya
    // iluminado, se estima el albedo aparente normalizando el píxel por su luminancia;
    // así una pared blanca refleja el color de la luz y una de ladrillo rojo apenas
    // refleja una luz azul. El umbral es muy bajo para que la luz de color también se
    // vea en zonas oscuras: las luces de DJ Nightclub ya no emiten luz blanca (whiteLight = 0).
    float k = clamp(weight * Strength, 0.0, 1.0);
    float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
    vec3 albedo = clamp(base.rgb / max(luma, 0.012) * 0.45, 0.0, 1.0);
    vec3 result = base.rgb * (1.0 - 0.25 * k) + albedo * acc * Strength * 0.9;
    fragColor = vec4(min(result, vec3(1.0)), base.a);
}
