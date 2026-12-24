#version 150
#moj_import <ascendant:fx.glsl>

/* Water (or lava) pushed out of the way. uv is in blocks: x along the path, y across it or up it.
   vColor: r how wide (over 8) or how tall (over 4) it is just here, g how much is left of it, b its age 0..1.
   Params: time, 0 lying on the surface / 1 standing up / 2 rings under something hovering, lava 0..1. Tint: colour of the liquid, a = light */
uniform vec4 Params;
uniform vec4 Tint;
const float PX = 10.;

void main() {
    float t = Params.x, part = Params.y, hot = Params.z, age = vColor.b, left = vColor.g;
    vec2 p = (floor(uv * PX) + .5) / PX;
    vec3 body = Tint.rgb, deep = mix(body * .42, vec3(.42, .06, .01), hot), foam = mix(vec3(.93, .97, 1.) * Tint.a, vec3(1.5, 1.05, .38), hot);
    vec3 c;
    float a;
    if (part < .5) {
        float W = vColor.r * 8., x = abs(p.y), n = noise3(vec3(p * vec2(.9, 1.7), t * .8)), lace = noise3(vec3(p * 2.3, t * .5 + 9.));
        float d = W * (.86 + .22 * n) - x;
        if (d < 0.) discard;
        /* Foam along both edges, coming apart into lace; a darker cut down the middle while it's fresh. */
        float edge = step(d, min(W * .30, .14 + .42 * n * (1. - age))) * step(age * .8, lace + .22), net = step(.60 + .16 * age, lace) * step(abs(lace - .66), .07);
        float cut = step(x, W * (.60 - 1.5 * age) + (n - .5) * .4) * (1. - hot * .4);
        c = mix(body, deep, cut);
        a = mix(.10, .72, cut);
        float f = max(edge * .92, net * .55);
        c = mix(c, foam, f);
        a = max(a, f);
    } else if (part < 1.5) {
        float H = vColor.r * 4., n = noise3(vec3(p.x * 1.15, t * 1.3, 3.)), fine = noise3(vec3(p.x * 3.4, t * 2.6, 8.)), top = H * (.52 + .42 * n + .26 * fine);
        if (p.y > top) {
            /* Bits that have let go of the top of it. */
            if (p.y > top + .5 * H || hash21(floor(vec2(uv.x, uv.y - t * 1.5) * PX)) < .93) discard;
            c = foam; a = .8;
        } else {
            float up = p.y / max(top, .05), run = noise3(vec3(p.x * 2.6, p.y * .9 - t * 4.5, 5.));
            c = run > .62 ? mix(body, foam, .55) : run > .42 ? body * 1.18 : mix(body, deep, .35);
            a = mix(.80, .52, up);
            float crest = step(top - p.y, .12 + .22 * fine);
            c = mix(c, foam, crest);
            a = max(a, crest * .95);
        }
    } else {
        /* uv from the middle; r is the reach. Rings running outward, blown flat in the centre. */
        float R = vColor.r * 8., r = length(p), w = .5 + .5 * sin((r - t * 1.8) * 8. + noise3(vec3(p * .8, t)) * 1.6);
        if (r > R) discard;
        float ring = step(.80, w) * step(.24, r / R), out_ = 1. - r / R;
        float flat_ = step(r, R * .34 * (.8 + .4 * noise3(vec3(p * 1.6, t * 2.))));
        c = mix(foam, body, flat_);
        a = max(ring * out_ * .75, flat_ * .22);
    }
    a *= left * soft(part > .5 && part < 1.5 ? .12 : .02) * nearFade(1.4);
    if (a < .01) discard;
    /* The glow buffer is linear. */
    c = mix(c * c, c, hot * .5);
    fragColor = vec4(c * a, a);
}
