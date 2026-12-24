#version 150
#moj_import <ascendant:fx.glsl>

/* Everything Weaver makes. Params: time, kind, how much of it has been woven, light it stands in.
   Kinds: 0 a twisted thread (uv.x blocks along, uv.y across), 1 a net (uv -1..1), 2 a band wound round something,
   3 the scarf (uv.x along 0..1) */
uniform vec4 Params;

const vec3 BONE = vec3(.95, .92, .91), RED = vec3(.86, .05, .09), PALE = vec3(1., .52, .48);

/* Thread i of a family of parallel ones: how much of it is here, and its own rounded shading. */
vec2 strand(float x, float w) {
    float d = abs(fract(x) - .5) / w;
    return vec2(smoothstep(1., .72, d), sqrt(max(0., 1. - d * d)));
}

float diamond(vec2 p) { return abs(p.x) + abs(p.y); }

void main() {
    float t = Params.x, kind = Params.y, made = Params.z, v = vColor.a * nearFade(.35);
    vec3 c = vec3(0.);
    float a = 0.;
    if (kind < .5) {
        float tw = sin(uv.x * 9.), over = cos(uv.x * 9.), y = uv.y * 1.5;
        float p = (y - tw * .42) / .56, q = (y + tw * .42) / .56;
        float s = 1. - p * p, u = 1. - q * q;
        bool first = over > 0. ? s > 0. : u <= 0.;
        float lit = sqrt(max(0., first ? s : u));
        a = smoothstep(0., .25, max(s, u));
        float run = exp(-abs(fract(uv.x * .11 - t * .9) - .5) * 26.);
        c = vColor.rgb * (a * (.30 + .62 * lit) + exp(-y * y * 1.4) * .16) + vColor.rgb * run * a * 1.1;
    } else if (kind < 1.5) {
        float r = length(uv), an = atan(uv.y, uv.x);
        if (r > 1.02) discard;
        /* Warp goes in first and weft follows it round, so the net closes up like an iris. */
        vec2 g = rot2(.785) * uv * 7.;
        vec2 x = strand(g.x, .115), y = strand(g.y, .115);
        float up = step(.5, fract((floor(g.x) + floor(g.y)) * .5));
        x.x *= smoothstep(made * 1.5, made * 1.5 - .2, abs(uv.x + uv.y) * .7 + .1);
        y.x *= smoothstep(made * 1.5 - .4, made * 1.5 - .6, abs(uv.x - uv.y) * .7 + .1);
        float knot = smoothstep(.19, .13, length(fract(g) - .5)) * x.x * y.x;
        float hem = smoothstep(.055, .035, abs(r - .955)), twist = .65 + .35 * sin(an * 70.);
        float line = max(x.x, y.x) * step(r, .955);
        a = clamp(max(line, hem), 0., 1.);
        c = BONE * (x.x * x.y * mix(.55, .85, up) + y.x * y.y * mix(.85, .55, up)) * .8 * step(r, .955);
        c = mix(c, PALE * 1.3, clamp(knot * 1.6, 0., 1.));
        c = mix(c, RED * 1.5 * twist, hem);
        c += RED * exp(-abs(r - fract(t * .35)) * 14.) * line * .9;
    } else if (kind < 2.5) {
        float y = uv.y * 2.5 + .12 * sin(uv.x * 5.), id = floor(y);
        vec2 s = strand(y, .47);
        a = smoothstep(1., .9, abs(uv.y)) * step(uv.x, made);
        c = mix(BONE, RED * 1.35, step(.78, hash11(id + 5.))) * (.16 + .66 * s.y) * a;
        c *= .82 + .18 * sin(uv.x * 40. + id * 2.);
    } else {
        float x = uv.x, y = uv.y, fold = .5 + .5 * sin(y * 5. + x * 7. - t * 2.);
        float weave = .92 + .08 * sin(y * 40.) * sin(x * 220.);
        vec3 k = mix(vec3(.80, .05, .08), vec3(.42, .02, .04), smoothstep(.0, .5, x));
        float bar = max(step(abs(x - .80), .022), step(abs(x - .87), .010));
        float zig = step(abs(x - .70 - .025 * (abs(fract(y * 2.) - .5) * 2. - .5)), .011);
        k = mix(k, BONE, max(bar, zig));
        k = mix(k, PALE, step(.955, x) * step(.35, fract(y * 4.5)));
        a = (1. - step(.955, x) * step(fract(y * 4.5), .35)) * smoothstep(1., .93, abs(y));
        c = k * (.55 + .5 * fold) * weave * Params.w * a;
    }
    float s = soft(kind > .5 && kind < 1.5 ? .12 : kind > 1.5 && kind < 2.5 ? .015 : .05);
    fragColor = finite(vec4(c * v * s, a * v * s));
}
