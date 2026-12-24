#version 150
#moj_import <ascendant:backdrop.glsl>

/* What it came out of: a hole with a bright edge, and stars going round on their way in. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    vec2 q = rot2(-.30) * (p - vec2(0., -.04));
    float hole = length(q), R = .235;
    /* Light bends round it, so the far sky is pulled into the rim. */
    vec3 bent = normalize(vec3(p * (1. - .10 / (hole * hole * 3. + .10)), 1.1));
    float w = fbm(bent * 2.2 + vec3(0., 0., t * .02), 3);
    vec3 c = vec3(.010, .007, .020) + vec3(.17, .07, .36) * pow(fbm(bent * 2.7 + w * 1.8, 4), 2.) * 1.6;
    c += stars(bent, t, vec3(.95, .92, 1.));
    /* The disc it is all falling along, seen at a slant. */
    vec2 e = vec2(q.x, q.y * 2.5);
    float l = length(e), a = atan(e.y, e.x), lr = log(l + .02), sw = a + 2.6 * lr + t * .32;
    float arms = ridge(vec3(cos(sw) * 1.6, sin(sw) * 1.6, lr * 1.5 + t * .10), 4), dust = ridge(vec3(cos(sw + 1.) * 4., sin(sw + 1.) * 4., lr * 2. + t * .16), 3);
    float band = smoothstep(R * .95, R * 1.7, l) * exp(-max(0., l - R) * 2.3), front = q.y > 0. ? 1. : smoothstep(R * .98, R * 1.06, hole);
    vec3 hot = mix(vec3(.46, .24, 1.), vec3(1., .05, .16), smoothstep(-.55, .75, sin(a * 1. + lr * 2. + t * .2)));
    c += (hot * pow(arms, 3.6) * 4.4 + vec3(.93, .90, 1.) * pow(dust, 6.) * 4.6) * band * smoothstep(R * .97, R * 1.05, max(hole, q.y > 0. ? R * 1.2 : 0.)) * front;
    float shadow = smoothstep(R * 1.02, R * .95, hole) * (1. - band * step(0., q.y) * .85);
    c = mix(c, vec3(.004, .001, .009), shadow);
    c += (vec3(1., .97, 1.) * exp(-abs(hole - R * 1.03) * 210.) + vec3(.56, .36, 1.) * exp(-abs(hole - R * 1.03) * 26.) * .42) * (.62 + .38 * sin(a - 1. + t * .3));
    /* Stars being drawn in: sharp points, not shapes. */
    for (int i = 0; i < 14; i++) {
        float f = float(i), h = hash11(f * 7.3), k = fract(t * (.022 + .014 * h) + h * 9.), z = 1. - k;
        float an = f * 2.399 + 3.2 * k * k + t * .05, dist = R * 1.9 + (1.15 - R * 1.9) * z * z;
        vec2 at = vec2(cos(an) * dist, sin(an) * dist * .62);
        float on = smoothstep(0., .15, k) * smoothstep(1., .85, k);
        c += mix(vec3(.90, .87, 1.), vec3(1., .10, .20), step(.72, hash11(f * 3.1))) * glint(q - at, .05 + .06 * h, 6., f + t * .2) * on;
    }
    return c;
}
