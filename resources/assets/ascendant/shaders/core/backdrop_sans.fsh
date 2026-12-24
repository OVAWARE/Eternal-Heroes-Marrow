#version 150
#moj_import <ascendant:backdrop.glsl>
#moj_import <ascendant:hall.glsl>

/* A golden hall, late in the afternoon. The sun comes in low through every window and lies across the floor. */
vec3 theme(vec2 p, float t) {
    p.y = -p.y;
    vec3 o = vec3(-3.4 + .5 * sin(t * .07), 3.7 + .15 * sin(t * .11), t * .35), d = normalize(vec3(p.x + .04 + .02 * sin(t * .05), p.y + .10, 1.02));
    float s, s2;
    vec3 c = hall(o, d, t, 6., s), hit = o + d * s;
    if (hit.y < .06) {
        /* The floor has all of it again, upside down and out of focus. */
        vec3 r = normalize(d * vec3(1., -1., 1.) + (hash33(floor(hit * 6.)) - .5) * .045);
        c = mix(c, hall(vec3(hit.x, .06, hit.z), r, t, 3., s2), .12 + .42 * pow(1. - abs(d.y), 5.));
    }
    c *= .74;
    c += shafts(o, d, s, t, hash21(gl_FragCoord.xy)) * 1.15;
    /* The way out, a long way off. */
    float end = length(p - vec2(-.04, -.10));
    c += vec3(1., .74, .34) * (exp(-end * 9.) * .55 + exp(-end * 3.2) * .14);
    /* Dust, turning over in it. */
    for (int i = 0; i < 26; i++) {
        float f = float(i), h = hash11(f * 2.9 + 1.), z = 1.2 + 5. * hash11(f * 7.1), k = fract(hash11(f * 4.3) + t * (.008 + .012 * h));
        vec2 v = p - vec2(-.95 + 1.9 * h + .05 * sin(t * .3 + f * 2.), .58 - 1.16 * k + .03 * sin(t * .5 + f));
        float size = .012 / z + .0012, lit = (.35 + .65 * step(.45, noise3(vec3(h * 9., k * 4., f)))) * smoothstep(0., .1, k) * smoothstep(1., .9, k), on = .5 + .5 * sin(t * (1. + h) + f * 3.);
        if (z < 1.9) c += vec3(1., .78, .42) * smoothstep(.030, .012, length(v)) * .09 * lit;
        else c += vec3(1., .86, .56) * exp(-dot(v, v) / (size * size)) * 1.1 * lit * on;
    }
    return c;
}
