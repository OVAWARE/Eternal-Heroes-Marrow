#version 150
#moj_import <ascendant:common.glsl>

/* Energy bar. uv 0..1. Params: time, value, ghost, aspect. Tint / Tint2: gradient */
uniform vec4 Params;
uniform vec4 Tint;
uniform vec4 Tint2;

in vec2 uv;
in vec4 vColor;
out vec4 fragColor;

void main() {
    float x = uv.x + (uv.y - .5) / Params.w;                 /* slanted ends */
    float inBar = step(0., x) * step(x, 1.) * step(.18, uv.y) * step(uv.y, .82);
    float flow = fbm(vec3(uv.x * Params.w * .35 - Params.x * 1.1, uv.y * 1.6, Params.x * .4), 3);
    vec3 full = mix(Tint2.rgb, Tint.rgb, x) * (.75 + flow * .8);
    full += vec3(1.) * exp(-abs(x - Params.y) * Params.w * 1.4) * .8 * step(x, Params.y);
    full += vec3(1.) * smoothstep(.62, .82, 1. - uv.y) * .12;
    vec3 c = vec3(.03, .035, .05);
    float a = .72;
    if (x < Params.z) { c = vec3(.95, .95, 1.) * .55; a = .8; }
    if (x < Params.y) { c = full; a = 1.; }
    float seg = smoothstep(.0, .10, abs(fract(x * 4.) - .5) - .485 + .02);
    c *= 1. - .55 * step(.488, abs(fract(x * 4.) - .5));
    fragColor = vec4(c, a * inBar) * vColor;
    if (fragColor.a < .004) discard;
}
