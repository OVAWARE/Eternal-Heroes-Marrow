#version 150
#moj_import <ascendant:fx.glsl>

/* On the ground, whatever shape that is. Params: time, kind, how far along, seed. Orb: middle, radius.
   0 cracks opening before something comes up, 1 a pool that crusts over as it ages, 2 where a meteor is going to land, 3 a ring running outward (tinted), 4 where the suits are aiming */
uniform vec4 Params;
uniform vec4 Orb;

vec3 lava(float h) { return h > .72 ? vec3(1.9, 1.35, .42) : h > .50 ? vec3(1.55, .62, .10) : h > .30 ? vec3(.95, .22, .03) : vec3(.38, .06, .015); }

/* Plates: how far from the gap between two of them. */
float plates(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    float a = 9., b = 9.;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = vec2(x, y), o = g + vec2(hash21(i + g + Params.w), hash21(i + g + 37. + Params.w)) - f;
        float d = dot(o, o);
        if (d < a) { b = a; a = d; } else if (d < b) b = d;
    }
    return sqrt(b) - sqrt(a);
}

void main() {
    float t = Params.x, kind = Params.y, k = Params.z;
    vec3 rd = normalize(vPos), X = rd * sceneDistance(rd) - Orb.xyz;
    float h = abs(X.y), deep = kind > 1.5 ? 2.4 : .25 + .15 * Orb.w + 3. * max(0., Orb.w - 10.); /* the biggest pools fill the hole they are in */
    if (h > deep) discard;
    vec2 w = (floor(X.xz * 16.) + .5) / 16.;
    float r = length(w) / Orb.w;
    if (r > 1.12) discard;
    float an = atan(w.y, w.x) / TAU + .5, lie = 1. - smoothstep(deep * .6, deep, h), light = smoothstep(.05, .3, length(X + Orb.xyz)), px = 1. / (16. * Orb.w);
    vec3 c = vec3(0.);
    float a = 0., rough = (noise3(vec3(w * 1.3, Params.w)) - .5) * .30;
    if (kind < .5) {
        float g = plates(w * 1.5 + 3.), open_ = .04 + .30 * k * k * (1. - r), on = step(r + rough, .15 + .85 * k);
        float in_ = step(g, open_) * on, near = step(g, open_ + .14) * on;
        c = lava(.35 + .5 * k + .2 * noise3(vec3(w * 2., t * 2.)) - g) * in_ + vec3(.42, .06, .01) * (near - in_) * k;
        c += vec3(1., .42, .06) * .22 * k * k * (1. - r) * on;
        a = near * .85;
    } else if (kind < 1.5) {
        float edge = r + rough;
        if (edge > .96) discard;
        float g = plates(w * 1.1 + 9.), crust = smoothstep(.15, .85, k + edge * .30 - .12), n = noise3(vec3(w * .9 + t * .25, t * .35)) * .6 + noise3(vec3(w * 2.3 - t * .2, 4.)) * .4;
        float hard = step(1. - crust * 1.08, g * .8 + .35 + rough);
        c = mix(lava(clamp(n * 1.2 + .12 - edge * .25 - k * .35, 0., 1.)), vec3(.055, .040, .038) * (.7 + .6 * hash21(floor(w * 16.))) + vec3(.6, .10, .01) * step(g, .16) * (1. - k), hard);
        float gone = 1. - smoothstep(.86, 1., k);
        c *= gone; a = .96 * gone;
    } else if (kind < 2.5) {
        float dash = step(.35, fract(an * 18. - t * .7)), beat = .6 + .4 * step(.5, fract(t * (3. + 6. * k)));
        c += vec3(1.5, .50, .08) * step(abs(r - .92), px + .012) * dash * beat + vec3(1.7, .95, .25) * step(abs(r - mix(1.08, .10, k)), px + .010);
        float g = plates(w * .8);
        c += vec3(1., .26, .03) * step(g, .05 + .10 * k) * step(r, k) * .9 * k;
        a = (1. - smoothstep(.85, .92, r)) * .55 * k;
        c += vec3(.9, .22, .03) * (1. - r) * k * k * .5 * step(r, 1.);
        float on = smoothstep(0., .12, k); c *= on; a *= on;
    } else if (kind < 3.5) {
        float e = 1. - pow(1. - k, 2.4), wide = .16 * (1. - k) + px, d = abs(r + rough * .12 - e);
        float on = step(d, wide) * (1. - k);
        c = mix(vColor.rgb, vec3(1.), step(d, wide * .4) * .6) * on * 1.7; a = on * .3;
    } else {
        float spin = fract(an * 8. + t * .10), beat = .6 + .4 * step(.5, fract(t * 4.));
        vec3 cy = vec3(.36, .88, 1.), go = vec3(1., .74, .24);
        c += cy * step(abs(r - .94), px + .008) * step(.25, spin) * 1.2 + go * step(abs(r - .80), px * 1.2) * step(.5, fract(an * 24. - t * .4)) * beat;
        vec2 q = abs(w) / Orb.w;
        c += go * step(min(q.x, q.y), px) * step(.18, r) * step(r, .34) * 1.3 * beat;
        c *= smoothstep(0., .2, k); a = 0.;
    }
    fragColor = vec4(c * lie * light, a * lie * light) * vec4(1.);
}
