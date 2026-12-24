#version 150
#moj_import <ascendant:backdrop.glsl>

/* Night, and the mountain has gone up. The cloud makes its own lightning. */
vec3 theme(vec2 p, float t) {
    p.y = -p.y;
    vec2 top = vec2(0., -.05), q = p - top;
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(t * .02, 0., t * .02), 3), far = length(q);
    /* Sky, and the glow on the undersides of everything in it. */
    vec3 c = vec3(.014, .008, .014) + vec3(.44, .085, .022) * pow(fbm(d * 2.8 + w * 1.9, 4), 2.) * 1.7 * (.35 + exp(-far * 1.8));
    c += stars(d, t, vec3(1., .86, .74)) * .6 * smoothstep(.1, .5, abs(p.x));
    c += vec3(1., .30, .06) * exp(-far * 4.) * .7;
    /* The column. It is lit from below, so each billow is bright on the side that faces the crater. */
    float rise = max(0., q.y), wide = .10 + 1.25 * pow(rise, .85), lean = q.x + .10 * rise * sin(t * .1);
    vec3 s = vec3(lean * 3.4 / (.45 + rise), q.y * 4.2 - t * .20, t * .05);
    float roll = fbm(s * .8, 3), n = fbm(s * 1.25 + roll * 1.9, 5), m = fbm(s * 1.25 + roll * 1.9 + vec3(-lean * .7, -.22, .05), 5);
    float dens = smoothstep(.02, .30, n * 1.15 - .52 * abs(lean) / wide) * smoothstep(-.03, .05, q.y), lit = clamp(.42 + (n - m) * 4.2, 0., 1.5);
    vec3 ash = mix(vec3(.030, .020, .026), vec3(.30, .16, .13), lit * (.30 + .7 * exp(-rise * 1.6)));
    ash += vec3(1., .26, .05) * pow(lit, 2.) * exp(-rise * 3.4) * .95 + vec3(1., .52, .14) * pow(ridge(s * .9 + roll * 1.4 - vec3(0., t * .25, 0.), 4), 5.) * exp(-rise * 4.2) * 4.2;
    c = mix(c, ash, dens);
    /* Lightning, forked, inside it. */
    for (int i = 0; i < 3; i++) {
        float f = float(i), beat = floor(t * 1.3 + f * .37), k = fract(t * 1.3 + f * .37), on = step(.42, hash11(beat * 1.7 + f * 5.)) * exp(-k * 4.5) * (.6 + .4 * step(.5, fract(k * 9.)));
        vec2 o = vec2((hash11(beat * 3.1 + f) - .5) * .9, .24 + .16 * hash11(beat + f * 7.)), e = rot2((hash11(beat * 2.3 + f * 3.) - .5) * 1.9) * (q - o);
        float x = bolt(e, beat, f + 1.), y = bolt(rot2(.6) * (e - vec2(0., .06)), beat + 5., f + 4.), span = smoothstep(.26, .04, abs(e.y));
        c += (vec3(.62, .42, 1.) * (exp(-x * 45.) * .40 + exp(-length(e) * 5.) * .55 * dens) + vec3(1., .92, 1.) * (exp(-x * x * 40000.) * 2.4 + exp(-y * y * 90000.) * 1.2 * step(0., e.y))) * on * span;
    }
    /* Fire standing in the crater. */
    float jet = ridge(vec3(q.x * 7., q.y * 3.2 - t * 1.1, t * .2), 4);
    c += vec3(1., .46, .10) * pow(jet, 3.) * 4.5 * exp(-abs(q.x) * (13. - 9. * min(1., rise * 2.))) * exp(-rise * 5.5) * smoothstep(-.04, .03, q.y);
    /* The mountain: a long slope, rough, with the light running down the gullies. */
    float x = abs(q.x), slope = -.60 * x / (1. + .55 * x) - .012 * smoothstep(.10, .0, x) + (fbm(vec3(q.x * 7., 1., 3.), 4) - .5) * .075 * smoothstep(.02, .25, x);
    float under = slope - q.y, rock = smoothstep(-.003, .005, under);
    if (rock > 0.) {
        float fall = max(0., -q.y), way = q.x / (.10 + fall), run = fall * 2.2;
        float g1 = fbm(vec3(way * 5., run * 2.4, 5.), 5), g2 = fbm(vec3(way * 5. + .22 * sign(q.x + .001), run * 2.4 - .16, 5.), 5);
        vec3 stone = mix(vec3(.014, .009, .012), vec3(.34, .115, .055), clamp(.30 + (g1 - g2) * 3.4, 0., 1.) * (.18 + exp(-fall * 5.)));
        float bend = (fbm(vec3(way * 1.4, run * 1.5, 9.), 3) - .5) * 1.5;
        float river = ridge(vec3((way + bend) * 1.9, run * .50 - t * .035, 2.), 3), hot = .55 + .75 * noise3(vec3(way * 6., run * 6. - t * .9, 3.));
        stone += (vec3(1., .18, .03) * pow(river, 7.) * 3.2 + vec3(1., .66, .20) * pow(river, 18.) * 46.) * hot * exp(-fall * 1.3) * (1. - .5 * smoothstep(.5, 1.1, x));
        stone += vec3(1., .42, .10) * exp(-max(0., under) * 55.) * exp(-x * 4.5) * 1.1;
        c = mix(c, stone, rock);
    }
    /* What has already come down: a lake with a skin on it. */
    float line = -.33 + .012 * noise3(vec3(p.x * 6., 2., 2.)), low = line - p.y;
    if (low > 0.) {
        float z = .16 / (low + .03);
        vec3 f = vec3(p.x * z * 1.5, z * 1.7 + t * .03, t * .03);
        float skin = fbm(f * 1.4, 4), v = ridge(f * .75 + skin * .5, 4), v2 = ridge(f * 1.9 + 7., 3);
        vec3 lake = vec3(.030, .014, .014) + vec3(.16, .040, .018) * skin + vec3(1., .22, .03) * pow(v, 4.) * 2.6 + vec3(1., .70, .24) * pow(v, 10.) * 9. + vec3(1., .30, .05) * pow(v2, 6.) * 1.1;
        lake += vec3(1., .36, .08) * exp(-abs(p.x) * 4.) * (.12 + .45 * pow(skin, 2.));
        c = mix(c, lake, smoothstep(0., .015, low));
    }
    c += vec3(1., .34, .07) * exp(-abs(low) * 42.) * (.10 + .32 * exp(-abs(p.x) * 2.));
    /* Bombs, on their way back down, and embers that never will be. */
    for (int i = 0; i < 12; i++) {
        float f = float(i), v = t * (.16 + .08 * hash11(f)) + hash11(f * 3.1), k = fract(v), dir = (hash11(f * 7. + floor(v)) - .5) * 1.7, drop = k * k * .95;
        vec2 at = vec2(sin(dir) * .85 * k, .72 * k - drop), go = normalize(vec2(sin(dir) * .85, .72 - 1.9 * k)), e = q - at;
        float back = dot(e, go), side = dot(e, vec2(-go.y, go.x)), tail = smoothstep(.012, -.004, back) * exp(min(0., back) * 26.);
        c += (vec3(1., .40, .08) * exp(-abs(side) * 190.) * tail * .9 + vec3(1., .86, .56) * exp(-dot(e, e) * 42000.) * 2.2) * (1.1 - k) * smoothstep(0., .06, k);
    }
    for (int i = 0; i < 3; i++) {
        float f = float(i), k = 6. + 5. * f;
        vec2 g = vec2(p.x + .05 * sin(p.y * 5. + t * .7 + f * 2.) - t * .02, p.y - t * (.05 + .025 * f)) * k, id = floor(g), s2 = fract(g) - .5;
        float h = hash21(id + f * 17.);
        s2 += (vec2(hash21(id + 3.), hash21(id + 8.)) - .5) * .7;
        c += vec3(1., .42, .12) * step(.68, h) * (exp(-dot(s2, s2) * 260.) * 1.3 + exp(-dot(s2, s2) * 40.) * .10) * (.5 + .5 * sin(t * 2.6 + h * 60.)) * smoothstep(.55, -.2, p.y);
    }
    return c;
}
