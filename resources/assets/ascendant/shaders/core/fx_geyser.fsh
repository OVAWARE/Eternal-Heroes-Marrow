#version 150
#moj_import <ascendant:fx.glsl>

/* Lava on its way up, wrapped round a column. uv.x goes round, uv.y down it. Params: time, height in blocks, power, radius */
uniform vec4 Params;

void main() {
    float t = Params.x, H = Params.y, up = (1. - uv.y) * H, round_ = Params.w * TAU;
    vec2 q = floor(vec2(uv.x * round_, up) * 8.) / 8.;
    float a = q.x / round_ * TAU, n = fbm(vec3(cos(a) * Params.w * .9, sin(a) * Params.w * .9, q.y * .42 - t * 7.), 3), n2 = noise3(vec3(cos(a) * 3., sin(a) * 3., q.y * 1.3 - t * 13.));
    float k = q.y / H, hole = .30 + .55 * k * k + (1. - Params.z) * .7;
    float body = n * .75 + n2 * .35;
    if (body < hole * .72) discard;
    float hot = clamp((body - hole * .72) * 2.6 + .25 - k * .15, 0., 1.);
    vec3 c = hot > .72 ? vec3(1.9, 1.4, .50) : hot > .46 ? vec3(1.6, .66, .10) : hot > .26 ? vec3(1., .24, .03) : vec3(.30, .06, .03);
    float v = vColor.a * nearFade(1.2) * smoothstep(0., .1, Params.z);
    fragColor = vec4(c * v, .92 * v);
}
