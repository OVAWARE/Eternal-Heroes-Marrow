#version 150
#moj_import <ascendant:common.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime;

out vec3 vPos;
out vec3 vNormal;
out vec4 vColor;
flat out int mode;

void main() {
    mode = UV1.x;
    vec3 p = Position;
    /* The outline is the same body, inflated, seen from the inside. */
    if (mode == 3) p += normalize(Normal) * .034;
    /* Torn like a bad signal: whole bands of it slip sideways. */
    if (mode >= 4 && Color.a < .99) {
        float f = floor(GameTime * 24000.), band = floor(p.y * 13. + hash11(f) * 9.);
        p.x += (hash21(vec2(band, f)) - .5) * (1. - Color.a) * (hash21(vec2(f, band * 1.7)) > .45 ? .55 : .06);
    }
    vPos = p;
    vNormal = Normal;
    vColor = Color;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.);
}
