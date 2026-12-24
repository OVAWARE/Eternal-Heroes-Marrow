#version 150
#moj_import <ascendant:backdrop.glsl>

/* A black sun, burning. Now and then something goes straight through the picture. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.3 + vec3(0., t * .05, t * .02), 3);
    vec3 c = vec3(.016, .003, .006) + vec3(.42, .016, .026) * pow(fbm(d * 2.7 + w * 1.9 + vec3(0., t * .04, 0.), 4), 2.) * 1.9;
    vec2 q = p - vec2(0., -.05);
    float l = length(q), a = atan(q.y, q.x), R = .345;
    /* Corona, dragged upward the way flame is. */
    vec2 u = q + vec2(0., max(0., l - R) * .55);
    float ua = atan(u.y, u.x), ul = length(u), n = fbm(vec3(q * 3., t * .3), 3);
    float tongues = ridge(vec3(cos(ua) * 2.1, sin(ua) * 2.1, ul * 3. - t * .55 + n), 4), hair = ridge(vec3(cos(ua) * 5.2, sin(ua) * 5.2, ul * 2.2 - t * .8 + 5. + n), 3);
    float out_ = max(0., ul - R + .02);
    c += vec3(1., .06, .04) * (pow(tongues, 3.6) * 3.6 * exp(-out_ * 4.6) + exp(-out_ * 7.) * .42) + vec3(1., .34, .10) * pow(hair, 5.) * 4. * exp(-out_ * 8.5);
    float disc = smoothstep(R + .006, R - .010, l + (n - .5) * .018);
    c = mix(c, vec3(.010, .001, .004) + vec3(.30, .012, .02) * pow(fbm(vec3(q * 5., t * .06), 4), 3.) * 1.2, disc);
    c += vec3(1., .42, .24) * exp(-abs(l - R) * 85.) * (.35 + .9 * n) + vec3(1., .10, .06) * exp(-abs(l - R) * 18.) * .30;
    /* Embers. */
    for (int i = 0; i < 3; i++) {
        float f = float(i), k = 7. + 5. * f;
        vec2 g = vec2(p.x + .04 * sin(p.y * 6. + t * .8 + f * 2.), p.y + t * (.07 + .03 * f)) * k, id = floor(g), s = fract(g) - .5;
        float h = hash21(id + f * 17.);
        s += (vec2(hash21(id + 3.), hash21(id + 8.)) - .5) * .7;
        c += vec3(1., .30, .10) * step(.70, h) * exp(-dot(s, s) * 210.) * (.5 + .5 * sin(t * 3. + h * 60.)) * smoothstep(-.6, .3, p.y) * 1.3;
    }
    /* Cuts: a hairline that opens, glows, and is gone. */
    for (int i = 0; i < 4; i++) {
        float f = float(i), b = t * .42 + f * .29, id = floor(b), k = fract(b), an = hash21(vec2(id, f)) * 3.1;
        vec2 m = vec2(cos(an), sin(an)), o = (vec2(hash21(vec2(id, f + 5.)), hash21(vec2(id, f + 9.))) - .5) * vec2(1.5, .7);
        float along = dot(p - o, vec2(-m.y, m.x)) / .52, e = dot(p - o, m) + .035 * along * along;
        float on = max(0., 1. - along * along) * exp(-k * 5.) * smoothstep(-1.1, -.8, k * 14. - 1. - along);
        c = c * (1. - .8 * exp(-abs(e) * 60.) * on) + (vec3(1., .88, .82) * exp(-abs(e) * 620.) * 1.5 + vec3(1., .07, .06) * exp(-abs(e) * 38.) * .55) * on;
    }
    return c;
}
