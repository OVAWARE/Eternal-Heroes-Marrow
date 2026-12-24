#version 150
#moj_import <ascendant:common.glsl>

/* Domain Expansion: The World Revolving. The ground turns out to be the floor of a merry-go-round, and there is a tent over it. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Spin;    /* how far round the floor is, how far into the finale */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

const vec3 PURPLE = vec3(.33, .11, .60), DARK = vec3(.040, .024, .080), LIME = vec3(.58, .86, .18), GOLD = vec3(1., .74, .20), WARM = vec3(1., .90, .62);
const float WALL = 33., EAVE = 13., PEAK = 31.;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }

/* A bulb: solid in the middle, and a glow round it. p in blocks. */
vec3 bulb(vec2 p, float size, float lit) { float d = length(p); return (WARM * 1.7 * smoothstep(size, size * .7, d) + GOLD * .55 * exp(-d / size * .9)) * (.22 + lit); }
float chase(float id) { return step(.5, fract((id - floor(Params.x * mix(7., 16., Spin.y))) / 3. + .1)); }

/* w: blocks from the middle, already turned back to where the floor was built. */
vec3 floorAt(vec2 w, float dist, out float shine) {
    float R = Params.y, fine = 1. - smoothstep(18., 60., dist);
    vec2 s = mix(w, (floor(w * 8.) + .5) / 8., step(.02, fine));
    float r = length(s), an = atan(s.y, s.x) / TAU + .5, grain = .90 + .20 * hash21(floor(w * 8.)) * fine;
    vec3 c;
    shine = .35;
    if (r < 3.4) {
        /* The middle: a star, and all four suits round it. */
        float star = r - (1.05 + .55 * cos(an * TAU * 8.)), q = floor(an * 4.);
        vec2 p = rot2((q + .5) * TAU / 4. - PI + PI * .5) * s;
        float d = pip(vec2(p.x, p.y + 2.45) * vec2(1., -1.) / .62, q);
        c = star < 0. ? GOLD * .75 : d < 0. ? pipColor(q) * .75 : DARK * 1.3;
    } else if (r < 8.2) c = mod(floor(an * 20.) + floor((r - 4.) / 1.4), 2.) < .5 ? PURPLE : DARK;
    else if (r < 18.2) c = mod(floor(an * 40.) + floor((r - 9.) / 1.84), 2.) < .5 ? PURPLE * vec3(.86, .95, 1.06) : DARK;
    else {
        /* Panels, a card to each. */
        float n = 36., id = floor(an * n);
        vec2 p = vec2((fract(an * n) - .5) * r * TAU / n, r - 21.9);
        float d = pip(p * vec2(1., 1.) / 1.35, mod(id, 4.));
        c = mod(id, 2.) < .5 ? DARK * 1.4 : PURPLE * .62;
        c = d < 0. ? pipColor(mod(id, 4.)) * .72 : d < .14 ? c * .45 : c;
    }
    for (int i = 0; i < 4; i++) {
        float at = i == 0 ? 3.7 : i == 1 ? 8.6 : i == 2 ? 18.6 : R - .6;
        if (abs(r - at) < .42) { c = abs(r - at) < .26 ? GOLD * .62 : LIME * .42; shine = .8; }
    }
    c *= grain;
    for (int i = 1; i < 4; i++) {
        float at = i == 1 ? 8.6 : i == 2 ? 18.6 : R - .6, n = i == 1 ? 40. : i == 2 ? 72. : 96., rr = length(w), a2 = atan(w.y, w.x) / TAU + .5;
        c += bulb(vec2((fract(a2 * n) - .5) * rr * TAU / n, rr - at), .13, chase(floor(a2 * n))) * (1. - smoothstep(30., 70., dist) * .6);
    }
    return c;
}

