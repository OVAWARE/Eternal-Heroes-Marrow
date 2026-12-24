#version 150
#moj_import <ascendant:fx.glsl>

/* Infinity. Orb: centre, radius. Params: time, presence, seen from inside, -. HitN: direction to contact, age 0..1 (>=1 unused) */
uniform vec4 Orb;
uniform vec4 Params;
uniform vec4 Hit0;
uniform vec4 Hit1;
uniform vec4 Hit2;
uniform vec4 Hit3;

vec3 ripple(vec3 n, vec4 h, float t) {
    if (h.w >= 1.) return vec3(0.);
    float d = acos(clamp(dot(n, normalize(h.xyz)), -1., 1.));
    /* Rings crowd toward the contact point without reaching it: distance halving forever. */
    float zeno = log2(max(d, .004)) * 3.2 + t * 2.6;
    float rings = pow(.5 + .5 * cos(zeno * TAU), 9.);
    float reach = exp(-d * (2.4 + h.w * 1.2));
    float front = exp(-pow((d - h.w * 1.7) * 9., 2.)) * (1. - h.w);
    float life = (1. - h.w) * (1. - h.w);
    return vec3(.35, .75, 1.) * (rings * reach * 2.1 * life + front * .9) + vec3(.9, .97, 1.) * exp(-d * d * 90.) * 1.5 * life;
}

void main() {
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float tc = dot(C, rd), h2 = Orb.w * Orb.w - (dot(C, C) - tc * tc);
    if (h2 < 0.) discard;
    float h = sqrt(h2), scene = sceneDistance(rd);
    vec3 col = vec3(0.);
    for (int i = 0; i < 2; i++) {
        float t = tc + (i == 0 ? -h : h);
        if (t < .05 || t > scene) continue;
        vec3 n = (rd * t - C) / Orb.w;
        float side = i == 0 ? 1. : .45;
        vec3 fwd = -vec3(ModelViewMat[0][2], ModelViewMat[1][2], ModelViewMat[2][2]);
        /* From inside, the surface is always face on; let the edge of sight stand in for its rim. */
        float fres = Params.z > .5 ? smoothstep(.10, .45, 1. - dot(rd, fwd)) * .5 : pow(1. - abs(dot(n, rd)), 4.);
        col += side * (ripple(n, Hit0, Params.x) + ripple(n, Hit1, Params.x) + ripple(n, Hit2, Params.x) + ripple(n, Hit3, Params.x));
        float sheen = .5 + .5 * noise3(n * 5. + vec3(0., Params.x * .5, 0.));
        col += side * vec3(.35, .7, 1.) * fres * sheen * Params.y;
    }
    fragColor = vec4(col, 0.);
}
