#version 150
#moj_import <ascendant:fx.glsl>

/* The streak a dash leaves. uv.x: blocks along, uv.y: -1..1 across. vColor.a opacity.
   Params: time, mode (0 one colour, 1 six hard bands), length, seed */
uniform vec4 Params;

void main() {
    float t = Params.x, y = uv.y, k = uv.x / max(Params.z, .1);
    vec3 c;
    float o;
    if (Params.y > .5) {
        /* Stripes that ripple like a ribbon and crumble into blocks at the tail. */
        float yy = y * .5 + .5 + .06 * sin(uv.x * 1.7 - t * 11.);
        float band = floor(yy * 6.);
        if (yy < 0. || yy > 1.) discard;
        vec2 cell = floor(vec2(uv.x * 5. - t * 6., yy * 12.));
        float crumble = step(hash21(cell + Params.w), 1.25 - k * 1.35);
        c = rainbow(band / 6. * .86 + .97);
        float line = smoothstep(.0, .12, fract(yy * 6.)) * smoothstep(1., .88, fract(yy * 6.));
        o = crumble * (.62 + .38 * line);
        c *= .9 + .5 * line;
    } else {
        float n = fbm(vec3(uv.x * .8 - t * 7., y * 2.2, Params.w), 3);
        float core = exp(-y * y * 26.), body = 1. - smoothstep(.18 + n * .5, .42 + n * .75, abs(y) + k * .25);
        float wisp = pow(ridge(vec3(uv.x * .5 - t * 5., y * 3.4, Params.w + 4.), 3), 5.) * 2.6 * (1. - smoothstep(.6, 1., abs(y)));
        c = vColor.rgb * (body * 1.6 + wisp) + vec3(.92, .97, 1.) * core * 1.9;
        o = clamp(body + core * .5, 0., 1.) * .75;
    }
    float v = vColor.a * soft(.35) * nearFade(1.4);
    fragColor = vec4(c * v, o * v);
}
