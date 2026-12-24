#version 150
#moj_import <ascendant:backdrop.glsl>

/* Inside the storm he runs in. Everything is moving away from him, and it is all charged. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float l = length(p) + 1.0e-3, a = atan(p.y, p.x), lr = log(l);
    float w = fbm(vec3(cos(a) * 1.3, sin(a) * 1.3, lr * 1.1 - t * .35), 3);
    float an = a + lr * .30 + w * .62;
    vec3 c = vec3(.020, .010, .010);
    c += vec3(.62, .20, .03) * pow(fbm(vec3(cos(an) * 1.9, sin(an) * 1.9, lr * 1.6 - t * .7), 4), 2.4) * 1.7 * smoothstep(.02, .7, l);
    /* Filaments rushing outward, thinner and faster the further in. */
    float f1 = ridge(vec3(cos(an) * 3.4, sin(an) * 3.4, lr * .85 - t * .95), 4), f2 = ridge(vec3(cos(an) * 6., sin(an) * 6., lr * .55 - t * 1.4 + 4.), 3);
    c += vec3(1., .42, .06) * pow(f1, 5.) * 4.6 * smoothstep(.03, .45, l) + vec3(1., .80, .36) * pow(f2, 7.) * 5.5 * smoothstep(.10, .60, l);
    c += vec3(1., .50, .12) * exp(-l * 3.4) * .50;
    for (int i = 0; i < 3; i++) {
        float f = float(i), beat = floor(t * 6. + f * .37), on = step(.35, hash11(beat * 1.7 + f * 5.)) * (1. - fract(t * 6. + f * .37) * .6);
        vec2 q = rot2((f - 1.) * .34 + .12 * (hash11(beat + f) - .5)) * (p - vec2((f - 1.) * .52, 0.));
        float k = bolt(q, beat, f + 1.), arc = bolt(rot2(.5 - f * .5) * q, beat + 3., f + 5.);
        c += (vec3(1., .46, .08) * (.55 * exp(-k * 42.) + .22 * exp(-k * 9.)) + vec3(1., .93, .76) * exp(-k * k * 26000.) * 2.6) * on;
        c += (vec3(1., .50, .12) * exp(-arc * 55.) * .4 + vec3(1., .9, .7) * exp(-arc * arc * 60000.) * 1.3) * on * smoothstep(.45, .0, abs(q.y - .12 + .2 * f));
    }
    return c;
}
