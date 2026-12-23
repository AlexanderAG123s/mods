#version 150

// Triángulo que cubre toda la pantalla, generado a partir de gl_VertexID (sin búferes de vértices).
out vec2 texCoord;

void main() {
    vec2 pos = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
    texCoord = pos;
    gl_Position = vec4(pos * 2.0 - 1.0, 0.0, 1.0);
}