/* The tent, as something with a size, so that it slides past as you walk. */
vec3 tent(vec3 d) {
    vec3 C = Domain.xyz;
    float t = Params.x, b = dot(d.xz, C.xz), xz = max(1.0e-5, dot(d.xz, d.xz)), cc = dot(C.xz, C.xz);
    float s = (b + sqrt(max(0., b * b - xz * (cc - WALL * WALL)))) / xz, y = d.y * s - C.y;
    vec3 c;
    if (y < EAVE) {
        vec2 q = d.xz * s - C.xz;
        float an = atan(q.y, q.x) / TAU + .5 - t * .012, u = an * TAU * WALL;
        /* Harlequin, sliding the other way. */
        vec2 g = vec2(u / 5.184, y / 7.2 - t * .05);
        float k = mod(floor(g.x + g.y) + floor(g.x - g.y), 2.);
        c = mix(DARK * .55, PURPLE * .34, k);
        vec2 cell = vec2(g.x + g.y, g.x - g.y), id = floor(cell), in_ = fract(cell) - .5;
        float pick = hash21(mod(id, 40.) + 3.);
        if (pick > .72) {
            float e = pip(vec2(in_.x + in_.y, in_.x - in_.y) * vec2(3.0, 3.0), floor(hash21(mod(id, 40.) + 9.) * 4.));
            c += pipColor(floor(hash21(mod(id, 40.) + 9.) * 4.)) * (step(e, 0.) * .12 + smoothstep(.12, 0., abs(e)) * .5) * (.6 + .4 * sin(t * 2. + pick * 90.));
        }
        /* Poles. */
        float pole = abs(fract(an * 12.) - .5) * TAU * WALL / 12.;
        pole = TAU * WALL / 24. - pole;
        if (pole < .55) c = mix(GOLD * .60, LIME * .30, step(.5, fract(y * .30 + pole * .4))) * (1. - pole * .9);
        c *= mix(.35, 1., smoothstep(-6., 5., y));
        /* Fringe hanging off the edge of the roof, and lights along it. */
        float n = floor(u / 2.16), x = fract(u / 2.16) - .5, hang = EAVE - 1.1 - 1.1 * sqrt(max(0., 1. - x * x * 4.));
        if (y > hang) c = (mod(n, 2.) < .5 ? LIME * .40 : GOLD * .55) * (.75 + .25 * smoothstep(hang, EAVE, y));
        c += bulb(vec2((fract(u / 1.08) - .5) * 1.08, y - EAVE + .05), .24, chase(floor(u / 1.08)));
    } else {
        /* A cone up to the middle. */
        float a = WALL / (PEAK - EAVE), a2 = a * a, h = PEAK + C.y, A = xz - a2 * d.y * d.y, B = -b + a2 * h * d.y, K = cc - a2 * h * h, disc = sqrt(max(0., B * B - A * K));
        float s0 = abs(A) < 1.0e-4 ? -K / (2. * B) : (-B - disc) / A, s1 = abs(A) < 1.0e-4 ? s0 : (-B + disc) / A, hit = min(s0 > 0. ? s0 : 1.0e6, s1 > 0. ? s1 : 1.0e6);
        vec2 q = d.xz * hit - C.xz;
        float r = length(q), an = atan(q.y, q.x) / TAU + .5 - t * .012, st = fract(an * 12.), k = step(.5, st);
        c = mix(PURPLE * .52, DARK * .8, k) * (.55 + .45 * smoothstep(0., WALL, r));
        c *= .86 + .14 * sin(st * TAU * 2.);
        float seam = abs(fract(st * 2. + .5) - .5) * r * TAU / 24.;
        c = mix(c, GOLD * .50, smoothstep(.20, .10, seam));
        /* Strings of lights up every other rib. */
        float along = r / 1.6;
        float rib = min(fract(an * 12.), 1. - fract(an * 12.)) * r * TAU / 12.;
        c += bulb(vec2(rib, (fract(along) - .5) * 1.6), .16, chase(floor(along))) * smoothstep(1., 3., r);
        c += WARM * (exp(-r * .35) * .9 + smoothstep(1.3, 1.1, r));
    }
    return c;
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz;
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float R = Domain.w, open = Params.z, close = Params.w, t = Params.x, on = 1. - close * close;
    bool isSky = depth >= .999999 || P.y - C.y > 45. && length(P) > 60.;
    float within = smoothstep(R + 1., R - 5., length(C * vec3(1., .5, 1.)));
    float seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || length(P) > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + t * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    float level = C.y + .13 * smoothstep(0., .4, open) - .5 * close, far = isSky ? 1.0e5 : length(P), hit = rd.y < -1.0e-4 ? level / rd.y : -1.;
    vec3 W = rd * hit;
    vec2 w = W.xz - C.xz;
    float edge = R - length(w), k;
    bool board = hit > 0. && hit < far + .02 && edge > 0.;
    vec3 col;
    gl_FragDepth = depth;
    if (board) {
        float shine, cs = cos(Spin.x), sn = sin(Spin.x);
        vec2 b = vec2(w.x * cs + w.y * sn, -w.x * sn + w.y * cs);
        col = floorAt(b, hit, shine);
        /* Lit from the middle of the tent, and waxed. */
        col *= .62 + .55 * exp(-length(w) * .07) + .35 * Spin.y * (.5 + .5 * sin(t * 26.));
        float fres = pow(1. - max(0., -rd.y), 4.);
        col += tent(normalize(vec3(rd.x, abs(rd.y) + .01, rd.z))) * (fres * .7 + .05) * shine;
        /* The front of it as it opens: tiles turning over. */
        float front = smoothstep(2.6, 0., edge) * step(open, .98);
        col += (GOLD * 1.3 + PURPLE) * front * step(.35, hash21(floor(b) + floor(t * 14.)));
        k = on;
        vec4 clip = ViewProj * vec4(W, 1.);
        if (close < .7) gl_FragDepth = clip.z / clip.w * .5 + .5;
    } else {
        vec3 X = P - C;
        float d = length(X.xz), in_ = isSky ? 0. : 1. - smoothstep(R - 1., R + 1.5, d), l = dot(scene, vec3(.30, .55, .15));
        /* Whatever was already here is only scenery now. */
        vec3 stage = scene * vec3(.62, .46, .86) + mix(DARK, PURPLE * .9, l) * .55 + GOLD * .10 * l * exp(-max(0., P.y - level) * .3);
        float gone = isSky ? within : smoothstep(WALL * .80, WALL, d) * within;
        col = gone > .001 ? mix(stage, tent(rd), gone) : stage;
        k = max(in_, max(within * .6, gone)) * smoothstep(0., .55, open - (isSky ? .35 * max(0., rd.y) : 0.)) * on;
        if (isSky && k > .35 && close < .5) gl_FragDepth = min(depth, .9995);
    }
    if (k < .004) discard;
    col = mix(scene, col, k);
    col += (PURPLE * 1.6 * seam + vec3(1., .95, .7) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(t) * 37.) - .5) / 255.;
    fragColor = vec4(finite(col), 1.);
}
