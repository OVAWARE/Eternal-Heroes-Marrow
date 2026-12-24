#version 150
#moj_import <ascendant:backdrop.glsl>

/* A dead moon over black water, and what is looking back. */
vec3 theme(vec2 p, float t) {
    p.y = -p.y;
    float line = -.17; vec2 m = vec2(.02, .17); bool low = p.y < line;
    float wob = low ? (noise3(vec3(p.x * 7., (p.y - line) * 60. / (.12 + line - p.y), t * .7)) - .5) * .10 * smoothstep(0., .25, line - p.y) : 0.;
    vec2 q = low ? vec2(p.x + wob, 2. * line - p.y) : p, d = q - m;
    float r = length(d) / .20, an = atan(d.y, d.x), ray = fbm(vec3(cos(an) * 2.2, sin(an) * 2.2, t * .12 + r * .4), 4);
    vec3 c = mix(vec3(.010, .050, .042), vec3(.003, .008, .011), smoothstep(line, .45, q.y));
    c += vec3(.05, .16, .13) * pow(fbm(vec3(q * vec2(1.6, 3.4) + vec2(t * .015, 0.), 3.), 4), 2.) * .7;
    c += stars(normalize(vec3(q, 1.1)), t, vec3(.8, 1., .93)) * .5 * smoothstep(1.2, 2.2, r);
    c += vec3(.16, .92, .62) * smoothstep(.98, 1.03, r) * (exp(-(r - 1.) * 9.) * 1.5 + exp(-(r - 1.) * 1.7) * pow(ray, 1.7) * 1.4);
    c += vec3(.8, 1., .94) * exp(-pow((r - 1.02) * 30., 2.)) * (.6 + .7 * smoothstep(-.4, 1., sin(an - .7)));
    c = mix(c, vec3(.002, .004, .005), smoothstep(1.01, .97, r));
    /* Hills, and trees with nothing on them. */
    for (int i = 0; i < 2; i++) {
        float f = float(i), h = line + .035 + .05 * noise3(vec3(q.x * (2.6 + f * 2.) + f * 9., 1., 1.)) - .02 * f, cell = q.x * (13. + 7. * f) + f * 3.7, id = floor(cell), s = hash11(id + f * 31.);
        float x = fract(cell) - .5 - (s - .5) * .4, y = (q.y - h) * (13. + 7. * f), tall = .8 + 1.9 * s;
        float bough = min(abs(x + .06 * sin(y * 5. + s * 9.)) - .045 * (1. - y / tall), max(abs(abs(x) - fract(y * 1.3 + s) * .30) - .018, -min(1., (y - tall * .35) * 4.)));
        float tree = step(.35, s) * step(y, tall) * smoothstep(.02, -.01, bough);
        c = mix(c, mix(vec3(.004, .018, .016), vec3(.001, .004, .005), f), max(tree, smoothstep(.004, -.004, q.y - h)));
    }
    if (low) {
        float z = .10 / (line - p.y + .004);
        c = c * (.62 * exp(-(line - p.y) * 1.3)) + vec3(.16, .92, .62) * pow(ridge(vec3(p.x * z * 3., z * 5., t * .10), 3), 8.) * .5 * smoothstep(0., .10, line - p.y);
    }
    /* Eyes in the dark under the trees. */
    for (int i = 0; i < 9; i++) {
        float f = float(i), h = hash11(f * 5.1 + 2.), blink = smoothstep(.0, .05, abs(fract(t * (.07 + .05 * h) + h * 7.) - .5) - .02), size = .010 + .010 * hash11(f * 2.3);
        vec2 e = p - vec2(-.80 + 1.7 * hash11(f * 3.7), line - .02 - .20 * h * h);
        e = vec2(abs(e.x) - size * 1.5, e.y / max(.08, blink)); e = rot2(.4) * e;
        c += vec3(.45, 1.5, 1.05) * smoothstep(1., .5, length(vec2(e.x, e.y * 2.2) / size)) + vec3(.10, .60, .40) * exp(-length(e) / size * .9) * .35 * blink;
    }
    return c;
}
