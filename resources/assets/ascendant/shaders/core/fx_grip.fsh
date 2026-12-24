#version 150
#moj_import <ascendant:fx.glsl>

/* The Knight's hold on something: a broken ring round it, and whatever way it is being moved, marks going that way.
   uv -1..1. Params: time, flow -1 pull .. 1 push, shut 0..1, blocks from the middle to the edge (negative: one ripple on its way) */
uniform vec4 Params;

void main() {
    float t = Params.x, flow = Params.y, shut = Params.z, B = abs(Params.w), grid = Params.w < 0. ? 9. : max(6., floor(B * 12.));
    vec2 p = (floor(uv * grid) + .5) / grid;
    float r = length(p), a = atan(p.y, p.x) / TAU + .5, px = 1. / grid;
    vec3 pale = vec3(.93, .88, 1.), tint = mix(vec3(.56, .36, .98), vec3(1., .12, .20), shut);
    vec3 c = vec3(0.);
    float hide = 0.;
    if (Params.w < 0.) {
        /* Seen end on it is a square-cornered ring with four gaps in it. */
        float on = step(abs(r - .78), px * .9) * step(.13, abs(fract(a * 4. + .125) - .5));
        c = mix(tint, pale, .55) * on * 1.3;
        hide = on * .5;
    } else {
        float turn = t * mix(.10, -.22, shut);
        float seg = fract(a * 10. + turn * 10.), at = .66 - .03 * shut * sin(t * 16.);
        float dash = step(abs(r - at), px * .75) * step(seg, .58);
        float inner = step(abs(r - at + px * 3.), px * .55) * step(fract(a * 20. - turn * 14.), .22);
        /* Marks in lanes, each at its own pace. */
        float lane = floor(a * 36.), h = hash21(vec2(lane, 3.)), mid = abs(fract(a * 36.) - .5) * r;
        float go = fract(h * 9. + t * (.10 + 1.5 * flow) * (.7 + .6 * h)), where_ = mix(.70, 1., go), len = px * (1. + 3. * abs(flow));
        float mark = step(h, .55) * step(abs(r - where_), len) * step(mid, .22) * sin(go * PI);
        c = pale * dash * 1.25 + mix(tint, pale, .4) * inner + tint * mark * 2.;
        /* A breath of colour, so it reads against a bright sky as well. */
        float haze = smoothstep(1., .62, r) * smoothstep(.40, .66, r);
        c += tint * haze * (.10 + .16 * shut);
        hide = clamp(dash * .8 + inner * .5 + mark * .6 + haze * .18, 0., 1.);
    }
    if (hide < .004) discard;
    float v = vColor.a * nearFade(.6) * soft(.12);
    fragColor = vec4(c * v, hide * v);
}
