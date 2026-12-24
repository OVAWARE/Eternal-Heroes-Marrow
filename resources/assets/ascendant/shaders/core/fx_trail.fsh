#version 150
#moj_import <ascendant:fx.glsl>

/* Ribbons. uv.x: along, uv.y: -1..1 across. vColor.a opacity. Params: time, glow, -, seed */
uniform vec4 Params;

void main() {
    float n = fbm(vec3(uv.x * .5, uv.y * 1.3, Params.w + Params.x * .25), 3);
    float e = 1. - smoothstep(.25 + n * .4, .55 + n * .45, abs(uv.y));
    float o = e * vColor.a * soft(.4) * nearFade(1.2);
    vec3 c = vColor.rgb * (.7 + .6 * n);
    fragColor = vec4(c * o * (1. + Params.y * 3.), o * (1. - Params.y) * .8);
}
