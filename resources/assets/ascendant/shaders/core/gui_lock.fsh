#version 150
#moj_import <ascendant:common.glsl>

/* Lock-on marker. uv 1 = marker radius. Params: time, style (0 Paragon, 1 Limitless, 2 Flowery), part (0 crest, 1 acquiring frame).
   State: settle 0..1, hit flash, radius in gui pixels */
uniform vec4 Params;
uniform vec4 State;
uniform vec4 Tint;
uniform vec4 Tint2;

in vec2 uv;
in vec4 vColor;
out vec4 fragColor;

float stroke(float d, float w, float px) { return 1. - smoothstep(w - px, w + px, abs(d)); }
float fill(float d, float px) { return 1. - smoothstep(-px, px, d); }

/* Cut gem: flat top, long point down. */
float gem(vec2 p, float s) {
    p.x = abs(p.x);
    p.y += .12 * s;
    float d = dot(p - vec2(.78, -.18) * s, normalize(vec2(1.05, .74)));
    d = max(d, dot(p - vec2(.78, -.18) * s, normalize(vec2(.42, -.34))));
    return max(d, -p.y - .52 * s);
}

/* Lens between two circles: an eye. */
float eye(vec2 p, float s) {
    p = abs(p);
    return length(p + vec2(0., .62 * s)) - 1.18 * s;
}

void main() {
    float px = max(fwidth(uv.x), 1.0e-4), w = max(.55 / max(State.z, 1.), .006), t = Params.x;
    vec3 col = vec3(0.);
    float alpha = 0., shadow = 0.;
    if (Params.z > .5) {
        if (Params.y < .5) {
            vec2 p = abs(uv);
            float d = max(max(p.x, p.y) - .86, (p.x + p.y - 1.40) * .7071);
            alpha = stroke(d + w, w * 1.2, px) * smoothstep(.50, .54, min(p.x, p.y));
        } else if (Params.y > 1.5) {
            /* Six petals closing on them. */
            float a = atan(uv.y, uv.x) + (1. - State.x) * 1.4, r = length(uv);
            float size = .78 + .20 * pow(abs(cos(a * 3.)), .5);
            alpha = stroke(r - size, w, px) * smoothstep(.12, .30, abs(cos(a * 3.)));
        } else {
            float r = length(uv), a = atan(uv.y, uv.x) / TAU + .5;
            alpha = stroke(r - .98, w * .7, px) * .9
                  + stroke(r - .86, w * .5, px) * smoothstep(.10, .14, abs(fract(a * 3. + State.x * .5) - .5)) * .6;
        }
        col = mix(Tint.rgb, vec3(1.), .35);
    } else if (Params.y > 1.5) {
        vec2 q = rot2(t * .7 + State.y * 1.2) * uv;
        float d = flower(q, 5., .40), r = length(uv);
        col = mix(Tint.rgb * (.70 + .45 * r), vec3(1.), State.y * .7);
        col = mix(col, Tint.rgb * .45, stroke(d + .06, .07, px));
        col = mix(col, vec3(1., .99, .95), fill(r - .30, px));
        alpha = fill(d, px);
        shadow = fill(d - .16, px + .18) * .5;
    } else if (Params.y < .5) {
        float d = gem(uv, 1.);
        float body = fill(d, px), rim = stroke(d + .10, .10, px);
        float facet = uv.x > 0. ? .82 : 1.12;
        col = mix(mix(Tint2.rgb, Tint.rgb, .55) * facet, mix(Tint.rgb, vec3(1.), .45), rim);
        col = mix(col, vec3(1.), State.y * .85);
        alpha = body;
        shadow = fill(d - .22, px + .18) * .55;
    } else {
        float d = eye(uv, 1.), lid = stroke(d + .08, .10, px), inside = fill(d + .1, px);
        float iris = fill(length(uv) - .40 * (1. - State.y * .35), px), pupil = fill(length(uv) - .15, px);
        col = mix(vec3(.03, .05, .11), mix(Tint.rgb, vec3(1.), .25 + .25 * smoothstep(.4, .1, length(uv))), iris);
        col = mix(col, vec3(1.), pupil);
        col = mix(col, mix(Tint.rgb, vec3(1.), .55), lid);
        col = mix(col, vec3(1.), State.y * .7);
        alpha = max(lid, inside * mix(.72, 1., iris));
        shadow = fill(d - .16, px + .18) * .5;
    }
    float outA = max(alpha, shadow);
    fragColor = vec4(outA > .001 ? col * (alpha / outA) : vec3(0.), outA) * vColor;
    if (fragColor.a < .004) discard;
}
