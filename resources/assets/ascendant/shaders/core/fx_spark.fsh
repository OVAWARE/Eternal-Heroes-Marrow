#version 150
#moj_import <ascendant:fx.glsl>

/* uv in [-1,1]^2. Streaks, bolts and motes. Alpha of the vertex colour is intensity (x8). */
void main() {
    float r = length(vec2(uv.x * uv.x * uv.x, uv.y));
    float glow = exp(-r * r * 5.) * (1. - smoothstep(.7, 1., max(abs(uv.x), abs(uv.y))));
    float core = exp(-uv.y * uv.y * 40.) * (1. - smoothstep(.3, .95, abs(uv.x)));
    float i = vColor.a * 8. * soft(.12) * nearFade(2.2);
    fragColor = vec4((vColor.rgb * glow + (vColor.rgb * .5 + .5) * core * 1.4) * i, 0.);
}
