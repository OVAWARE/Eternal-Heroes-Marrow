#version 150
#moj_import <ascendant:fx.glsl>

/* Hand-drawn style impact star. uv in [-1,1]^2. Params: age 0..1, seed, spikes, ring. vColor tint */
uniform vec4 Params;

void main() {
    float r = length(uv), a = atan(uv.y, uv.x) / TAU + .5, age = Params.x;
    float cell = floor(a * Params.z), f = fract(a * Params.z) - .5;
    float h = hash11(cell + Params.y * 57.), h2 = hash11(cell * 3.1 + Params.y * 17.);
    float len = (.35 + .65 * h) * (1. - pow(1. - min(1., age * 3.5), 3.));
    float tail = smoothstep(.0, 1., age) * len;
    float width = (.5 * (1. - r / max(len, .01))) * (.35 + .65 * h2) * (1. - age);
    float spike = smoothstep(width, width * .4, abs(f)) * step(r, len) * smoothstep(tail * .85, tail + .06, r);
    float flash = exp(-r * r * (14. + age * 70.)) * (1. - age) * 3.;
    float rr = .12 + age * .8;
    float ring = exp(-pow((r - rr) * (26. - age * 10.), 2.)) * (1. - age) * Params.w;
    vec3 c = vColor.rgb * (spike * 3.4 + ring * 2.2 + flash) + vec3(1.) * (flash * .8 + spike * .9 * (1. - age));
    float k = vColor.a * soft(.6) * (1. - smoothstep(.9, 1., r));
    fragColor = vec4(c * k, clamp(spike + flash, 0., 1.) * .35 * k);
}
