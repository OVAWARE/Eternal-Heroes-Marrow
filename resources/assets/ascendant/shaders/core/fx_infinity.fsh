#version 150
#moj_import <ascendant:fx.glsl>

/* Infinity as a skin: a distance field of the posed body, pushed out a hand's breadth.
   Orb: bounding centre, radius. Params: time, presence, look (0 Infinity, 1 one-colour aura from Hit0, 2 rainbow aura). J: joints. HitN: contact point, age 0..1 (>=1 unused) */
uniform vec4 Orb;
uniform vec4 Params;
uniform vec4 J0; uniform vec4 J1; uniform vec4 J2;
uniform vec4 J3; uniform vec4 J4; uniform vec4 J5;
uniform vec4 J6; uniform vec4 J7; uniform vec4 J8;
uniform vec4 J9; uniform vec4 J10; uniform vec4 J11;
uniform vec4 J12; uniform vec4 J13; uniform vec4 J14;
uniform vec4 Hit0; uniform vec4 Hit1; uniform vec4 Hit2; uniform vec4 Hit3;

float cap(vec3 p, vec3 a, vec3 b, float r) {
    vec3 pa = p - a, ba = b - a;
    return length(pa - ba * clamp(dot(pa, ba) / max(dot(ba, ba), 1.0e-4), 0., 1.)) - r;
}
float smin(float a, float b, float k) { float h = max(k - abs(a - b), 0.) / k; return min(a, b) - h * h * k * .25; }

float body(vec3 p) {
    float d = smin(cap(p, J0.xyz, J1.xyz, .21), length(p - J2.xyz) - .30, .16);
    d = smin(d, min(cap(p, J3.xyz, J4.xyz, .12), cap(p, J4.xyz, J5.xyz, .12)), .14);
    d = smin(d, min(cap(p, J6.xyz, J7.xyz, .12), cap(p, J7.xyz, J8.xyz, .12)), .14);
    d = smin(d, min(cap(p, J9.xyz, J10.xyz, .13), cap(p, J10.xyz, J11.xyz, .13)), .14);
    d = smin(d, min(cap(p, J12.xyz, J13.xyz, .13), cap(p, J13.xyz, J14.xyz, .13)), .14);
    return d - .17;
}

vec3 ripple(vec3 q, vec4 h, float t) {
    if (h.w >= 1.) return vec3(0.);
    float d = length(q - h.xyz);
    /* Rings crowd toward the contact point without ever reaching it. */
    float rings = pow(.5 + .5 * cos((log2(max(d, .01)) * 3. + t * 2.4) * TAU), 7.);
    float life = (1. - h.w) * (1. - h.w);
    float front = exp(-pow((d - h.w * 1.5) * 8., 2.)) * (1. - h.w);
    return vec3(.35, .75, 1.) * (rings * exp(-d * (2.6 + h.w)) * 2.6 * life + front * .8) + vec3(.9, .97, 1.) * exp(-d * d * 60.) * 1.6 * life;
}

void main() {
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float tc = dot(C, rd), h2 = Orb.w * Orb.w - (dot(C, C) - tc * tc);
    if (h2 < 0.) discard;
    float h = sqrt(h2), t = max(.05, tc - h), end = tc + h, scene = sceneDistance(rd);
    /* Closest approach gives a soft halo around the outline even where the ray misses. */
    float near = 1.0e3, tn = t;
    bool hit = false;
    for (int i = 0; i < 40; i++) {
        float d = body(rd * t);
        if (d < near) { near = d; tn = t; }
        if (d < .004) { hit = true; break; }
        t += max(d * .9, .012);
        if (t > end) break;
    }
    vec3 q = rd * tn;
    vec3 col = vec3(0.);
    if (Params.z > .5) {
        /* Aura: light rising off the body like heat, brightest right at the edge. */
        vec3 up = vec3(0., 1., 0.);
        float lick = fbm(q * 3.6 - up * Params.x * 2.6, 3), d = max(near, 0.);
        float front = smoothstep(-.04, .10, scene - tn);
        vec3 c = Params.z > 1.5 ? rainbow(q.y * .5 + q.x * .13 - q.z * .13 - Params.x * .42) : Hit0.rgb;
        float flame = exp(-d * mix(22., 7.5, smoothstep(.35, .75, lick))) * (hit ? .25 : 1.);
        fragColor = vec4((c * flame * 1.7 + vec3(1.) * exp(-d * 60.) * (hit ? .1 : .7)) * Params.y * front, 0.);
        return;
    }
    float drift = .55 + .45 * noise3(q * 5. - vec3(0., Params.x * .9, 0.));
    if (hit) {
        vec2 e = vec2(.012, -.012);
        vec3 n = normalize(e.xyy * body(q + e.xyy) + e.yyx * body(q + e.yyx) + e.yxy * body(q + e.yxy) + e.xxx * body(q + e.xxx));
        float fres = pow(1. - abs(dot(n, rd)), 3.);
        /* Thin-film shimmer: space divided finely enough to split light. */
        vec3 film = .5 + .5 * cos(TAU * (fres * 1.1 + drift * .5 + vec3(.0, .12, .28)) + 3.4);
        /* The field stands proud of the body, so the body itself never hides its front. */
        float vis = smoothstep(-.02, .06, scene - tn);
        col += mix(vec3(.30, .68, 1.), film, .35) * fres * drift * Params.y * 1.9 * vis;
        col += (ripple(q, Hit0, Params.x) + ripple(q, Hit1, Params.x) + ripple(q, Hit2, Params.x) + ripple(q, Hit3, Params.x)) * vis;
    } else {
        float halo = exp(-near * 26.) * smoothstep(-.02, .06, scene - tn);
        col += vec3(.30, .66, 1.) * halo * drift * Params.y * 1.1;
        col += (ripple(q, Hit0, Params.x) + ripple(q, Hit1, Params.x) + ripple(q, Hit2, Params.x) + ripple(q, Hit3, Params.x)) * halo * .6;
    }
    fragColor = vec4(col, 0.);
}
