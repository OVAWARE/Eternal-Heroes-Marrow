#version 150
#moj_import <ascendant:backdrop.glsl>

/* A garden at midnight, and one flower in it made of nothing but light. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(t * .015, 0., t * .02), 3);
    vec3 c = vec3(.016, .012, .034) + vec3(.34, .07, .30) * pow(fbm(d * 2.6 + w * 1.8, 4), 2.) * 1.5 + vec3(.05, .30, .12) * pow(fbm(d * 3. - w * 1.6 + 9., 4), 2.) * 1.2 * smoothstep(-.35, .45, p.y);
    c += stars(d, t, vec3(1., .92, .86));
    /* Three rings of petals, each turning its own way, brightest along the edge and veined like a real one. */
    vec2 q = p - vec2(0., -.03);
    float l = length(q), a = atan(q.y, q.x), warp = (fbm(vec3(q * 3.2, t * .12), 3) - .5);
    for (int i = 0; i < 3; i++) {
        float f = float(i), an = a + warp * .55 + t * (.05 - .035 * f) + f * .52;
        float reach = (.62 - .15 * f) * (.34 + .66 * pow(abs(cos(an * 3.)), .62)) * (1. + .03 * sin(t * .8 + f * 2.));
        float in_ = l / reach, edge = exp(-abs(in_ - 1.) * 15.), body = smoothstep(1.02, .2, in_);
        float vein = pow(ridge(vec3(cos(an) * 3.2, sin(an) * 3.2, l * 2. - t * .16 + f * 5.), 3), 3.);
        vec3 tint = i == 0 ? vec3(1., .20, .46) : i == 1 ? vec3(1., .44, .16) : vec3(1., .78, .20);
        c += tint * (edge * .42 + body * (.10 + vein * 1.5)) * exp(-l * 1.5) * (.75 + .2 * f);
    }
    c += vec3(1., .80, .34) * exp(-l * 6.5) * .9;
    /* The six friends, going round it. */
    for (int i = 0; i < 6; i++) {
        float f = float(i), an = f * TAU / 6. + t * .16;
        vec2 at = vec2(cos(an) * .74, sin(an) * .30 - .02), e = p - at;
        float k = length(e), back = .55 + .45 * sin(an);
        c += rainbow(f / 6.) * (exp(-k * 13.) * .9 + exp(-k * k * 900.) * 1.2) * back;
    }
    /* Pollen, near and far. */
    for (int i = 0; i < 3; i++) {
        float f = float(i), n = 5. + f * 4.;
        vec2 g = vec2(p.x + .05 * sin(p.y * 4. + t * .3 + f), p.y + t * (.022 + .012 * f)) * n, id = floor(g), s = fract(g) - .5;
        float h = hash21(id + f * 31.);
        s += (vec2(hash21(id + 3.), hash21(id + 8.)) - .5) * .6;
        c += mix(vec3(1., .74, .24), vec3(1., .46, .66), hash21(id + 5.)) * step(.62, h) * (exp(-dot(s, s) * (70. + 60. * f))) * (.35 + .35 * sin(t * 1.3 + h * 50.)) * (.9 - .2 * f);
    }
    return c;
}
