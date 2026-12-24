#version 150
#moj_import <ascendant:fx.glsl>

/* The hole a dark fountain comes out of, flat on the ground. uv -1..1. Params: time, open 0..1, how long it has been building 0..1, blocks from middle to edge */
uniform vec4 Params;

void main() {
    float B = Params.w, t = Params.x, open = Params.y, grid = floor(B * 6.);
    vec2 p = (floor(uv * grid) + .5) / grid;
    float r = length(p), px = 1. / grid;
    if (r > 1. || open < .01) discard;
    vec2 dir = p / max(r, 1.0e-3);
    /* Torn, with a few long cracks running out. */
    float rag = noise3(vec3(dir * 2.6, 1.)), crack = powSafe(noise3(vec3(dir * 6.5, 7.)), 5.), lap = noise3(vec3(dir * 5., t * 1.8));
    float R = (.30 + .16 * rag + .95 * crack + .05 * lap + .05 * Params.z) * open, d = r - R;
    float in_ = step(d, 0.), rim = step(abs(d + px * .5), px * .9);
    /* Rings going out over it, the way they do round something heavy. */
    float ring = step(fract(r * B * .42 - t * 1.7 + rag * .25), .10) * in_ * smoothstep(0., .4, r / max(R, .01));
    float glow = exp(-max(d, 0.) * B * .55) * (1. - in_), flame = floor(glow * (.35 + .8 * lap) * 6.) / 6.;
    vec3 c = vec3(.012, .005, .025) * in_ + vec3(.34, .20, .66) * ring + vec3(1., .95, 1.) * rim * 1.2 + vec3(1., .06, .14) * flame * .7;
    float v = vColor.a * nearFade(1.) * soft(.05) * smoothstep(1., .85, r);
    fragColor = vec4(c * v, clamp(in_ * .97 + rim * .5 + flame * .3, 0., 1.) * v);
}
