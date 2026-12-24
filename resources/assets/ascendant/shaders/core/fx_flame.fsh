#version 150
#moj_import <ascendant:fx.glsl>

/* Breath of green fire on a camera-facing ribbon. uv.x: 0..1 along (scaled by length), uv.y -1..1. Params: time, length, power, seed */
uniform vec4 Params;

void main() {
    float k = clamp(uv.x / Params.y, 0., 1.), t = Params.x;
    vec3 q = vec3(uv.x * .95 - t * 9., uv.y * (1.2 + k * 1.8), Params.w + t * 1.4);
    float n = fbm(q, 4), n2 = fbm(q * 2.1 + 5., 3);
    float shape = 1. - abs(uv.y) * (1.15 - k * .15) - k * k * .55 + (n - .5) * (.55 + k * 1.5);
    float hot = smoothstep(.22, .85, shape + (n2 - .5) * .4), body = smoothstep(.04, .30, shape);
    vec3 c = mix(vec3(.05, .42, .05), vec3(.45, 1., .20), smoothstep(.0, .5, hot));
    c = mix(c, vec3(1., 1., .62), smoothstep(.45, 1., hot));
    float o = body * smoothstep(1., .72, k) * smoothstep(0., .05, k) * Params.z * soft(.4) * nearFade(.9);
    fragColor = vec4(c * o * (1. + hot * 2.4), o * .55);
}
