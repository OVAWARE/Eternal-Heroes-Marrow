#version 150
#moj_import <ascendant:fx.glsl>

/* A line of sunlight, and what is left hanging of it. uv.x: distance along in blocks, uv.y: across. Params: time, intensity, how far gone 0..1, seed */
uniform vec4 Params;

void main() {
    float t = Params.x, k = Params.z;
    vec2 g = vec2(floor(uv.x * 10.) / 10., (floor((uv.y * .5 + .5) * 15.) + .5) / 7.5 - 1.);
    float n = fbm(vec3(g.x * .9 - t * 26. * (1. - k), g.y * 1.6, Params.w), 3), y = abs(g.y) + (n - .5) * .30, thin = 1. - k;
    /* It goes from the outside in, and what is left breaks up. */
    float torn = smoothstep(k * 1.25 - .25, k * 1.25 + .05, fbm(vec3(g.x * .7, g.y * 1.2 + 4., Params.w), 3) + .12);
    float core = smoothstep(.34 * thin + .02, .10 * thin, y), hot = smoothstep(.66 * thin + .04, .18 * thin, y), halo = exp(-abs(uv.y) * 4.) * (1. - smoothstep(.7, 1., abs(uv.y)));
    /* Two strands wound round it. */
    float twist = uv.x * 1.5 - t * 9., s = min(abs(uv.y - .58 * sin(twist)), abs(uv.y + .58 * sin(twist)));
    vec3 c = vec3(1., .94, .88) * core * 6.5 + vec3(1., .44, .28) * hot * 3.2 + vec3(1., .28, .20) * halo * 1.5 * thin + vec3(1., .74, .60) * exp(-s * 26.) * 3.2 * thin;
    float o = Params.y * torn * soft(.15) * nearFade(.8) * vColor.a;
    fragColor = vec4(c * o, (core * .85 + hot * .4) * min(1., o));
}
