#version 150
#moj_import <ascendant:fx.glsl>

/* A spiderweb of cuts laid on a surface. uv -1..1 over the disc. Params: time, age 0..1, seed, reach 0..1 */
uniform vec4 Params;

void main() {
    float r = length(uv), a = atan(uv.y, uv.x) / TAU + .5, age = Params.y;
    if (r > 1.) discard;
    const float N = 13.;
    /* Rays with corners in them. */
    float bend = (noise3(vec3(cos(a * TAU) * 2., sin(a * TAU) * 2., r * 6. + Params.z)) - .5) * .045 * smoothstep(0., .3, r);
    float q = (a + bend) * N, i = floor(q), f = abs(fract(q) - .5);
    float len = .55 + .45 * hash11(mod(i, N) + Params.z);
    float ray = f * r * TAU / N, w = .012 * (1. - r / len) + .002;
    float line = step(r, len * Params.w) * smoothstep(w, w * .25, ray);
    /* Rings strung between them, sagging toward the middle like a web's. */
    float glow = step(r, len * Params.w) * exp(-ray * 26.) * (1. - r / len);
    for (int k = 1; k < 5; k++) {
        float R = float(k) * .185 * (1. + .22 * (hash21(vec2(mod(i, N), float(k) + Params.z)) - .5));
        float sag = R - .055 * R / .3 * (1. - pow(f * 2., 2.)), d = abs(r - sag);
        float on = step(R, Params.w * .9) * step(.32, hash21(vec2(mod(i, N) + 3., float(k) * 7. + Params.z)));
        line = max(line, on * smoothstep(.0075, .002, d));
        glow = max(glow, on * exp(-d * 40.) * .7);
    }
    float hot = exp(-age * 5.), v = (1. - smoothstep(.72, 1., age)) * soft(.6) * vColor.a;
    vec3 c = vColor.rgb * glow * (hot * 2.4 + .16) + vec3(1., .85, .8) * line * hot * 2.6;
    float o = clamp(line * .95 * (1. - hot) + exp(-r * 5.) * .45 * (1. - hot), 0., 1.);
    fragColor = vec4(c * v, o * v);
}
