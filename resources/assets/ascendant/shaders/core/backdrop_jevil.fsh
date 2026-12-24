#version 150
#moj_import <ascendant:backdrop.glsl>

/* Under a merry-go-round that will not stop: lamps smeared into rings, and coloured light turning in the smoke. */
vec3 theme(vec2 p, float t) {
    p.y = -p.y;
    vec3 d = normalize(vec3(p, 1.1)), violet = vec3(.50, .16, 1.), gold = vec3(1., .66, .18), lime = vec3(.52, 1., .22);
    float w = fbm(d * 2.2 + vec3(t * .02, 0., t * .03), 3);
    vec3 c = vec3(.014, .007, .030) + vec3(.26, .05, .52) * pow(fbm(d * 2.6 + w * 1.9, 4), 2.) * 1.8 + vec3(.10, .26, .05) * pow(fbm(d * 3.1 - w * 1.6 + 8., 4), 2.) * 1.3 * smoothstep(.1, .8, length(p));
    c += stars(d, t, vec3(.92, .84, 1.)) * .6;
    /* The canopy: beams fanning down from the hub, wound round by the turning. */
    vec2 hub = vec2(0., .36), q = p - hub;
    vec2 e = vec2(q.x, q.y * 2.1);
    float l = length(e) + 1.0e-3, a = atan(e.y, e.x), lr = log(l + .05), turn = a + lr * .85 - t * .16;
    float smoke = fbm(vec3(cos(turn) * 1.8, sin(turn) * 1.8, lr * 1.3 + t * .10) + w, 4);
    float strip = .5 + .5 * sin(turn * 12. + (smoke - .5) * 3.2), hair = ridge(vec3(cos(turn) * 5., sin(turn) * 5., lr * 1.1 - t * .12), 4);
    vec3 dye = mix(violet, mix(gold, lime, smoothstep(.35, .65, .5 + .5 * sin(turn * 3. + 1.))), smoothstep(.55, .95, strip));
    float fall = exp(-l * 1.35) * smoothstep(.02, .22, l);
    c += dye * (pow(strip, 2.) * smoke * smoke * 1.5 + pow(hair, 4.5) * 3.6) * fall;
    c += vec3(1., .74, .36) * exp(-l * 6.) * .85 + vec3(1., .93, .80) * exp(-l * l * 160.) * 1.1;
    /* Three rings of lamps, each going its own way, with the trail every lamp leaves. */
    for (int i = 0; i < 3; i++) {
        float f = float(i), R = .42 + .27 * f, n = 14. + 6. * f, sp = (i == 1 ? -1. : 1.) * (.34 - .07 * f), y0 = .27 - .125 * f;
        vec2 o = vec2(p.x, (p.y - y0 - .012 * sin(p.x * 5. + t * .9 + f * 2.)) * 3.6);
        float r = length(o), an = atan(o.y, o.x), u = (an - t * sp) * n / TAU, id = mod(floor(u), n), x = fract(u) - .5, near = .45 + .55 * smoothstep(.5, -1., sin(an));
        float off = (r - R) / mix(3.2, 1., abs(cos(an))), arc = x * TAU / n * R * mix(1., .30, abs(cos(an)));
        float beat = .45 + .55 * step(.5, fract((id - floor(t * 5.)) / 3. + .1)), dist = length(vec2(off, arc));
        vec3 tint = mod(id, 3.) < .5 ? lime : mod(id, 3.) < 1.5 ? gold : mix(violet, vec3(1.), .25);
        float back = sp > 0. ? -x : x;
        c += (vec3(1., .95, .84) * exp(-dist * dist * 26000.) * 2.2 + tint * (exp(-dist * 75.) * .95 + exp(-dist * 20.) * .13)) * beat * near;
        c += tint * exp(-abs(off) * 170.) * smoothstep(-.03, .02, back) * pow(max(0., 1. - back * 2.), 2.) * .75 * near + mix(gold, violet, .5) * exp(-abs(off) * 26.) * .055 * near * (.4 + 1.2 * smoke);
    }
    /* A floor polished enough to have it all twice. */
    float low = -.20 - p.y;
    if (low > -.05) {
        float z = .15 / (max(low, 0.) + .025);
        vec2 g = rot2(-t * .10) * vec2(p.x * z * 1.5, z * 1.15 - 3.2);
        float fr = length(g), fa = atan(g.y, g.x), swirl = fa + fr * .35, sheen = fbm(vec3(p.x * z * 2., z * 3., t * .12), 4);
        vec3 gl = mix(violet, gold, smoothstep(.45, .8, .5 + .5 * sin(swirl * 6.)));
        vec3 fl = vec3(.012, .006, .026) + gl * (pow(ridge(vec3(cos(swirl) * 2.4, sin(swirl) * 2.4, fr * .8 - t * .10), 4), 4.) * 2.2 + .22 * sheen * sheen) * (.25 + exp(-abs(p.x) * 1.7)) * smoothstep(9., 1., fr);
        fl += vec3(1., .66, .30) * exp(-abs(p.x) * (5. + 8. * sheen)) * exp(-low * 6.) * .38;
        c = mix(c, fl, smoothstep(-.05, .03, low) * .88);
        c += vec3(.62, .30, 1.) * exp(-abs(low) * 34.) * .15;
    }
    /* Sparks in the four colours, near ones out of focus. */
    for (int i = 0; i < 16; i++) {
        float f = float(i), h = hash11(f * 3.7 + 1.), k = fract(h * 7. + t * (.018 + .022 * h)), on = smoothstep(0., .15, k) * smoothstep(1., .75, k) * (.65 + .35 * sin(t * 2. + f * 4.));
        vec2 v = p - vec2(-.90 + 1.8 * hash11(f * 5.3 + 2.) + .06 * sin(t * .4 + f + k * 5.), k * 1.2 - .60);
        vec3 tint = pipColor(mod(f, 4.));
        if (i < 12) c += mix(tint, vec3(1.), .25) * glint(v, .035 + .055 * hash11(f * 9.1), 4., t * .3 + f) * on;
        else c += tint * smoothstep(.055, .020, length(v)) * (.07 + .06 * smoothstep(.02, .045, length(v))) * on;
    }
    return c;
}
