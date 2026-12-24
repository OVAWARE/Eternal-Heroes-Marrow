#version 150
#moj_import <ascendant:fx.glsl>

/* Heat vision. uv.x: distance along beam in blocks. uv.y: -1..1 across. Params: time, intensity, outside view, seed */
uniform vec4 Params;

void main() {
    float t = Params.x, y = abs(uv.y);
    float n = fbm(vec3(uv.x * 1.7 - t * 34., uv.y * 1.8, Params.w + t * 3.), 3);
    float pulse = .85 + .3 * noise3(vec3(uv.x * .35 - t * 22., Params.w, 0.));
    float edge = y + (n - .45) * .34;
    float core = exp(-pow(edge * 7.5, 2.));
    float hot = exp(-pow(edge * 3.4, 2.));
    float halo = exp(-y * 4.2) * (1. - smoothstep(.75, 1., y));
    /* Loose filaments peel off the core and get dragged downrange. */
    float fil = pow(ridge(vec3(uv.x * .9 - t * 26., uv.y * 2.4, t * 2. + Params.w), 2), 5.) * exp(-y * 3.);
    vec3 col = vec3(1., .93, .78) * core * 6.
             + vec3(1., .30, .07) * hot * 3.4 * pulse
             + vec3(1., .035, .02) * halo * 1.5 * pulse
             + vec3(1., .16, .05) * fil * 2.2;
    /* From the hero's own eyes the start is on screen, so it has to fade in from nothing. */
    float ends = Params.z > .5 ? smoothstep(0., .35, uv.x) * .85 + .15 : pow(smoothstep(0., .11, uv.x), 1.4);
    /* Params.z: 1 when seen from outside, where a beam passing the lens dissolves. */
    float k = Params.y * ends * soft(.05) * mix(1., smoothstep(.15, 1.3, length(vPos)), Params.z);
    fragColor = vec4(col * k, (core * .8 + hot * .35) * clamp(k, 0., 1.));
}
