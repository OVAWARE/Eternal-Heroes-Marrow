#version 150
#moj_import <ascendant:backdrop.glsl>

/* The bottom of the hole. One shaft of daylight, a long way down, and the flowers that broke the fall. Everything on a grid, as if it were built. */
const vec3 LIGHT = vec3(1., .93, .70);
const vec2 HOLE = vec2(.0, 4.6);

/* How much of the daylight gets here: a column that leans a little and spreads as it falls. */
float shaft(vec3 q, float t) {
    vec2 c = HOLE + vec2(.10, -.05) * (9. - q.y);
    float r = 1.05 + .10 * (9. - q.y), d = length(q.xz - c);
    float a = atan(q.z - c.y, q.x - c.x), leaves = .78 + .22 * noise3(vec3(a * 2.2, 3., t * .12));
    return smoothstep(r, r * .55, d) * leaves;
}

/* A field of flowers, one to a cell, drawn as an upright sprite eleven pixels wide. @return rgb and cover */
vec4 bloom_(vec2 q, float seed, float near) {
    vec2 g = floor(q * 11.);
    if (g.x < 0. || g.x > 10. || g.y < 0. || g.y > 10.) return vec4(0.);
    vec2 h = g - vec2(5., 7.); float r = max(abs(h.x), abs(h.y)), s = abs(h.x) + abs(h.y);
    vec3 gold = mix(vec3(.98, .72, .06), vec3(1., .86, .22), step(.5, hash11(seed * 5.1)));
    if (r <= 1. && s <= 1.) return vec4(.72, .36, .03, 1.);
    if (r <= 3. && s <= 4. && !(r == 2. && s == 4.) && !(abs(h.x) == abs(h.y) && r > 2.)) return vec4(gold * (h.y > 0. ? 1.12 : h.y < -1. ? .74 : .95), 1.);
    if (h.x == 0. && g.y < 5.) return vec4(.16, .42, .10, 1.);
    if (g.y == 2. && (h.x == 1. || h.x == 2.) || g.y == 3. && (h.x == -1. || h.x == -2.)) return vec4(.24, .56, .14, 1.);
    return vec4(0.);
}

/* Old brick, in courses, with moss in the seams. */
vec3 brick(vec2 q, float seed) {
    vec2 b = vec2(q.x / .62, q.y / .30); float row = floor(b.y); b.x += .5 * mod(row, 2.);
    vec2 id = floor(b), f = fract(b), px = floor(vec2(f.x * 10., f.y * 5.));
    float h = hash21(id + seed), grain = hash21(id * 7. + px + seed);
    vec3 c = mix(vec3(.17, .13, .26), vec3(.29, .22, .38), h) * (.80 + .32 * grain);
    if (px.y == 4.) c *= 1.32;
    if (px.x == 0. || px.y == 0.) c = vec3(.055, .040, .095);
    float moss = noise3(vec3(id * .45, seed + 2.));
    return mix(c, vec3(.10, .27, .10) * (.7 + .6 * grain), step(.70, moss + .16 * grain) * .8);
}

