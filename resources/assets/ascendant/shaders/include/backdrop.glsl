#version 150
#moj_import <ascendant:common.glsl>

/* What every backdrop of the selection screen shares. A core shader imports this and defines theme(): p has its origin in the middle of
   the screen, y down, and is 1 tall; t is in seconds. Params: time, how far it has wiped in over the last one, aspect, opacity. */
uniform vec4 Params;
uniform vec4 Tint;
uniform vec4 Tint2;

in vec2 uv;
in vec4 vColor;
out vec4 fragColor;

vec3 theme(vec2 p, float t);

/* Fine stars, the same in every sky. @param d view direction */
vec3 stars(vec3 d, float t, vec3 tint) {
    vec3 q = d * 60., i = floor(q);
    return tint * step(hash31(i), .035) * smoothstep(.35, 0., length(fract(q) - .5)) * (.5 + .5 * sin(t * 2. + hash31(i + 2.) * 40.));
}
/* A point of light with n thin rays. */
float glint(vec2 p, float size, float n, float spin) {
    float r = length(p) / size, a = atan(p.y, p.x) + spin;
    return exp(-r * r * 26.) * 1.6 + pow(abs(cos(a * n * .5)), 34.) * exp(-r * 3.4) * .9 + exp(-r * 5.) * .22;
}

/* One bolt from top to bottom: distance to a jagged line that is redrawn every beat. */
float bolt(vec2 p, float beat, float seed) {
    float y = p.y * 2.6 + seed * 9., w = 0., amp = .34, f = 1.;
    for (int o = 0; o < 5; o++) { float g = y * f, b = floor(g); w += amp * (mix(hash21(vec2(b, beat + f)), hash21(vec2(b + 1., beat + f)), fract(g)) - .5); amp *= .52; f *= 2.1; }
    return abs(p.x - w);
}
void main() {
    float k = 1.;
    if (Params.y < 1.) {
        /* Diagonal wipe, ragged at the edge. */
        float edge = uv.x + (uv.y - .5) * .35 + (fbm(vec3(uv * 4., Params.x * .3), 3) - .5) * .25;
        k = smoothstep(-.06, .06, Params.y * 1.6 - .3 - edge);
        if (k <= 0.) discard;
    }
    vec3 c = theme((uv - .5) * vec2(Params.z, 1.), Params.x);
    c *= 1. - .62 * pow(length((uv - .5) * vec2(1.1, 1.)), 1.8) * 1.6;
    /* Darken the text columns. */
    c *= mix(.42, 1., smoothstep(.0, .46, uv.x)) * mix(.30, 1., smoothstep(.86, .58, uv.x));
    c += (1. - k) * 1.3 * (1. - .6 * abs(uv.y - .5));
    c += (hash21(gl_FragCoord.xy) - .5) / 255.;
    fragColor = vec4(min(c, 1.), Params.w * k);
}
