#version 150
#moj_import <ascendant:backdrop.glsl>

/* Inside of a world that has been rolled up: fields, water and woods all the way round, and at the far end a hole with somebody else's
   summer in it. */
const float R = 7.;       /* how far up the other side of the sky is */
const float N = 56.;      /* blocks round */
const float CELL = TAU * R / N;

/* How high it stands here, in blocks; what it is made of goes in w. 0 water, 1 grass, 2 rock, 3 trees */
float land(vec2 c, out float w) {
    float a = (c.x + .5) / N * TAU;
    vec3 q = vec3(cos(a) * 2.1, sin(a) * 2.1, c.y * .13);
    float h = noise3(q) * .65 + noise3(q * 2.3 + 7.) * .35, r = hash21(vec2(mod(c.x, N), c.y));
    float s = floor(clamp((h - .36) * 13., 0., 6.));
    w = h < .38 ? 0. : s > 3.5 ? 2. : 1.;
    if (w == 1. && r > .90) { w = 3.; s += 1. + floor(r * 40.) - 36. + 1.; }
    return s;
}

/* Another place, on a better day. */
vec3 summer(vec2 p, float t) {
    vec2 g = floor(p * 46.) / 46.;
    vec3 c = mix(vec3(.98, .93, .78), vec3(.36, .70, .94), smoothstep(.10, -.45, g.y));
    c = mix(c, vec3(1.), smoothstep(.56, .66, fbm(vec3(g.x * 2.6 + t * .03, g.y * 6., 3.), 4)) * smoothstep(.12, -.1, g.y) * .85);
    c += vec3(1., .85, .5) * exp(-length(g - vec2(.10, -.10)) * 9.) * .9;
    for (int i = 0; i < 3; i++) {
        float f = float(i), x = floor((g.x + t * .010 * (f + 1.)) * (22. - 5. * f)) / (22. - 5. * f), top = .05 + .10 * f - .13 * noise3(vec3(x * 5., f * 4., 2.));
        c = mix(c, mix(vec3(.45, .74, .56), vec3(.20, .50, .26), f * .5) * (.8 + .35 * step(g.y - top, .022)), step(top, g.y));
    }
    return c;
}

