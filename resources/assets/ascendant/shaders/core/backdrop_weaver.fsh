#version 150
#moj_import <ascendant:backdrop.glsl>

/* Silk strung across the dark, and light running along it. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(0., t * .015, t * .02), 3);
    vec3 c = vec3(.012, .009, .013) + vec3(.34, .018, .035) * pow(fbm(d * 2.6 + w * 1.9, 4), 2.) * 1.7 + vec3(.09, .07, .11) * pow(fbm(d * 3.1 - w * 1.5 + 5., 4), 2.) * 1.5;
    c += stars(d, t, vec3(1., .90, .90)) * .7;
    vec2 mid = vec2(0., -.10);
    float glow = exp(-length(p - mid) * 3.);
    c += vec3(.62, .03, .06) * glow * .20 + vec3(.92, .05, .08) * pow(ridge(vec3(p * 1.5 + w, t * .06), 4), 5.) * 1.3 * exp(-length(p - mid) * 1.7);
    /* One web close to, two more far behind it and out of focus. */
    for (int i = 0; i < 3; i++) {
        float f = float(i), size = i == 0 ? 1. : 1.5 - .35 * f, n = 17. - 2. * f, soft_ = i == 0 ? 1. : 5.;
        vec2 q = rot2(.5 * f + .02 * sin(t * .22 + f)) * (p - (i == 0 ? mid : i == 1 ? vec2(-.74, .24) : vec2(.80, -.26))) * size;
        q += (vec2(noise3(vec3(q * 1.3, t * .16 + f * 7.)), noise3(vec3(q * 1.3 + 9., t * .16 + f * 7.))) - .5) * .035;
        float l = length(q), sect = (atan(q.y, q.x) / TAU + .5) * n, id = mod(floor(sect), n), k = fract(sect), aa = .0015 * size * soft_;
        float spoke = min(k, 1. - k) * TAU / n * l;
        /* Rounds: each span pulled in toward the middle, a little apart from its neighbours. */
        float r = l * (1. + .13 * (1. - pow(k * 2. - 1., 2.))), row = pow(r, .80) * 13., rid = floor(row), rd = abs(fract(row) - .5) * r / max(.4, row * .80);
        float there = step(.05, hash21(vec2(rid + f * 3., id))) * step(1.2, row), fade = exp(-l * (i == 0 ? 1.15 : 2.3)) * (i == 0 ? 1. : .42);
        float pulse = pow(.5 + .5 * sin(l * 6. - t * (1.1 + .5 * hash11(id + f)) + hash11(id * 3. + f) * 30.), 16.), run = pow(.5 + .5 * sin(sect * .9 + rid * 2.4 - t * .9), 26.);
        c += (mix(vec3(.74, .69, .70), vec3(1., .34, .34), pulse) * exp(-pow(spoke / aa, 2.) * .5) * (.55 + 1.3 * pulse) + vec3(1., .06, .10) * exp(-spoke * 80.) * pulse * .30) * fade * smoothstep(.0, .05, l);
        c += (mix(vec3(.66, .60, .62), vec3(1., .34, .34), run) * exp(-pow(rd / aa, 2.) * .5) * (.42 + 1.4 * run) + vec3(1., .06, .10) * exp(-rd * 85.) * run * .24) * there * fade;
        /* Dew where they cross. */
        float bead = length(vec2(spoke, rd)), h = hash21(vec2(rid, floor(sect + .5) + f * 5.));
        c += vec3(1., .92, .90) * (exp(-bead * bead * 52000. / soft_) * 1.8 + exp(-bead * 120.) * .3) * step(.66, h) * step(1.2, row) * (.55 + .55 * sin(t * 1.6 + h * 40.)) * fade;
    }
    return c;
}
