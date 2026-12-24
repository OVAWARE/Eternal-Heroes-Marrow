#version 150

/* The last corridor. x across, y up from the floor, z along it; the windows are on both sides and the sun is behind the ones at +x.
   Needs common.glsl. Everything is on a grid of px steps to a block. */
const float WIDE = 31., HIGH = 23., COLUMN = 25., PITCH = 12., SLANT = 1.55, SHEAR = .22;

/* 0 wall, 1 frame, 2 glass */
float window(float z, float y) {
    float x = (fract(z / PITCH) - .5) * PITCH, e = y < 15. ? abs(x) : length(vec2(x, y - 15.));
    if (y < 4. || e > 3.0) return 0.;
    if (y < 4.35 || e > 2.6 || abs(x) < .13 || abs(mod(y + .6, 3.4) - 1.7) < .13 || abs(e - 1.75) < .10 && y > 15.) return 1.;
    return 2.;
}
/* How much of the sun gets to a point. */
float sun(vec3 p) {
    float gone = WIDE - p.x, w = window(p.z - SHEAR * gone, p.y + gone / SLANT);
    return w > 1.5 ? 1. : w > .5 ? .25 : 0.;
}

vec3 hallFloor(vec2 w, float px, float dist) {
    float fine = 1. - smoothstep(18., 70., dist);
    vec2 s = mix(w, (floor(w * px) + .5) / px, step(.02, fine)), tile = floor(s / 2.), in_ = fract(s / 2.) * 2.;
    float check = mod(tile.x + tile.y, 2.), edge = min(min(in_.x, in_.y), 2. - max(in_.x, in_.y)), grain = 1. + (hash21(floor(s * px)) - .5) * .16 * fine;
    vec3 c = mix(vec3(.300, .165, .045), vec3(.430, .255, .075), check) * (.92 + .16 * hash21(tile + 5.));
    c *= mix(1., edge < .13 ? .62 : edge < .26 ? 1.16 : 1., fine);
    /* A small diamond where four of them meet. */
    vec2 q = abs(fract(s / 4. + .5) - .5) * 4.;
    if (q.x + q.y < .55) c = mix(c, vec3(.66, .43, .14), fine);
    return (c + vec3(1.05, .72, .27) * sun(vec3(s.x, 0., s.y)) * .62) * grain;
}

/* @param s out: how far away it is. Assumes the ray starts inside. */
vec3 hall(vec3 o, vec3 d, float t, float px, out float s) {
    d += vec3(equal(d, vec3(0.))) * 1.0e-5;
    float sx = (sign(d.x) * WIDE - o.x) / d.x, sy = d.y > 0. ? (HIGH - o.y) / d.y : max(0., -o.y / d.y);
    s = min(sx, sy);
    vec3 c, gold = vec3(1., .74, .30);
    vec3 p = o + d * s;
    if (sx < sy) {
        float zz = (floor(p.z * px) + .5) / px, yy = (floor(p.y * px) + .5) / px, w = window(zz, yy), band = yy < 2.6 ? 1. : 0.;
        c = vec3(.245, .135, .045) * (.90 + .2 * hash21(floor(vec2(zz, yy) * 2.)));
        c *= band > .5 ? (yy > 2.3 ? 1.7 : .72) : mod(yy, 2.) < .13 || fract((zz + 2. * mod(floor(yy / 2.), 2.)) / 4.) < .03 ? .76 : 1.;
        c += vec3(.26, .15, .04) * smoothstep(6., 2.5, abs((fract(zz / PITCH) - .5) * PITCH)) * smoothstep(1., 9., yy) * .8;
        if (w > 1.5) c = mix(vec3(1.15, .74, .26), vec3(1.55, 1.30, .74), smoothstep(4., 18., yy)) * (p.x > 0. ? 1. : .62) * (.94 + .12 * hash21(floor(vec2(zz, yy) * 1.2) + 3.));
        else if (w > .5) c = vec3(.40, .23, .07);
    } else if (d.y > 0.) {
        float beam = step(abs(fract(p.z / PITCH) - .5), .44);
        c = mix(vec3(.30, .175, .06), vec3(.135, .074, .026), beam) * (.9 + .2 * hash21(floor(p.xz * 2.)));
        if (beam > .5 && fract(p.x / 3.) < .10) c *= 1.5;
    } else c = hallFloor(p.xz, px, s);
    /* Columns, one between every two windows. */
    for (int i = 0; i < 2; i++) {
        float side = i == 0 ? -COLUMN : COLUMN, fat = 1.35, a = (side - fat - o.x) / d.x, b = (side + fat - o.x) / d.x, lo = max(0., min(a, b)), hi = min(s, max(a, b));
        if (lo >= hi) continue;
        float cell = floor((o.z + d.z * lo) / PITCH + .5), dir = sign(d.z);
        for (int k = 0; k < 7; k++) {
            float at = cell * PITCH, za = (at - fat - o.z) / d.z, zb = (at + fat - o.z) / d.z, in_ = max(lo, min(za, zb)), out_ = min(hi, max(za, zb));
            if (in_ < out_) {
                vec3 q = o + d * in_;
                q = (floor(q * px + .001) + .5) / px;
                bool across = in_ > lo;
                float u = across ? q.x - side : q.z - at, lit = across ? .72 : side > 0. ? (d.x > 0. ? .60 : 1.1) : (d.x < 0. ? 1.25 : .5);
                c = vec3(.50, .310, .105) * lit * (.92 + .16 * hash21(floor(vec2(u, q.y) * 2.) + cell));
                c *= q.y < 1.6 || q.y > HIGH - 2.6 ? (q.y < .3 || abs(q.y - 1.5) < .13 || abs(q.y - HIGH + 2.5) < .13 ? 1.5 : 1.2) : abs(fract(u * .9 + .5) - .5) < .13 ? .70 : 1.;
                c += gold * sun(q + vec3(side > 0. ? -.2 : .2, 0., 0.)) * .55 * (across ? .4 : 1.);
                s = in_;
                break;
            }
            cell += dir;
            if (min((cell * PITCH - fat - o.z) / d.z, (cell * PITCH + fat - o.z) / d.z) > hi) break;
        }
    }
    /* It goes on for longer than the light does. */
    return mix(c, vec3(.98, .66, .24), 1. - exp(-s * s * .00011));
}

/* The sun in the dust, between here and there. */
vec3 shafts(vec3 o, vec3 d, float far, float t, float jitter) {
    float a = 0., step_ = min(far, 62.) / 12.;
    for (int i = 0; i < 12; i++) {
        vec3 p = o + d * step_ * (float(i) + jitter);
        a += sun(p) * (.55 + .9 * noise3(p * .22 + vec3(t * .10, -t * .05, 0.))) * exp(-p.y * .03);
    }
    return vec3(1., .72, .30) * a * step_ * .0105;
}