vec3 theme(vec2 p, float t) {
    p.y = -p.y;
    vec3 o = vec3(.10 * sin(t * .09), 1.22 + .04 * sin(t * .13), -.6), d = normalize(vec3(p.x + .02 * sin(t * .07), p.y - .06, 1.05)), c = vec3(0.);
    /* A round room: walls first, then the floor. */
    vec3 w = o - vec3(0., 0., HOLE.y); float R = 6.2, a = dot(d.xz, d.xz), b = dot(w.xz, d.xz), s = (-b + sqrt(max(0., b * b - a * (dot(w.xz, w.xz) - R * R)))) / a;
    vec3 q = o + d * s; float an = atan(q.z - HOLE.y, q.x);
    float lit = .20 + .9 * exp(-.09 * dot(q - vec3(0., .6, HOLE.y), q - vec3(0., .6, HOLE.y)) * .55);
    c = brick(vec2(an * R, q.y), 3.) * lit * mix(vec3(.55, .50, .95), LIGHT * 1.25, .62);
    /* Two pillars on the way in, and vines. */
    float vine = floor(an * 9.), hang = 2.6 + 2.2 * hash11(vine * 3.1);
    if (hash11(vine * 1.7) > .55 && abs(fract(an * 9.) - .5 - .12 * sin(floor(q.y * 5.) + vine)) < .16 && q.y > hang) c = vec3(.08, .24, .09) * (.6 + .7 * hash21(floor(vec2(an * 60., q.y * 9.)))) * (.5 + lit);
    float fl = -o.y / d.y;
    bool ground = d.y < 0. && fl < s;
    if (ground) {
        s = fl; q = o + d * fl;
        vec2 g = floor(q.xz * 9.); float h = hash21(g), bed = length((q.xz - HOLE) * vec2(.82, 1.)), edge = 2.7 + .5 * noise3(vec3(floor(q.xz * 3.), 1.));
        vec3 stone = brick(q.xz * vec2(1., .8), 9.) * .8, grass = mix(vec3(.07, .20, .07), vec3(.15, .36, .10), h);
        c = mix(stone, grass, step(bed, edge));
        c *= .30 + LIGHT * 1.35 * shaft(q, t) + .5 * exp(-bed * .5);
    }
    /* Flowers, a row at a time, back to front. */
    for (int i = 26; i >= 0; i--) {
        float z = 2.15 + float(i) * .185, k = (z - o.z) / d.z;
        if (k < 0.) continue;
        vec3 f = o + d * k;
        if (f.y > .62 || f.y < 0.) continue;
        float cell = .30, x = f.x + .15 * mod(float(i), 2.), id = floor(x / cell), seed = hash21(vec2(id, float(i) * 1.7));
        float bed = length(vec2((id + .5) * cell * .82, z - HOLE.y));
        if (seed < .20 || bed > 2.45 + .5 * hash11(id * 2.3 + float(i))) continue;
        float tall = .30 + .20 * hash11(seed * 91.), sway = .030 * sin(t * (.7 + seed * .5) + id * .8 + z * 2.) * f.y / tall;
        vec2 u = vec2((fract(x / cell) - .5) * cell - (hash11(seed * 37.) - .5) * .10 - sway, f.y - (tall - .34)) / .34 + vec2(.5, 0.);
        vec4 v = bloom_(u, seed, z);
        if (v.a > 0.) c = v.rgb * (.22 + .10 * f.y / tall + LIGHT * 1.0 * shaft(vec3((id + .5) * cell, .4, z), t));
    }
    /* The light itself, seen from the side. */
    float glow = 0., jit = hash21(gl_FragCoord.xy);
    for (int i = 0; i < 18; i++) {
        float k = 1.5 + (float(i) + jit) * .36;
        if (k > s) break;
        vec3 f = o + d * k;
        glow += shaft(f, t) * (.75 + .25 * noise3(f * 1.4 + vec3(0., -t * .1, 0.))) * smoothstep(-.4, 3.2, f.y + 1.);
    }
    c += LIGHT * vec3(1., .96, .86) * glow * .062;
    /* Pollen and a petal or two, coming down through it. */
    for (int i = 0; i < 30; i++) {
        float f = float(i), h = hash11(f * 2.9 + 1.), k = fract(hash11(f * 4.3) + t * (.010 + .014 * h));
        vec2 v = vec2(-.42 + .84 * h + .04 * sin(t * .4 + f * 2.), .55 - 1.05 * k), e = floor((p - v) * 190.);
        float on = smoothstep(0., .1, k) * smoothstep(1., .85, k);
        if (i < 6) { if (abs(e.x + e.y * sign(sin(t + f))) < 2. && abs(e.y) < 2.) c = mix(c, vec3(1., .80, .16) * (.8 + .3 * sin(t * 2. + f)), on * .95); }
        else if (abs(e.x) < 1. && abs(e.y) < 1.) c += LIGHT * on * (.35 + .45 * sin(t * (1. + h) + f * 3.));
    }
    /* The powers are listed over there. */
    return c * (1. - .50 * smoothstep(.10, .42, p.x));
}