vec3 theme(vec2 p, float t) {
    /* Somewhere off the middle, turning slowly. */
    vec2 look = p + vec2(.02, .0);
    vec3 rd = normalize(vec3(look.x, -look.y, .92)), ro = vec3(.7 * sin(t * .11), -1.9 + .4 * cos(t * .13), t * .55);
    float turn = .10 * sin(t * .07);
    rd.xy = rot2(turn) * rd.xy;
    /* The end of it. */
    vec2 e = p - vec2(.0, -.015);
    float l = length(e), hole = .155;
    vec3 col = vec3(.012, .045, .065), light = vec3(.55, .95, .95);
    float dist = 40., hit = 0.;
    vec3 body = vec3(0.);
    if (l > hole * .98) {
        /* Straight to the ground, and then on a little at a time. */
        float b = dot(ro.xy, rd.xy), a2 = dot(rd.xy, rd.xy), far = R - 7. * CELL, k = b * b - a2 * (dot(ro.xy, ro.xy) - far * far);
        float d = k > 0. ? max(0., (-b + sqrt(k)) / max(a2, 1.0e-4)) : 0., w = 0., last = d;
        for (int i = 0; i < 110; i++) {
            vec3 q = ro + rd * d;
            float r = length(q.xy);
            vec2 c = floor(vec2(atan(q.y, q.x) / TAU * N, q.z / CELL));
            float h = land(c, w);
            if (R - r < h * CELL || r > R) { hit = 1.; break; }
            last = d;
            d += max(.035, min((R - r - h * CELL) * .45, .11 + d * .010));
            if (d > 40.) break;
        }
        if (hit > .5) {
            for (int i = 0; i < 5; i++) {
                float m = (last + d) * .5;
                vec3 q = ro + rd * m;
                float ww, h = land(floor(vec2(atan(q.y, q.x) / TAU * N, q.z / CELL)), ww);
                if (R - length(q.xy) < h * CELL) d = m; else last = m;
            }
            vec3 q = ro + rd * d;
            float r = length(q.xy), up = (R - r) / CELL;
            vec2 g = vec2(atan(q.y, q.x) / TAU * N, q.z / CELL), c = floor(g), f = fract(g);
            float h = land(c, w), top = step(h - .08, up);
            vec2 tex = top > .5 ? f : vec2(abs(f.x - .5) > abs(f.y - .5) ? f.y : f.x, fract(up));
            float grain = .80 + .34 * hash21(floor(tex * 8.) + c * 9.);
            vec3 stuff = w < .5 ? vec3(.05, .42, .48) : w < 1.5 ? vec3(.14, .40, .36) : w < 2.5 ? vec3(.34, .44, .48) : vec3(.62, .17, .38);
            if (w == 1. && top < .5) stuff = fract(up) > .72 ? stuff : vec3(.22, .22, .25);
            body = stuff * grain * (top > .5 ? 1. : abs(f.x - .5) > abs(f.y - .5) ? .62 : .46);
            if (w < .5) body += light * step(.93, fbm(vec3(floor(g * 8.) / 8. * vec2(1.4, 1.4), t * .35), 2) + .28) * .35;
            /* Ruled, every fourth block. */
            vec2 grid = min(mod(g, 4.), 4. - mod(g, 4.));
            body += vec3(.18, .80, .78) * step(min(grid.x, grid.y), .05 + d * .004) * .42;
            /* Lit from the far end. */
            body *= .30 + 1.1 * smoothstep(2., 26., d);
            dist = d;
            /* Now and then somebody has left a lamp on. */
            if (w > .5 && top < .5 && hash21(c * 3.1) > .86 && max(abs(tex.x - .5), abs(tex.y - .5)) < .22) body += vec3(1., .72, .36) * 1.0;
        }
        col = mix(col, body, hit);
        col = mix(col, vec3(.24, .66, .70), smoothstep(8., 34., dist) * .85);
    }
    /* Round the edge everything is drawn out into rings, and goes in. */
    float q = l / hole;
    if (q < 1.) {
        float bend = 1. - .55 * q * q * q;
        vec3 s = summer(e / hole * .34 / max(.25, bend), t);
        float deep = -log(max(.001, 1. - q * q)), ang = atan(e.y, e.x);
        float lines = step(abs(fract(deep * 1.3 - t * .4) - .5), .05) + step(abs(fract(ang / TAU * 24. + deep * .1) - .5), .03);
        col = mix(s, s * .4 + vec3(.2, .9, .88) * min(1., lines), smoothstep(.62, .98, q)) + vec3(.8, 1., 1.) * smoothstep(.95, .99, q);
    }
    col += vec3(.34, .95, .92) * exp(-abs(l - hole) * 26.) * .45 + vec3(1., .32, .62) * exp(-pow((l - hole * 1.22) * 90., 2.)) * .30;
    /* Bits of paper on their way there. */
    for (int i = 0; i < 16; i++) {
        float f = float(i), k = fract(t * (.05 + .03 * hash11(f)) + hash11(f * 5.3)), a = hash11(f * 2.7) * TAU + k * 1.6, r = mix(.85, hole, k * k);
        vec2 at = rot2(t * (1. + hash11(f)) + f) * (p - vec2(cos(a), sin(a)) * r);
        float s = .011 * (1.1 - k);
        col = mix(col, at.x > at.y ? vec3(.92, 1., .99) : vec3(1., .42, .68), step(max(abs(at.x), abs(at.y) * (1.2 + sin(t * 3. + f))), s) * smoothstep(0., .1, k) * smoothstep(1., .9, k));
    }
    return col;
}
