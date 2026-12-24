#version 150
#moj_import <ascendant:fx.glsl>

/* A shield made of light, in hexagons. uv -1..1. Params: time, how far it has unfolded, how full it is 0..1, ticks since it was hit */
uniform vec4 Params;

/* Distance to the edge of the nearest hexagon, and which one. */
vec3 hex(vec2 p) {
    const vec2 s = vec2(1., 1.7320508);
    vec4 id = floor(vec4(p, p - vec2(.5, 1.)) / s.xyxy) + .5, h = vec4(p - id.xy * s, p - (id.zw + .5) * s);
    vec3 r = dot(h.xy, h.xy) < dot(h.zw, h.zw) ? vec3(h.xy, id.x * 3. + id.y * 17.) : vec3(h.zw, id.z * 3. + id.w * 17. + 5.);
    vec2 a = abs(r.xy);
    return vec3(.5 - max(dot(a, s * .5), a.x), r.z, 0.);
}

void main() {
    float t = Params.x, up = Params.y, full = Params.z;
    vec2 p = (floor(uv * 26.) + .5) / 26.;
    vec3 h = hex(p * 2.9 + vec2(0., .02));
    vec2 a = abs(p);
    float rim = max(a.x * .8660254 + a.y * .5, a.y), show = step(rim, .92 * up);
    if (show < .5) discard;
    float edge = step(h.x, .075), pulse = .5 + .5 * sin(t * 3. + hash11(h.y) * 6.28), r = length(p);
    vec3 cyan = vec3(.30, .84, 1.), gold = vec3(1., .72, .22), base = mix(cyan, gold, full * .85);
    float ring = Params.w < 14. ? step(abs(r - Params.w * .085), .07) * (1. - Params.w / 14.) : 0.;
    float lit = step(1. - full * .75, hash11(h.y * 1.7 + 3.));
    vec3 c = base * (edge * (.55 + .5 * smoothstep(.3, .9, r)) + .05 + .05 * pulse + lit * (.22 + .18 * pulse) + ring * 1.3) + vec3(.9, 1., 1.) * step(.85 * up, rim) * 1.05;
    float v = vColor.a * nearFade(.3) * mix(.5, 1., soft(.2));
    fragColor = vec4(c * v, (.10 + .12 * edge + .10 * lit) * v);
}
