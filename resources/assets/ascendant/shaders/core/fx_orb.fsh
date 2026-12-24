#version 150
#moj_import <ascendant:fx.glsl>

/* Volumetric techniques. Orb: camera-relative centre, radius. Params: mode, time, intensity, seed.
   mode 0 = Blue (falls inward), 1 = Red (tears outward), 2 = Hollow Purple (erases) */
uniform vec4 Orb;
uniform vec4 Params;

vec4 density(vec3 q, float r, int mode, float t) {
    if (mode == 0) {
        /* Log-spiral infall: the closer in, the faster it winds. */
        float a = 2.6 / (r + .22) - t * 5.;
        vec3 s = q;
        s.xz = rot2(a) * s.xz;
        s.xy = rot2(.45) * s.xy;
        float arms = pow(ridge(s * vec3(2.1, 4.2, 2.1) + vec3(0., t * .6, 0.), 3), 3.2);
        float shell = smoothstep(1., .25, r);
        float d = arms * shell * 9.;
        vec3 c = mix(vec3(.02, .16, 1.), vec3(.25, .85, 1.), smoothstep(.75, .1, r));
        return vec4(c * d, d * .10);
    } else if (mode == 1) {
        /* Divergence: noise is advected outward and sharpened into flares. */
        vec3 s = q / max(r, .05);
        float flow = fbm(s * 2.6 + vec3(r * 3.4 - t * 6.5), 3);
        float flare = pow(ridge(s * 2.2 + vec3(0., 0., r * 2.6 - t * 4.8), 2), 3.);
        float reach = .55 + .55 * flow;
        float d = (smoothstep(reach, reach * .25, r) * 3.6 + flare * smoothstep(1., .3, r) * 5.);
        vec3 c = mix(vec3(1., .02, .05), vec3(1., .42, .22), smoothstep(.6, .12, r));
        return vec4(c * d, d * .10);
    }
    /* Imaginary mass: heavy violet body, lightning crawling on the surface, blue and red still fighting inside. */
    vec3 s = q;
    s.xz = rot2(t * 1.7 + r * 2.2) * s.xz;
    s.xy = rot2(t * .9) * s.xy;
    float body = fbm(s * 2.4 + vec3(0., t * 1.2, 0.), 3);
    float vein = pow(ridge(s * 2.7 - vec3(t * 1.4), 3), 6.);
    float shell = smoothstep(1., .82, r) * smoothstep(.45, .9, r);
    float d = smoothstep(.95, .6, r) * (.6 + body * 1.8);
    vec3 duel = mix(vec3(.12, .2, 1.), vec3(1., .06, .22), smoothstep(-.35, .35, s.x + (body - .5)));
    vec3 c = mix(vec3(.42, .06, 1.), duel, .28) * d * 2.2 + vec3(.95, .62, 1.) * vein * (shell * 26. + 5.);
    return vec4(c, d * .9);
}

void main() {
    int mode = int(Params.x + .5);
    float t = Params.y, power = Params.z;
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float R = Orb.w;
    float tc = dot(C, rd);
    float b = sqrt(max(0., dot(C, C) - tc * tc)) / R;
    float scene = sceneDistance(rd);
    vec4 acc = vec4(0.);

    if (b < 1.) {
        float h = sqrt(1. - b * b) * R;
        float t0 = max(.02, tc - h), t1 = min(scene, tc + h);
        const int STEPS = 22;
        float dt = (tc + h - t0) / float(STEPS);
        float jitter = hash21(gl_FragCoord.xy + fract(t) * 91.);
        for (int i = 0; i < STEPS && acc.a < .98; i++) {
            float tt = t0 + (float(i) + jitter) * dt;
            if (tt > t1) break;
            vec3 q = (rd * tt - C) / R;
            vec4 d = density(q + Params.w, length(q), mode, t);
            /* noise is offset by the seed, radius is not */
            float w = dt / R;
            acc.rgb += (1. - acc.a) * d.rgb * w;
            acc.a += (1. - acc.a) * clamp(d.a * w * 3., 0., 1.);
        }
    }

    /* Analytic layers: cheap, noise-free and stable at a distance. */
    float vis = clamp((scene - tc + R * .3) / (R * .35), 0., 1.) * step(0., tc);
    float ang = atan(dot(vPos - C, vec3(ModelViewMat[0][1], ModelViewMat[1][1], ModelViewMat[2][1])),
                     dot(vPos - C, vec3(ModelViewMat[0][0], ModelViewMat[1][0], ModelViewMat[2][0])));
    float fade = 1. - smoothstep(2.2, 3., b);
    if (mode == 0) {
        acc.rgb += vis * (vec3(.75, .95, 1.) * exp(-b * b * 46.) * 9. + vec3(.10, .45, 1.) * exp(-b * 2.6) * 2.6 * fade);
        /* Infall streaks, bent by rotation. */
        float k = pow(noise3(vec3(vec2(cos(ang + 1.6 / (b + .3) - t * 3.), sin(ang + 1.6 / (b + .3) - t * 3.)) * 4.5, b * 1.4 + t * 2.4)), 5.);
        acc.rgb += vis * vec3(.18, .62, 1.) * k * 9. * smoothstep(.35, .9, b) * (1. - smoothstep(1.2, 2.6, b));
        /* Light nearby is swallowed, which is what makes the core read against a bright sky. */
        acc.a = max(acc.a, vis * .72 * exp(-b * b * 1.1));
        /* A thin photon ring sells the lensing. */
        acc.rgb += vis * vec3(.5, .85, 1.) * exp(-pow((b - .34) * 26., 2.)) * 1.6;
    } else if (mode == 1) {
        acc.rgb += vis * (vec3(1., .85, .75) * exp(-b * b * 40.) * 9. + vec3(1., .05, .06) * exp(-b * 3.2) * 2.4 * fade);
        float ray = pow(noise3(vec3(cos(ang) * 5., sin(ang) * 5., t * 5.)), 4.);
        acc.rgb += vis * vec3(1., .12, .08) * ray * 7. * exp(-b * 1.5) * fade;
    } else {
        float core = exp(-b * b * 7.);
        acc.rgb += vis * (vec3(1., .86, 1.) * core * 5. + vec3(.62, .16, 1.) * exp(-pow((b - .93) * 9., 2.)) * 2.6);
        acc.rgb += vis * vec3(.48, .08, 1.) * exp(-max(0., b - .9) * 3.4) * 1.7 * step(.9, b) * fade;
        float arc = pow(ridge(vec3(cos(ang) * 1.6, sin(ang) * 1.6, b * 1.5 - t * 2.6), 3), 9.);
        acc.rgb += vis * vec3(.85, .5, 1.) * arc * 30. * smoothstep(.8, 1., b) * (1. - smoothstep(1.1, 2.4, b));
        acc.a = max(acc.a, vis * smoothstep(1., .8, b) * .92);
    }
    fragColor = vec4(acc.rgb * power, acc.a * clamp(power, 0., 1.));
}
