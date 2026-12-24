#version 150
#moj_import <ascendant:backdrop.glsl>

/* Noon and midnight on the same dial. On one side the sun burns; on the other it has been put out. Underneath, the shadows of whoever was standing there. */

/* Somebody, made of blocks, feet at the origin and one tall. */
float someone(vec2 p, float n) {
    float x = abs(p.x), sway = .012 * sin(n * 7.);
    float o = step(max(abs(p.x - sway) - .115, abs(p.y - .885) - .115), 0.);
    o = max(o, step(max(x - .125, abs(p.y - .57) - .19), 0.));
    float arm = hash11(n) > .5 ? .24 + (p.y - .72) * -.35 : .19;
    o = max(o, step(max(abs(x - arm) - .058, abs(p.y - .56) - .19), 0.));
    return max(o, step(max(abs(x - .066 - .05 * (1. - p.y / .38) * hash11(n + 3.)) - .058, abs(p.y - .19) - .19), 0.));
}

vec3 theme(vec2 p, float t) {
    vec2 q = p - vec2(0., -.115);
    float l = length(q) + 1.0e-3, a = atan(q.y, q.x), R = .30, w = fbm(vec3(p * 1.9, t * .045), 4);
    /* Fingers of it, reaching left. */
    float reach = pow(ridge(vec3(p.y * 3.4 + w, p.x * 1.1 + t * .05, 2.), 3), 3.), tide = p.x + .02 + (w - .5) * .42 + reach * .34 + .05 * sin(t * .3);
    float gone = smoothstep(-.012, .012, tide);

    /* Burning. */
    vec3 d = normalize(vec3(p, 1.2));
    float cloud = fbm(d * 3. + vec3(t * .02, 0., w), 4);
    vec3 lit = mix(vec3(.15, .030, .035), vec3(.66, .22, .15), cloud * cloud * 1.7);
    float ray = ridge(vec3(cos(a) * 2.6, sin(a) * 2.6, l * 1.1 - t * .10), 4), fine = ridge(vec3(cos(a) * 7., sin(a) * 7., l * .7 - t * .16), 3);
    lit += (vec3(1., .40, .26) * pow(ray, 2.6) * 1.7 + vec3(1., .74, .60) * pow(fine, 4.) * 1.2) * exp(-max(0., l - R) * 3.4) + vec3(1., .48, .34) * exp(-max(0., l - R) * 9.) * .75;
    if (l < R) {
        float h = sqrt(1. - l * l / (R * R));
        vec3 n = vec3(q / R, h);
        n.xz = rot2(t * .05) * n.xz;
        float grain = fbm(n * 5.5 + fbm(n * 2.4 + t * .07, 3) * 2., 4), vein = pow(ridge(n * 3.1 + vec3(0., t * .05, grain), 4), 3.);
        lit = mix(vec3(.88, .22, .15), vec3(1., .58, .42), smoothstep(.32, .68, grain)) * (.55 + .55 * h) + vec3(1., .88, .78) * vein * 1.5 + vec3(1., .74, .62) * pow(1. - h, 3.) * .5;
        lit *= 1. - .55 * smoothstep(.62, .75, fbm(n * 3.2 + 9., 3));
    }

    /* Put out. */
    float smoke = fbm(vec3(p * 2.6 - vec2(t * .03, 0.), w * 2. + t * .03), 4);
    vec3 dark = vec3(.060, .046, .105) * smoke * smoke * 2.6 + stars(d, t, vec3(.6, .65, .8)) * .25;
    dark += vec3(.78, .60, 1.) * (exp(-abs(l - R) * 60.) * .75 + exp(-max(0., l - R) * 8.) * pow(ray, 3.) * .75) * smoothstep(R - .012, R, l);
    dark *= mix(.02, 1., smoothstep(R - .010, R + .004, l));
    /* It is also a clock. Twelve marks round it, and one hand, which on this side is only an edge of light. */
    float hour = a / TAU * 12., mark = abs(fract(hour + .5) - .5) * TAU / 12. * l, at = -.35 + t * .06;
    float ring = step(mark, .0045) * step(abs(l - .395), .020) + step(abs(l - .425), .0016) + step(abs(fract(a / TAU * 60. + .5) - .5) * TAU / 60. * l, .0018) * step(abs(l - .408), .008);
    vec2 hand = rot2(-at) * q;
    float needle = step(abs(hand.y), .010 * (1. - hand.x / .39)) * step(0., hand.x) * step(hand.x, .372);
    lit = mix(lit, vec3(.10, .025, .035), max(min(1., ring) * .85, needle * .9));
    dark += vec3(1., .74, .66) * min(1., ring) * .60 + vec3(.72, .56, 1.) * needle * .8;
    vec3 c = mix(lit, dark, gone) + mix(vec3(1., .66, .50), vec3(.84, .72, 1.), .5) * exp(-abs(tide) * 85.) * (.30 + .9 * reach) * smoothstep(.62, .2, l);

    /* The street. The light is behind them, so they all fall this way. */
    float under = p.y - .245;
    if (under > 0.) {
        float z = .115 / (under + .012);
        vec2 f = vec2(p.x * z * 4.6, z * 3.0);
        vec2 px = floor(f * 14.) / 14.;
        float slab = step(.955, max(abs(fract(px.x * .5) - .5), abs(fract(px.y * .5) - .5)) * 2.), grit = .75 + .35 * hash21(px * 14.) * (.4 + .6 * fbm(vec3(px * 2., 1.), 3));
        vec3 stone = mix(vec3(.60, .28, .20), vec3(.15, .13, .23), smoothstep(-.02, .02, p.x + (w - .5) * .35)) * grit * (1. - .45 * slab) * exp(-under * 1.6) * (.35 + .9 * exp(-abs(p.x) * 1.7));
        float m = 0.;
        for (int i = 0; i < 9; i++) {
            float n = float(i) + 2.;
            vec2 feet = vec2((n - 6.) * 1.02 + (hash11(n * 1.3) - .5) * .7, 7.4 - 3.7 * hash11(n * 4.1)), g = px - feet;
            /* Away from the light: outwards, and towards whoever is looking. */
            g.x -= feet.x * .12 * -g.y;
            m = max(m, someone(vec2(g.x / 1.25, -g.y / 3.4), n));
        }
        stone = mix(stone, vec3(.006, .006, .008), m * .96);
        c = mix(c, stone, smoothstep(0., .012, under)) + mix(vec3(1., .50, .34), vec3(.42, .34, .62), gone) * exp(-under * 38.) * .30;
    }
    /* Embers on one side, ash on the other, all of it going up. */
    for (int i = 0; i < 26; i++) {
        float f = float(i), h = hash11(f * 6.1), k = fract(t * (.03 + .04 * h) + h * 7.);
        vec2 e = p - vec2((hash11(f * 2.3) - .5) * 1.7 + .05 * sin(t * .6 + f), .5 - 1.1 * k);
        float s = .0018 + .0026 * hash11(f * 9.7);
        c = mix(c, p.x < 0. ? vec3(1., .66, .50) : vec3(.60, .50, .84), step(max(abs(e.x), abs(e.y)), s) * smoothstep(0., .15, k) * smoothstep(1., .6, k) * .85);
    }
    return c;
}
