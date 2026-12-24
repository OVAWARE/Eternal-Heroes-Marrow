#version 150
#moj_import <ascendant:fx.glsl>

/* One side of a box that isn't quite solid: bright edges, a ruled pane, and now and then a glint across it.
   Params: time, how bright the edges are, how clear the pane is, texels to a side. vColor.a: opacity */
uniform vec4 Params;

void main() {
    float n = Params.w, o = vColor.a * soft(.12) * nearFade(.25);
    vec2 g = (floor((uv * .5 + .5) * n) + .5) / n;
    vec2 d = min(g, 1. - g) * n;
    float e = min(d.x, d.y), edge = step(e, 1.), inner = step(1., e) * step(e, 2.) * .35;
    float grid = max(step(abs(fract(g.x * 4.) - .5), 2. / n), step(abs(fract(g.y * 4.) - .5), 2. / n)) * .16;
    float glint = smoothstep(.10, 0., abs(fract((g.x + g.y) * .5 - Params.x * .45) - .5) - .02) * .35;
    vec3 c = vColor.rgb * (edge * Params.y + (inner + grid + glint) * .8) + vec3(1.) * edge * Params.y * .18;
    fragColor = vec4(c * o, (edge * .55 + (1. - edge) * Params.z) * o);
}
