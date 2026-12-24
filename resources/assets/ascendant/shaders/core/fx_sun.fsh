#version 150
#moj_import <ascendant:fx.glsl>

/* A star small enough to hold. Params: time, kind (0 burning, 1 put out), intensity, seed. Orb: camera-relative centre, radius */
uniform vec4 Params;
uniform vec4 Orb;

void main() {
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float R = Orb.w, t = Params.x, power = Params.z, tc = dot(C, rd), b = sqrt(max(0., dot(C, C) - tc * tc)) / R;
    bool dark = Params.y > .5;
    float vis = clamp((sceneDistance(rd) - tc + R * .4) / (R * .5), 0., 1.) * step(0., tc + R);
    float ang = atan(dot(vPos - C, vec3(ModelViewMat[0][1], ModelViewMat[1][1], ModelViewMat[2][1])), dot(vPos - C, vec3(ModelViewMat[0][0], ModelViewMat[1][0], ModelViewMat[2][0])));
    vec3 c = vec3(0.);
    float a = 0.;
    if (b < 1.) {
        float h = sqrt(1. - b * b), near = tc - h * R;
        vec3 n = (rd * (near > 0. ? near : tc + h * R) - C) / R;
        n.xz = rot2(t * .35) * n.xz;
        /* The surface is made of blocks like everything else, and boils one block at a time. */
        vec3 q = (floor(n * 9.) + .5) / 9.;
        float cell = fbm(q * 2.6 + vec3(0., t * .55, Params.w), 3), vein = pow(ridge(q * 2.2 - vec3(t * .30, 0., Params.w), 3), 3.);
        if (dark) {
            c = vec3(.62, .48, .95) * pow(1. - h, 5.) * 1.4;
        } else {
            c = mix(vec3(.95, .16, .10), vec3(1., .50, .34), smoothstep(.25, .65, cell)) * 1.5 + vec3(1., .82, .70) * vein * 4.5;
            c = (c * (.45 + .75 * h) + vec3(1., .92, .86) * h * h * .25) * .62;
        }
        a = 1.;
    }
    float out_ = max(0., b - 1.), fade = 1. - smoothstep(2.1, 3., b);
    /* Rays, chunky and never still. */
    float step_ = floor(ang / TAU * 40.) / 40. * TAU;
    float ray = mix(noise3(vec3(cos(ang) * 3.2, sin(ang) * 3.2, t * 1.3 + Params.w)), noise3(vec3(cos(step_) * 5., sin(step_) * 5., t * 2.2)), .5);
    if (dark) {
        c += vec3(1., .72, .74) * (exp(-pow((b - 1.03) * 17., 2.)) * 4.2 + exp(-out_ * 5.) * pow(ray, 2.) * 2.4 * step(1., b));
        a = max(a, exp(-out_ * 1.5) * .86) * mix(1., fade, step(1., b));
    } else {
        c += vec3(1., .42, .28) * exp(-out_ * 2.7) * (.45 + 2.6 * pow(ray, 2.)) * fade + vec3(1., .78, .66) * exp(-pow((b - 1.) * 9., 2.)) * 1.2;
        a = max(a, exp(-out_ * 4.) * .35 * fade);
    }
    fragColor = vec4(c * power, a * min(1., power)) * vis;
}
