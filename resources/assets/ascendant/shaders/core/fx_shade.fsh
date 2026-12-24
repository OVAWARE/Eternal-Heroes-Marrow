#version 150
#moj_import <ascendant:fx.glsl>

/* Shadow lying on whatever is there: worked out from the depth of the scene, so it goes over steps and round feet by itself.
   Params: time, kind, how much of it, which way it faces. Orb: middle, radius.
   Kinds: 0 a hole something is using, 1 a splash of it thrown flat, 2 somebody inside looking out, 3 rings going out */
uniform vec4 Params;
uniform vec4 Orb;

const vec3 INK = vec3(.006, .012, .011), JADE = vec3(.16, .92, .62);

float eye(vec2 p) {
    /* A slanted almond, open towards the outside. */
    p = rot2(.38) * p;
    return smoothstep(1., .62, length(vec2(p.x, p.y * (2.1 + 1.2 * p.x))));
}

void main() {
    vec3 rd = normalize(vPos), X = rd * sceneDistance(rd) - Orb.xyz;
    float t = Params.x, kind = Params.y, k = Params.z, h = abs(X.y);
    if (h > 1.3) discard;
    vec2 q = rot2(Params.w) * X.xz / Orb.w;
    float r = length(q);
    if (r > 1.5) discard;
    float lie = 1. - smoothstep(.35, 1.2, h), an = atan(q.y, q.x), light = smoothstep(.05, .3, length(X + Orb.xyz));
    vec3 c = vec3(0.);
    float a = 0.;
    if (kind < .5 || kind > 1.5 && kind < 2.5) {
        bool someone = kind > 1.;
        float w = fbm(vec3(q * 2.1, t * .55 + Orb.w), 3) - .5, e = r + w * .55, mask = smoothstep(1., .90, e / max(k, .02));
        float swirl = ridge(vec3(rot2(r * 2.6 - t * 1.1) * q * 2.2, t * .25), 3);
        a = mask * .97;
        c = INK * mask + JADE * (pow(swirl, 5.) * .55 * smoothstep(1., .3, e) + .85 * exp(-pow((e / max(k, .02) - .95) * 17., 2.))) * step(e / max(k, .02), 1.04);
        if (someone) {
            float blink = smoothstep(.0, .10, abs(fract(t * .27) - .5) * 2. - .02) * k;
            vec2 p = vec2(abs(q.x) - .27, (q.y + .12) / max(blink, .05));
            float o = eye(p / vec2(.20, .17));
            c = mix(c, vec3(.55, 1.6, 1.15) * 1.5, o * step(.1, k)) + JADE * exp(-length(p) * 7.) * .35 * k;
        }
    } else if (kind < 1.5) {
        /* k is its age, 0..1. */
        float n = noise3(vec3(an * 3.2, Orb.w * 3., 1.)) * .6 + noise3(vec3(an * 8., Orb.w * 5., 4.)) * .4, out_ = (1. - pow(1. - min(1., k * 4.), 3.)) * (.42 + .62 * n);
        float e = r / out_ + (fbm(vec3(q * 5., 2.), 2) - .5) * .35, gone = smoothstep(1., .55, k + .35 * fbm(vec3(q * 3., 7.), 3) - .15);
        float mask = smoothstep(1., .92, e) * gone;
        a = mask * .95;
        c = INK * mask + JADE * (exp(-pow((e - .96) * 13., 2.)) * gone * 1.1 + pow(ridge(vec3(q * 3.4, 3.), 3), 6.) * 2.6 * smoothstep(.5, .0, k) * mask);
    } else {
        for (int i = 0; i < 3; i++) {
            float at = k * (1.18 - .36 * float(i)), d = (r - at) * (30. - 14. * k);
            c += JADE * exp(-d * d) * (1. - k) * (1.3 - .4 * float(i)) * smoothstep(0., .12, k) * step(0., at);
            a += exp(-pow(d + 1.4, 2.) * .7) * (1. - k) * .5;
        }
        a = min(a, .8);
    }
    fragColor = vec4(c * lie * light, a * lie * light);
}
