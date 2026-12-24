#version 150
#moj_import <ascendant:fx.glsl>

/* Params: time, kind, how far along, and one more. All of it on a grid.
   0 the soul (k: how far apart its halves are, w: how white it has gone), 1 a cut, 2 a wall of every colour there is, 3 a square ring,
   4 one square, 5 light running out over the ground (w: which way), 6 a column of it. */
uniform vec4 Params;

const float HEART[8] = float[8](102., 255., 255., 255., 126., 60., 24., 0.);

float heart(vec2 g) {
    if (g.x < 0. || g.x > 7. || g.y < 0. || g.y > 7.) return 0.;
    return mod(floor(HEART[int(g.y)] / exp2(7. - g.x)), 2.);
}

vec3 spectrum(float h) {
    h = fract(h) * 6.;
    vec3 a = clamp(vec3(abs(h - 3.) - 1., 2. - abs(h - 2.), 2. - abs(h - 4.)), 0., 1.);
    return mix(a, vec3(1.), .12);
}

void main() {
    float t = Params.x, kind = Params.y, k = Params.z, w = Params.w;
    vec3 c = vec3(0.);
    float a = 0.;
    if (kind < .5) {
        vec2 p = vec2(uv.x, -uv.y) * 1.7, g = floor(p * 4. + 4.);
        /* The break runs down the middle, a step to one side and then the other. */
        float gap = floor(k * 3. + .5), jag = mod(g.y, 2.), left = step(g.x, 3. + jag - .5);
        vec2 q = g + vec2(left > .5 ? gap : -gap, 0.);
        float side = step(q.x, 3. + jag - .5), h = heart(q) * (gap > 0. ? step(abs(side - left), .1) : 1.), rim = 0.;
        for (int i = 0; i < 4; i++) {
            vec2 n = q + vec2(i < 2 ? (i == 0 ? 1. : -1.) : 0., i < 2 ? 0. : (i == 2 ? 1. : -1.));
            rim = max(rim, heart(n));
        }
        rim *= 1. - h;
        vec3 red = mix(vec3(1., .02, .05), vec3(.78, 0., .03), step(5., q.y + step(6., q.x)));
        if (q.y == 1. && (q.x == 1. || q.x == 2.) || q.y == 2. && q.x == 1.) red = vec3(1., .55, .55);
        c = h > .5 ? mix(red * 1.35, vec3(1.7), w) : rim * mix(vec3(.16, 0., .01), vec3(1.2), w);
        a = max(h, rim) * .96;
        c += vec3(1., .05, .08) * exp(-dot(p, p) * 1.3) * (.30 + .5 * w);
    } else if (kind < 1.5) {
        vec2 p = (floor(uv * 30.) + .5) / 30.;
        float head = 1. - pow(1. - clamp(k * 2.6, 0., 1.), 2.), tail = smoothstep(.30, 1., k);
        float arc = p.y + .42 * p.x * p.x - .16, x = p.x * .5 + .5, thick = .19 * sin(3.1416 * clamp(x, 0., 1.)) * (1. - tail);
        float on = step(x, head) * step(tail * .8, x), d = abs(arc);
        float core = step(d, thick * .45) * on, body = step(d, thick) * on, chip = step(.93, hash21(floor(uv * 30.) + floor(t * 20.))) * step(d, thick * 2.4) * on;
        c = vColor.rgb * (body * 1.5 + chip * 1.2) + vec3(1.6) * core;
        a = max(body, chip) * .9;
    } else if (kind < 2.5) {
        /* uv.x runs round, uv.y up. Bars of light, each going at its own pace. */
        float bars = 72., i = floor(uv.x * bars), across = abs(floor(fract(uv.x * bars) * 6.) - 2.5) / 2.5, seed = hash11(i * 3.7), y = floor(uv.y * 40.) / 40.;
        float tall = .35 + .55 * seed + .10 * sin(t * (2. + 3. * seed) + i), lit = step(y, tall * k), fade = pow(1. - y / max(tall, .05), 1.4);
        float runs = .65 + .35 * step(.5, fract(y * 5. - t * (.8 + seed) + seed * 7.));
        /* Each one brightest down its middle, and something bright running up it now and then. */
        vec3 hue = spectrum(i / bars * 3. - t * .22);
        float climb = step(abs(y - fract(t * (.25 + .3 * seed) + seed * 5.) * 1.1), .025) * step(across, .3);
        c = (hue * runs * (1.35 - 1.05 * across) + vec3(1.2) * climb) * lit * fade;
        a = lit * fade * .16 * (1. - .6 * across);
    } else if (kind > 5.5) {
        /* uv.x runs round, uv.y up. */
        float cols = 26., i = floor(uv.x * cols), y = floor(uv.y * 46.) / 46., seed = hash11(i * 5.3 + 1.);
        float tall = (.25 + .75 * seed) * min(1., k * 4.), left = 1. - smoothstep(.35, 1., k);
        float up = fract(y * 2.2 - t * (1.1 + 1.6 * seed) + seed * 9.), lit = step(y, tall) * step(.45 - .25 * left, up) * (1. - y / max(tall, .02));
        c = mix(vColor.rgb, vec3(1.), step(.86, up)) * lit * left * 1.5;
        a = lit * left * .30;
    } else if (kind > 4.5) {
        /* A quarter of a block to a square. */
        vec2 g = floor(uv * 26.), p = (g + .5) / 26.;
        float r = mix(length(p), max(abs(p.x), abs(p.y)), .45), e = w > .5 ? 1. - k * k : 1. - pow(1. - k, 2.2), h = hash21(g + 3.);
        float front = step(abs(r - e * .95), .045 + .03 * h), wake = w > .5 ? step(e, r) : step(r, e);
        float spark_ = step(.80 + .18 * k, hash21(g + floor(t * 9.) * .37)) * wake;
        float left = w > .5 ? smoothstep(0., .3, k) : 1. - k, rim = 1. - smoothstep(.75, 1., r);
        c = (mix(vColor.rgb, vec3(1.), .55 * h) * front * 1.5 + vColor.rgb * spark_ * .85) * left * rim;
        a = max(front, spark_ * .6) * left * rim * .55;
    } else if (kind > 3.5) {
        c = vColor.rgb * 1.2;
        a = .95;
    } else {
        vec2 p = (floor(uv * 24.) + .5) / 24.;
        float e = 1. - pow(1. - k, 3.), r = max(abs(p.x), abs(p.y)), left = 1. - k;
        float ring = step(abs(r - .94 * e), .03 + .09 * left);
        c = vColor.rgb * ring * left * 1.7;
        a = ring * left * .5;
    }
    float v = vColor.a * nearFade(.3) * (kind > 1.5 && kind < 2.5 || kind > 5.5 ? soft(.8) : 1.);
    if (a + dot(c, vec3(1.)) < .01) discard;
    fragColor = vec4(c * v, a * v);
}
