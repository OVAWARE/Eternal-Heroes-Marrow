#version 150
#moj_import <ascendant:fx.glsl>

/* An explosion you can see into: marched fire that cools to smoke from the outside in.
   Orb: camera-relative centre, radius. Params: time, age 0..1, seed, flatness (0 a ball, 1 hugging the ground) */
uniform vec4 Orb;
uniform vec4 Params;

vec3 fire(float h) {
    vec3 c = mix(vec3(.05, .012, .006), vec3(.98, .17, .015), smoothstep(.16, .44, h));
    c = mix(c, vec3(1., .50, .07), smoothstep(.40, .66, h));
    return mix(c, vec3(1., .93, .70), smoothstep(.66, 1., h));
}

void main() {
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float R = Orb.w, sq = 1. + Params.w * .9, age = Params.y;
    /* March in a space where the blast is a unit ball. */
    vec3 scale = vec3(1., sq, 1.) / R, o = -C * scale, d = rd * scale;
    float A = dot(d, d), B = dot(o, d), D = B * B - A * (dot(o, o) - 1.);
    if (D <= 0.) discard;
    float s = sqrt(D), t0 = max(.05, (-B - s) / A), t1 = min((-B + s) / A, sceneDistance(rd));
    if (t1 <= t0) discard;
    const int STEPS = 26;
    float dt = (t1 - t0) / float(STEPS), t = t0 + dt * hash21(gl_FragCoord.xy + fract(Params.x) * 53.);
    float through = 1., heat = exp(-age * 1.1 - age * age * 2.4);
    vec3 sum = vec3(0.);
    for (int i = 0; i < STEPS; i++, t += dt) {
        vec3 p = o + d * t;
        float r = length(p);
        vec3 q = p * vec3(1., max(1., .8 / sq), 1.) * 2.3 - vec3(0., age * (2.6 + max(0., -Params.w) * 5.), 0.) + normalize(p + .001) * -age * 1.1 + Params.z * 7.;
        float n = fbm(q, 4), billow = 1. - r + (n - .50) * 1.75 - smoothstep(.66, .98, r) * .8;
        /* Thins into holes as it ages. */
        float dens = smoothstep(.02 + age * .30, .34 + age * .34, billow);
        if (dens < .01) continue;
        float hot = clamp(billow * 1.15 + (n - .5) * 1.7, 0., 1.) * heat * 1.5 - age * .10;
        float step_ = dens * dt / R * 5.2;
        vec3 e = fire(clamp(hot, 0., 1.)) * (hot > 0. ? .15 + 5.2 * hot * hot : .1);
        e += vec3(.085, .070, .065) * (1. - heat) * (.55 + .45 * p.y);
        float a = 1. - exp(-step_ * 2.2);
        sum += through * a * e;
        through *= 1. - a;
        if (through < .02) break;
    }
    float v = vColor.a * (1. - smoothstep(.70, 1., age));
    fragColor = finite(vec4(sum * v, (1. - through) * v));
}
