#version 150
#moj_import <ascendant:fx.glsl>

/* Jevil's light, all of it in pixels. Params: time, kind, how far along, which way round. Orb: middle, radius.
   Lying on the ground, like fx_shade: 0 where a knife is about to land, 1 the floor of the merry-go-round, 2 him leaving.
   Facing the camera: 4 and up, a suit going pop. */
uniform vec4 Params;
uniform vec4 Orb;

const vec3 PURPLE = vec3(.50, .22, .92), LIME = vec3(.66, .95, .20), GOLD = vec3(1., .80, .24);

void main() {
    float t = Params.x, kind = Params.y, k = Params.z;
    if (kind > 3.5) {
        vec2 p = (floor(uv * 22.) + .5) / 22. * 1.25;
        float e = 1. - pow(1. - k, 3.), d = pip(p / max(.05, .30 + .62 * e), kind - 4.), left = (1. - k) * (1. - k);
        vec3 c = pipColor(kind - 4.) * (step(abs(d), .10 + .10 * (1. - k)) * 1.8 + step(d, 0.) * .5 * (1. - k)) + vec3(1.) * step(d, 0.) * smoothstep(.25, 0., k);
        fragColor = vec4(c * left * vColor.a * nearFade(.8), 0.);
        return;
    }
    vec3 rd = normalize(vPos), X = rd * sceneDistance(rd) - Orb.xyz;
    float h = abs(X.y);
    if (h > 1.4) discard;
    vec2 w = rot2(Params.w) * X.xz;
    w = (floor(w * 16.) + .5) / 16.;
    float r = length(w) / Orb.w;
    if (r > 1.12) discard;
    float an = atan(w.y, w.x) / TAU + .5, lie = 1. - smoothstep(.5, 1.3, h), light = smoothstep(.05, .3, length(X + Orb.xyz)), px = 1. / (16. * Orb.w);
    vec3 c = vec3(0.);
    float a = 0.;
    if (kind < .5) {
        /* A ring of dashes going round, a spade in the middle, and another ring coming in to meet it. */
        float dash = step(.38, fract(an * 14. + t * .9)), in_ = mix(1.10, .80, k), beat = .65 + .35 * step(.5, fract(t * (3. + 5. * k)));
        c += GOLD * step(abs(r - .80), px * 1.1 + .035) * dash * 1.5 * beat;
        c += PURPLE * step(abs(r - in_), px + .02) * 2.;
        float s = pip(w / Orb.w / .46, 0.);
        c += mix(PURPLE, vec3(1., .9, .6), k * k) * (step(s, 0.) * .30 + step(abs(s), .10) * 1.1) * beat;
        a = (1. - smoothstep(.74, .80, r)) * (.35 + .4 * k);
        float on = smoothstep(0., .15, k);
        c *= on; a *= on;
    } else if (kind < 1.5) {
        float n = r < .52 ? 16. : 32., ring = floor(r * 7.), check = mod(floor(an * n) + ring, 2.);
        if (r > .98 || r < .20) discard;
        vec3 tile = check < .5 ? vec3(.26, .10, .46) : vec3(.05, .035, .09);
        bool rail = r > .90 || r < .26 || abs(r - .54) < .025;
        if (rail) tile = mix(GOLD * .55, LIME * .40, step(.5, fract(an * n * .5)));
        a = .92;
        c = tile * (.8 + .4 * hash21(floor(w * 16.)));
        /* Bulbs round the rim, three at a time. */
        vec2 b = vec2((fract(an * 48.) - .5) * r * TAU / 48., r - .94) * Orb.w;
        float lit = step(.5, fract((floor(an * 48.) - floor(t * 9.)) / 3. + .1));
        c += (vec3(1., .93, .66) * step(length(b), .11) * 1.6 + GOLD * exp(-length(b) * 6.) * .5) * (.25 + lit);
        float show = step(r, k * 1.02);
        c = c * show + GOLD * 1.6 * step(abs(r - k), px * 1.4) * step(k, .985); a *= show;
    } else {
        /* k is its age. Two colours wound round each other, unwinding. */
        float e = 1. - pow(1. - k, 3.), arm = fract(an * 3. + r * 1.6 - k * 2.2), edge = r / max(.05, .25 + .75 * e);
        float on = step(edge, 1.) * step(mix(0., 1.05, k * k), edge) * (1. - k);
        c = (arm < .5 ? PURPLE : LIME * .8) * on * .75;
        a = on * .7;
    }
    fragColor = vec4(c * lie * light, a * lie * light);
}
