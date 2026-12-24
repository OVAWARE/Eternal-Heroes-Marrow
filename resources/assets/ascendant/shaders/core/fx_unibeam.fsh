#version 150
#moj_import <ascendant:fx.glsl>

/* The light out of the middle of the chest. uv.x blocks from it, uv.y across. Params: time, length, power, seed */
uniform vec4 Params;

void main() {
    float t = Params.x, L = Params.y, x = (floor(uv.x * 8.) + .5) / 8., y = (floor(uv.y * 11. + .5)) / 11., d = abs(y);
    float flick = .94 + .06 * step(.5, fract(t * 23.)), wob = (noise3(vec3(x * 1.1 - t * 26., Params.w, 1.)) - .5) * .16;
    float body = d + wob * smoothstep(.5, 3., x);
    if (body > 1.) discard;
    float band = step(.62, fract(x * .42 - t * 7.5)), chip = step(.80, hash21(vec2(floor(x * 3. - t * 44.), floor(y * 6.) + 20.)));
    vec3 cyan = vec3(.26, .80, 1.), white = vec3(.94, 1., 1.);
    vec3 c = body < .34 ? white * 2.1 : body < .58 ? mix(cyan, white, .55 + .3 * band) * 1.6 : body < .80 ? cyan * (1. + .6 * band) : cyan * .55 * chip * 1.6;
    float a = body < .80 ? .85 : .25 * chip, v = Params.z * flick * nearFade(.8) * smoothstep(L + .1, L - .3, uv.x) * vColor.a;
    fragColor = vec4(c * v, a * v);
}
