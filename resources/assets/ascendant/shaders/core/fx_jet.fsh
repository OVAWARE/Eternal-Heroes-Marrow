#version 150
#moj_import <ascendant:fx.glsl>

/* Something burning under pressure, in pixels: rocket exhaust, or a volcano clearing its throat. Tinted by vColor.
   uv.x blocks along, uv.y -1..1 across. Params: time, length, power, seed */
uniform vec4 Params;

void main() {
    float t = Params.x, L = Params.y, px = L > 3. ? 8. : 20.;
    vec2 q = vec2((floor(uv.x * px) + .5) / px, (floor(uv.y * 5. + .5)) / 5.);
    float k = clamp(q.x / L, 0., 1.), rush = L > 3. ? 11. : 7.;
    vec3 at = vec3(q.x * (L > 3. ? 1.1 : 6.) - t * rush, q.y * 1.7, Params.w * 7. + t * 1.7);
    float n = fbm(at, 3), n2 = noise3(at * 2.6 + 9.);
    float shape = 1. - abs(q.y) * (1.05 - .1 * k) - k * k * .7 + (n - .5) * (.5 + 1.7 * k) + (n2 - .5) * .35;
    if (shape < .06) discard;
    /* Three flat steps rather than a gradient. */
    float hot = clamp(shape * 1.35 - k * .45, 0., 1.);
    vec3 tint = vColor.rgb, c = hot > .74 ? mix(vec3(1.), tint, .18) * 2.0 : hot > .46 ? mix(vec3(1., .95, .8), tint, .62) * 1.5 : hot > .22 ? tint * 1.05 : tint * tint * .55;
    float v = Params.z * vColor.a * smoothstep(1., .82, k) * soft(.25) * nearFade(.7);
    fragColor = vec4(c * v, v * (L > 3. ? .62 : .30));
}
