#version 150
#moj_import <ascendant:backdrop.glsl>

/* Sunrise seen from the edge of space: the air lights up along the curve of the world. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.1 + vec3(0., 0., t * .02), 3);
    vec3 c = vec3(.008, .014, .040) + vec3(.05, .10, .36) * pow(fbm(d * 2.5 + w * 1.6, 4), 2.) * 1.5;
    c += stars(d, t, vec3(1., .94, .84));
    /* World, sun, and how far above the ground each point is. */
    vec2 o = p - vec2(0., 1.62), s = p - vec2(.02, .175);
    float alt = length(o) - 1.36, l = length(s), a = atan(s.y, s.x);
    float day = exp(-abs(p.x) * 1.7);
    float beams = ridge(vec3(cos(a) * 1.5, sin(a) * 1.5, l * 1.5 - t * .28 + w), 4);
    c += vec3(1., .50, .12) * pow(beams, 4.) * 3.4 * exp(-l * 2.5) * smoothstep(-.02, .16, alt);
    c += vec3(1., .20, .06) * pow(ridge(vec3(cos(a) * 2.4, sin(a) * 2.4, l * 2.6 - t * .5 + 7.), 4), 5.) * 2.4 * exp(-l * 1.7);
    c += vec3(1., .56, .20) * exp(-l * 5.) * .62;
    float air = exp(-max(alt, 0.) * 15.), line = exp(-abs(alt) * 95.);
    c += vec3(.10, .32, 1.) * air * .55 * (.25 + day) + vec3(1., .52, .18) * exp(-max(alt, 0.) * 32.) * day * .70;
    /* Night side: cloud, lit from the horizon. */
    float ground = smoothstep(.004, -.006, alt), depth = clamp(-alt * 3.2, 0., 1.);
    vec3 g = vec3(o.x * 2.4 / (.3 + depth), depth * 5. / (.4 + depth), t * .03);
    float cloud = fbm(g * 1.6 + fbm(g * 1.3, 3) * 1.5, 4);
    vec3 land = vec3(.006, .010, .026) + mix(vec3(.05, .12, .34), vec3(1., .38, .10), day * (1. - depth)) * pow(cloud, 2.6) * 1.7 * exp(-depth * 2.6);
    c = mix(c, land, ground);
    c += mix(vec3(.20, .50, 1.), vec3(1., .86, .62), day) * line * (.30 + .95 * day);
    c += vec3(1., .93, .78) * exp(-l * l * 420.) * smoothstep(-.03, .02, alt) * 1.2;
    return c;
}
