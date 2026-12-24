#version 150
#moj_import <ascendant:fx.glsl>

/* Small flat things that tumble through the air. uv.x carries the shape: 4 * kind + x, with x and y in [-1,1].
   0 petal, 1 flower, 2 heart, 3 butterfly, 4 four-point star, 5 paint-drop leaf */
void main() {
    float kind = floor((uv.x + 2.) / 4.);
    vec2 p = vec2(uv.x - kind * 4., uv.y);
    int k = int(kind + .5);
    float px = max(fwidth(p.y), 1.0e-3) * 1.2, d, shade = 1.;
    vec3 c = vColor.rgb;
    float emit = .25;
    if (k == 0) {
        d = max(length(p - vec2(-.62, 0.)) - 1.05, length(p + vec2(-.62, 0.)) - 1.05);
        d = max(d, .16 - length(p - vec2(0., 1.)) );
        shade = .80 + .28 * p.y + .14 * exp(-p.x * p.x * 60.);
    } else if (k == 1) {
        d = flower(p * 1.08, 6., .42);
        float r = length(p);
        shade = .72 + .40 * r;
        c = mix(c, vec3(1., .99, .94), 1. - smoothstep(.26, .32, r));
    } else if (k == 2) {
        vec2 q = vec2(abs(p.x), p.y * 1.05 + .28);
        float a = atan(q.x, q.y - .18) / PI;
        d = length(q - vec2(0., .18)) - (.98 * (13. * a - 22. * a * a + 10. * a * a * a) / (6. - 5. * a) * .62 + .10);
        emit = .7;
        shade = 1.1 + .4 * exp(-dot(p - vec2(-.35, .30), p - vec2(-.35, .30)) * 22.);
    } else if (k == 3) {
        vec2 q = vec2(abs(p.x), p.y);
        float up = length((q - vec2(.46, .28)) * vec2(1., 1.05)) - .44, lo = length((q - vec2(.34, -.40)) * vec2(1.15, 1.)) - .32;
        d = min(min(up, lo), max(q.x - .055, abs(p.y) - .62));
        shade = .86 + .3 * smoothstep(-.10, -.18, up);
        c = mix(c, c * .28, step(q.x, .06));
        emit = .8;
    } else if (k == 4) {
        d = pow(abs(p.x), .55) + pow(abs(p.y), .55) - .98;
        emit = 2.4;
        c = mix(c, vec3(1.), exp(-dot(p, p) * 9.));
        px = max(px, .25);
    } else {
        d = length(vec2(p.x * 1.9, p.y + .15 * p.x * p.x)) - .95;
        shade = .8 + .3 * step(0., p.x);
    }
    float a = (1. - smoothstep(-px, px, d)) * vColor.a * soft(.08) * nearFade(.7);
    if (a < .004) discard;
    fragColor = vec4(c * c * shade * a * (.95 + emit), a * (k == 4 ? 0. : .96));
}
