#version 150
#moj_import <ascendant:fx.glsl>

/* A dark fountain: what is under the ground, coming out. uv in blocks, x from the middle and y up from the floor.
   Params: time, how far up it has got 0..1, the cut 0..1, how long it has been building 0..1 */
uniform vec4 Params;
const float PX = 6., CUT_AT = 5.;

void main() {
    float t = Params.x, open = Params.y, cut = Params.z, k = Params.w;
    vec2 p = (floor(uv * PX) + .5) / PX;
    float lineAt = CUT_AT - p.x * .20, above = step(lineAt, p.y), glare = 0.;
    if (cut > 0.) {
        /* The top half slides off along the slope and comes to pieces; the bottom half has nothing left to push it. */
        float gap = 1.7 * (1. - exp(-cut * 7.)), off = abs(p.y - lineAt) - gap * mix(.35, 1., above);
        if (off < 0.) discard;
        glare = step(off, .34) * (1. - cut);
        if (above > .5) p += vec2(-5.5, 1.1) * cut * cut; else p.y /= max(.05, 1. - cut * cut);
        if (noise3(vec3(p * 1.1, 4.)) < (cut - .15) * 1.3) discard;
    }
    float y = p.y, x = abs(p.x), s = sign(p.x);
    float rise = open * open * (3. - 2. * open), top = 74. * rise;
    /* Wide where it breaks the ground, a waist, and then slowly wider all the way up. Pulses run up through it. */
    float w = 1.5 + 4.6 * exp(-max(y, 0.) * .85) + .050 * y + .7 * k + .30 * sin(t * 8. - y * .7) * smoothstep(1., 6., y);
    float lick = noise3(vec3(y * .42 - t * 6.5, s * 5. + 2., t * .7)), fine = noise3(vec3(y * 1.25 - t * 13., s * 9., t * 1.3));
    w += (lick - .42) * (1.9 + .05 * y) + (fine - .5) * 1.0;
    w *= smoothstep(top + 1., top - 10., y) * smoothstep(0., .25, open);
    float d = x - w, in_ = step(d, 0.), rim = step(abs(d + .10), .17 + .003 * y);
    if (d > 7.) discard;

    /* Inside: another sky, pouring upward. Four flat tones and nothing in between. */
    float stream = fbm(vec3(p.x * 1.05, y * .13 - t * 2.6, t * .22), 3) + .16 * exp(-x * x / max(.2, w * w) * 4.) + .05 * sin(t * 8. - y * .7);
    vec3 body = stream < .50 ? vec3(.010, .005, .022) : stream < .60 ? vec3(.055, .024, .125) : stream < .70 ? vec3(.20, .10, .42) : vec3(.62, .46, 1.05);
    float stars = 0.;
    for (int i = 0; i < 2; i++) {
        float f = float(i), run = floor(t * (7. + 5. * f) * PX) / PX, size = 2.4 - f * .8;
        vec2 g = vec2(p.x + 40. * f, y - run) / size, id = floor(g), q = floor((fract(g) - .5) * size * PX);
        float h = hash21(id + 7. * f);
        if (h > .66) { q = abs(q + .5); float arm = floor(1. + 3. * hash21(id + 3.)); stars += step(min(q.x, q.y), .6) * step(max(q.x, q.y), arm); }
    }
    vec3 c = (body + vec3(.95, .90, 1.) * min(stars, 1.) * .9) * in_ + vec3(1., .96, 1.) * rim * 1.35;

    /* Outside it, red, in tongues. */
    float tongue = noise3(vec3(y * .30 - t * 4.2, x * .55, s * 3. + t * .3)), glow = exp(-max(d, 0.) * .62) * (1. - in_);
    float flame = glow * (.22 + 1.2 * powSafe(tongue, 2.5));
    flame = floor(flame * 7. + .35) / 7.;
    c += vec3(1., .07, .15) * flame * (.75 + .5 * k) + vec3(1., .9, .95) * glare * 2.;

    float v = vColor.a * nearFade(1.8) * soft(.5) * smoothstep(74., 48., y) * (cut > 0. ? smoothstep(1., .8, cut) : 1.);
    fragColor = vec4(c * v, clamp(in_ * .97 + rim * .5 + flame * .25 + glare, 0., 1.) * v);
}
