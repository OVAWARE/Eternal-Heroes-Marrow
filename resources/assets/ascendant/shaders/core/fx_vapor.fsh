#version 150
#moj_import <ascendant:fx.glsl>

/* Condensation and dust. uv.x: 0..1 around, uv.y: 0 (leading edge) .. 1 (trailing).
   Params: time, age 0..1, mode (0 cone, 1 ground ring, 2 pressure cone, 3 shock bell), seed. vColor: tint, opacity */
uniform vec4 Params;

void main() {
    float a = uv.x * TAU, age = Params.y;
    int mode = int(Params.z + .5);
    vec3 q = vec3(cos(a) * 1.7, sin(a) * 1.7, uv.y * 2.2 - Params.x * (mode == 0 ? 3.5 : 1.2) + Params.w);
    float n = fbm(q * 1.6, 4);
    float streak = fbm(vec3(cos(a) * 9., sin(a) * 9., uv.y * .8 - Params.x * 2. + Params.w), 3);
    float body;
    if (mode == 0) {
        float lead = smoothstep(0., .05, uv.y);
        float tail = 1. - smoothstep(.25 + n * .5, .7 + n * .5, uv.y);
        body = lead * tail * (.35 + 1.1 * mix(n, streak, .55));
        body += exp(-pow((uv.y - .04) * 24., 2.)) * .9;
    } else if (mode == 1) {
        body = smoothstep(0., .25, uv.y) * (1. - smoothstep(.45, 1., uv.y + (n - .5) * .6)) * smoothstep(.22, .7, n + .12) * 1.6;

    } else if (mode == 3) {
        /* Sheets of condensation torn into streamers, denser at the lips the shock leaves behind. */
        float sheet = fbm(vec3(cos(a) * 5., sin(a) * 5., uv.y * 3. - Params.x * 3. + Params.w), 4);
        float lips = 0.;
        for (int i = 0; i < 3; i++) lips += exp(-pow((uv.y - (.22 + float(i) * .27) - (n - .5) * .10) * (15. - float(i) * 3.), 2.)) * (1. - float(i) * .22);
        body = smoothstep(0., .06, uv.y) * (pow(streak, 1.7) * 1.5 * smoothstep(.95, .35, uv.y) + lips * (.35 + sheet)) * smoothstep(.12, .55, sheet + .12);
    } else {
        body = smoothstep(.0, .3, uv.y) * (1. - smoothstep(.7, 1., uv.y)) * pow(streak, 2.) * 2.6;
        body += exp(-pow((uv.y - .93) * 16., 2.)) * .8 * n;
    }
    if (mode < 2) body *= 1. - smoothstep(.70, 1., uv.y);
    /* A cloud has no outline: thin it where the surface turns edge-on. */
    vec3 facing = normalize(cross(dFdx(vPos), dFdy(vPos)));
    body *= smoothstep(.02, .50, abs(dot(facing, normalize(vPos))));
    float o = clamp(body, 0., 1.) * vColor.a * soft(.5) * nearFade(.7) * smoothstep(1., .55, age + (n - .5) * .5);
    vec3 lit = vColor.rgb * (.72 + .5 * n);
    /* Ice-fine droplets split light along the leading lips. */
    if (mode == 3 || mode == 0) lit *= mix(vec3(1.), .86 + .22 * cos(TAU * (uv.y * 1.6 + n * .5 + vec3(0., .16, .34))), .55);
    /* Slightly under-occluding keeps vapour luminous rather than chalky. */
    fragColor = vec4(lit * o * 1.05, o * .85);
}
