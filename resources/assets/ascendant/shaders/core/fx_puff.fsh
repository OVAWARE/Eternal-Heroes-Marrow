#version 150
#moj_import <ascendant:fx.glsl>

/* Dust and smoke. uv.x carries a per-puff seed in steps of 4; vColor is tint and opacity. */
void main() {
    float seed = floor((uv.x + 2.) / 4.);
    vec2 p = vec2(uv.x - seed * 4., uv.y);
    float r = length(p);
    if (r > 1.) discard;
    float n = fbm(vec3(p * 1.7, seed * 3.7), 4);
    float d = smoothstep(1., .15, r + (n - .5) * 1.1);
    float dissolve = smoothstep(1. - vColor.a, 1.25 - vColor.a * .6, n + .35);
    /* Fake a lit volume: brighter where the billow faces up. */
    float lit = .74 + .30 * clamp(p.y * .6 + (n - .45) * 1.6, -1., 1.);
    /* Cloud and steam in full daylight are as bright as anything gets. */
    lit *= 1. + .5 * smoothstep(.90, .97, min(vColor.r, min(vColor.g, vColor.b)));
    float o = d * mix(vColor.a, dissolve * vColor.a, .5) * soft(.6) * nearFade(1.2);
    fragColor = vec4(vColor.rgb * lit * o, o);
}
