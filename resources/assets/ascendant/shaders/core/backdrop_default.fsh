#version 150
#moj_import <ascendant:backdrop.glsl>

/* For a hero without a sky of its own: weather in their two colours, and something bright in the middle of it. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(t * .015, 0., t * .02), 3), l = length(p) + 1.0e-3, a = atan(p.y, p.x);
    vec3 c = vec3(.010, .011, .022) + Tint.rgb * .42 * pow(fbm(d * 2.6 + w * 1.9, 4), 2.) * 1.7 + Tint2.rgb * .30 * pow(fbm(d * 3.1 - w * 1.6 + 7., 4), 2.) * 1.6;
    c += stars(d, t, vec3(1., .95, .92));
    float an = a + .5 * log(l) + w * .7;
    c += Tint.rgb * pow(ridge(vec3(cos(an) * 1.7, sin(an) * 1.7, l * 1.9 - t * .28), 4), 4.) * 3. * exp(-l * 2.3);
    c += mix(Tint2.rgb, vec3(1.), .25) * pow(ridge(vec3(cos(an) * 3.6, sin(an) * 3.6, l * 2.3 - t * .5 + 5.), 3), 6.) * 3.4 * exp(-l * 2.8);
    return c + Tint.rgb * exp(-l * 4.5) * .55;
}
