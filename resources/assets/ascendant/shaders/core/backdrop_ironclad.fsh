#version 150
#moj_import <ascendant:backdrop.glsl>

/* Looking straight into the reactor: plasma chasing itself round a ring, and light getting out between the coils. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(0., t * .02, t * .02), 3);
    vec3 c = vec3(.008, .013, .026) + vec3(.03, .15, .30) * pow(fbm(d * 2.6 + w * 1.8, 4), 2.) * 1.5 + vec3(.95, .20, .05) * pow(fbm(d * 3. - w * 1.8 + 6., 4), 2.) * 1.5 * smoothstep(.30, .80, length(p)) + stars(d, t, vec3(1., .86, .70)) * .6;
    vec2 q = p - vec2(0., -.03);
    float l = length(q) + 1.0e-3, a = atan(q.y, q.x), R = .285, off = (l - R) / .066, spin = a + t * .07;
    /* Smoke, with the light coming through it in shafts. */
    float smoke = fbm(vec3(q * 2.8, t * .10) + w, 4), gap = pow(.5 - .5 * cos(spin * 10. + (smoke - .5) * 1.4), 2.);
    float shaft = pow(ridge(vec3(cos(a) * 3., sin(a) * 3., l * .8 - t * .22), 4), 3.);
    c += (vec3(.10, .52, 1.) * gap * (.15 + 5.5 * smoke * smoke * smoke) + vec3(.16, .60, 1.) * shaft * 2.6 + vec3(1., .46, .12) * pow(ridge(vec3(cos(a) * 1.8, sin(a) * 1.8, l * 1.7 - t * .30 + w), 4), 4.) * 2.2) * exp(-max(0., l - R) * 3.1) * smoothstep(R + .02, R + .13, l) * .8;
    /* The ring. Filaments are wound round it, so they lean one way over the top and the other way underneath. */
    float depth = sqrt(max(0., 1. - off * off)), twist = asin(clamp(off, -1., 1.));
    vec3 tube = vec3(cos(a) * 3.2, sin(a) * 3.2, twist * .75 - t * .55);
    float an = a * 1. + twist * .22 - t * .30, n = fbm(tube * 1.3, 3);
    float f1 = ridge(vec3(cos(an) * 4.2, sin(an) * 4.2, twist * .9 - t * .4 + n), 4), f2 = ridge(vec3(cos(an * 1. + 1.) * 9., sin(an + 1.) * 9., twist * 1.6 + t * .7), 3);
    float wave = (noise3(vec3(q * 14., t * .8)) - .5) * .06;
    float body = smoothstep(1.35, .35, abs(off + wave * 7.)), seg = abs(fract((spin + twist * .10) * 10. / TAU + .5) - .5), coil = smoothstep(.02, .24, seg + (n - .5) * .12);
    vec3 plasma = vec3(.05, .34, .85) * (.35 + n) + vec3(.16, .72, 1.) * pow(f1, 3.6) * 4.2 + vec3(.85, .97, 1.) * pow(f2, 6.) * 5.;
    c = mix(c, plasma * (.28 + .52 * depth), body);
    /* Ten coils pinch it. They are only ever seen as shadow, with warm metal where the light catches the near face. */
    float bar = (1. - coil) * exp(-pow(off / 1.45, 4.)), grain = ridge(vec3(q * 9., 4.), 3);
    c = mix(c, vec3(.012, .014, .028) + vec3(1., .42, .10) * pow(grain, 3.) * 1.1 * exp(-pow((off + .8) * 1.3, 2.)), bar * .90);
    c += vec3(.35, .88, 1.) * exp(-abs(seg - .15) * 22.) * exp(-off * off * 1.6) * (.25 + n) * .8;
    c += vec3(.12, .60, 1.) * (exp(-abs(l - R) * 11.) * .50 + exp(-abs(l - R + .105) * 70.) * .55 * (.3 + 1.3 * n) + exp(-abs(l - R - .118) * 70.) * .40 * (.2 + 1.5 * smoke));
    /* Arcs from the ring in to the middle. */
    float in_ = smoothstep(R - .05, R - .13, l), arcs = ridge(vec3(cos(a + w * 1.6) * 2.6, sin(a + w * 1.6) * 2.6, l * 2.4 + t * .5), 4);
    c += (vec3(.14, .62, 1.) * pow(arcs, 5.) * 5. * exp(-l * 3.2) + vec3(.10, .46, .90) * exp(-l * 5.5) * .75 + vec3(.9, .98, 1.) * exp(-l * l * 60.) * .55) * in_;
    /* Sparks off the metal. */
    for (int i = 0; i < 26; i++) {
        float f = float(i), h = hash11(f * 7.3 + 1.), k = fract(t * (.10 + .13 * h) + h * 9.), dir = f * 2.399 + .6 * k * (h - .5);
        vec2 to = vec2(cos(dir), sin(dir)), at = to * (R + .10 + .85 * k) + vec2(0., .20 * k * k), e = q - at;
        float along = dot(e, to), side = dot(e, vec2(-to.y, to.x));
        c += mix(vec3(1., .62, .20), vec3(1., .92, .70), h) * exp(-side * side * 190000.) * exp(-along * along * 2600.) * (1. - k) * smoothstep(0., .08, k) * 2.2;
        c += vec3(1., .45, .10) * exp(-length(e) * 60.) * (1. - k) * .25;
    }
    return c;
}
