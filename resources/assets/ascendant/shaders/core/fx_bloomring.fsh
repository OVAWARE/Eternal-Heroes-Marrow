#version 150
#moj_import <ascendant:fx.glsl>

/* Flower-shaped shockwave on a billboard or a flat quad. uv in [-1,1]. Params: progress, seed, mode, petals.
   mode 0 one colour (vertex colour), 1 prismatic */
uniform vec4 Params;

void main() {
    float t = Params.x, r = length(uv), a = atan(uv.y, uv.x) + Params.y + t * .9;
    if (r > 1.) discard;
    float lobes = pow(abs(cos(a * Params.w * .5)), .45);
    float size = (.12 + .80 * (1. - pow(1. - t, 3.))) * (.74 + .26 * lobes);
    float w = mix(.16, .035, t);
    float ring = exp(-pow((r - size) / w, 2.)), inner = smoothstep(size, size * .2, r) * smoothstep(size + .01, size - .02, r);
    float echo = exp(-pow((r - size * .72) / (w * .6), 2.)) * .5;
    float ray = pow(noise3(vec3(cos(a) * 6., sin(a) * 6., Params.y * 7.)), 5.) * smoothstep(size + .1, size * .3, r) * 3.;
    vec3 base = Params.z > .5 ? rainbow(a / TAU + r * .55 - t * .5) : vColor.rgb;
    vec3 c = base * (ring * 3.2 + echo * 2. + inner * .35 + ray * (1. - t)) + vec3(1.) * ring * ring * ring * .9;
    float fade = (1. - t) * (1. - t * .5) * vColor.a * soft(.5) * nearFade(1.2) * (1. - smoothstep(.92, 1., r));
    fragColor = vec4(c * fade, ring * fade * .35);
}
