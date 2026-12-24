#version 150
#moj_import <ascendant:fx.glsl>

/* Lightning laid along a ribbon. uv.x: blocks along, uv.y: -1..1 across. vColor: colour, strength.
   Params: time, mode (0 a runner's wake, 1 a thrown bolt), number of strands, seed */
uniform vec4 Params;

/* Sideways wander of one strand: corners rather than curves, redrawn many times a second. */
float wander(float x, float k, float beat) {
    float s = 0., a = .5, f = Params.y > .5 ? .55 : .42;
    for (int i = 0; i < 4; i++) {
        float q = x * f + k * 17.3 + Params.w * 5.1, c = floor(q);
        s += a * (mix(hash21(vec2(c, k + beat)), hash21(vec2(c + 1., k + beat)), fract(q)) * 2. - 1.);
        a *= .5; f *= 2.3;
    }
    return s;
}

void main() {
    float beat = floor(Params.x * (Params.y > .5 ? 24. : 15.));
    vec3 c = vec3(0.);
    float edge = 1. - smoothstep(.72, 1., abs(uv.y));
    for (int i = 0; i < 4; i++) {
        float k = float(i);
        if (k >= Params.z) break;
        float d = abs(uv.y - wander(uv.x, k, mod(beat + k * 3., 97.)) * .82);
        float live = .35 + .65 * hash21(vec2(floor(uv.x * .35), k + mod(beat, 53.)));
        float line = .010 / (d * d * 6. + .010), halo = .055 / (d + .055);
        c += (vec3(1., .97, .86) * line * 1.9 + vColor.rgb * halo * .62) * live * (i == 0 ? 1. : .55);
    }
    /* The glow it all sits in. */
    float n = fbm(vec3(uv.x * .35, uv.y * 1.4, Params.w + Params.x * .8), 3);
    c += vColor.rgb * exp(-uv.y * uv.y * 5.) * (.10 + .35 * n) * (Params.y > .5 ? 1.6 : 1.);
    float v = vColor.a * edge * soft(.3) * nearFade(1.3);
    fragColor = vec4(c * v, 0.);
}
