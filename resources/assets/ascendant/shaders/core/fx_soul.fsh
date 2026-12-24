#version 150
#moj_import <ascendant:fx.glsl>

/* Params: time, kind, how far along. 0 a soul turned blue, 1 the light in an open mouth, 2 somewhere that somebody just was. Pixels throughout. */
uniform vec4 Params;

const float HEART[8] = float[8](102., 255., 255., 255., 126., 60., 24., 0.);

/* Eight by eight, the way it was drawn the first time. y down */
float heart(vec2 p) {
    vec2 g = floor(p * 4. + 4.);
    if (g.x < 0. || g.x > 7. || g.y < 0. || g.y > 7.) return 0.;
    return mod(floor(HEART[int(g.y)] / exp2(7. - g.x)), 2.);
}

void main() {
    float t = Params.x, kind = Params.y, k = Params.z;
    vec3 c = vec3(0.);
    float a = 0.;
    if (kind < .5) {
        vec2 p = vec2(uv.x, -uv.y) * 1.7;
        float h = heart(p), rim = 0.;
        for (int i = 0; i < 4; i++) rim = max(rim, heart(p + vec2(i < 2 ? (i == 0 ? .25 : -.25) : 0., i < 2 ? 0. : (i == 2 ? .25 : -.25))));
        vec3 blue = vec3(.02, .16, 1.);
        c = h > .5 ? mix(blue, vec3(.45, .65, 1.), step(p.y, -.5) * step(p.x, -.24) * step(-.76, p.x)) * 1.5 : rim * vec3(.75, .88, 1.) * 1.1;
        a = max(h, rim) * .95;
        /* Being pulled: chevrons going past, the way down is. */
        float n = fract(p.y * .5 + abs(p.x) * .5 - t * 3.);
        c += blue * step(.72, n) * step(abs(p.x), 1.25) * step(a, .5) * smoothstep(1.7, .7, abs(p.y)) * k * 1.3;
        c += blue * exp(-dot(p, p) * 1.5) * .35;
    } else if (kind < 1.5) {
        vec2 p = (floor(uv * 14.) + .5) / 14.;
        float r = length(p), an = atan(p.y, p.x), ray = step(.55, sin(an * 7. + t * 9.) * .5 + .5) * step(r, .95 * k);
        c = r < .30 + .16 * k ? vec3(1.8) : r < .46 + .22 * k ? vec3(.36, .86, 1.) * 1.4 : vec3(.10, .38, .95) * ray;
        a = step(r, .46 + .22 * k) * .7;
        c *= k; a *= k;
    } else {
        /* A square ring, because he does not see why it should be round. */
        vec2 p = (floor(uv * 20.) + .5) / 20.;
        float e = 1. - pow(1. - k, 3.), r = max(abs(p.x) * 1.25, abs(p.y)), left = 1. - k;
        float ring = step(abs(r - .95 * e), .05 + .10 * left), line = step(abs(p.x), .06 * left * left * 3.) * step(abs(p.y), 1. - .3 * k);
        c = vec3(.30, .80, 1.) * ring * left * 1.4 + vec3(1.6) * line * left;
        a = (ring * .3 + line * .6) * left;
    }
    float v = vColor.a * nearFade(.5);
    if (a + dot(c, vec3(1.)) < .01) discard;
    fragColor = vec4(c * v, a * v);
}
