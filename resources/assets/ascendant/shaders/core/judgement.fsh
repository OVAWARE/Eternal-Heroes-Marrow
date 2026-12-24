#version 150
#moj_import <ascendant:common.glsl>
#moj_import <ascendant:hall.glsl>

/* Bad Time: a corridor of gold light, with whoever is in it still standing in the middle. And then the lights go out. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Hall;    /* cos and sin of the way he faced, lights out */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }
/* Into the corridor's own directions. */
vec3 turned(vec3 v) { return vec3(v.x * Hall.x + v.z * Hall.y, v.y, -v.x * Hall.y + v.z * Hall.x); }

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz;
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float R = Domain.w, open = Params.z, close = Params.w, t = Params.x, on = 1. - close * close;
    bool isSky = depth >= .999999 || P.y - C.y > 40. && length(P) > 50.;
    float within = smoothstep(R + 1., R - 5., length(C * vec3(1., .5, 1.))), seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || length(P) > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + t * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    float level = C.y + .13 * smoothstep(0., .4, open) - .5 * close, far = isSky ? 1.0e5 : length(P), hit = rd.y < -1.0e-4 ? level / rd.y : -1.;
    vec3 W = rd * hit, o = turned(-vec3(C.x, level, C.z)), d = turned(rd);
    o = clamp(o, vec3(-WIDE + .5, .05, -1.0e4), vec3(WIDE - .5, HIGH - .5, 1.0e4));
    vec2 w = W.xz - C.xz;
    float edge = R - length(w), k, seen = far;
    bool ground = hit > 0. && hit < far + .02 && edge > 0.;
    vec3 col;
    gl_FragDepth = depth;
    if (ground) {
        vec3 f = turned(vec3(w.x, 0., w.y));
        col = hallFloor(f.xz, 8., hit);
        /* Polished. */
        float s2;
        vec3 up = hall(vec3(f.x, .05, f.z), d * vec3(1., -1., 1.), t, 4., s2);
        col = mix(col, up, .07 + .22 * pow(1. - abs(d.y), 4.));
        col = mix(col, vec3(1.9, 1.4, .6), smoothstep(1.4, 0., edge) * step(open, .98));
        seen = hit; k = on;
        vec4 clip = ViewProj * vec4(W, 1.);
        if (close < .7) gl_FragDepth = clip.z / clip.w * .5 + .5;
    } else {
        vec3 X = P - C;
        float dist = length(X.xz), in_ = isSky ? 0. : 1. - smoothstep(R - 1., R + 1.5, dist), l = dot(scene, vec3(.30, .55, .15));
        vec3 X2 = turned(vec3(X.x, max(0., P.y - level), X.z));
        /* Whatever was already here, by this light. */
        vec3 stage = scene * (vec3(1.02, .80, .48) + vec3(.55, .36, .10) * (isSky ? 0. : sun(floor(X2 * 8. + .5) / 8.))) + vec3(.09, .050, .012) * (.3 + l);
        float gone = isSky ? within : smoothstep(Params.y * .96, Params.y * 1.1, dist) * within;
        col = stage;
        if (gone > .001) { float s; vec3 h = hall(o, d, t, 4., s); col = mix(stage, h, gone); if (gone > .5) seen = s; }
        k = max(in_, max(within * .6, gone)) * smoothstep(0., .55, open - (isSky ? .35 * max(0., rd.y) : 0.)) * on;
        if (isSky && k > .35 && close < .5) gl_FragDepth = min(depth, .9995);
    }
    if (k < .004) discard;
    if (within > .01) col += shafts(o, d, seen, t, hash21(gl_FragCoord.xy + fract(t) * 61.)) * within;
    /* Click. */
    col *= mix(1., .004, Hall.z * max(within, ground ? 1. : 0.));
    col = mix(scene, col, k);
    col += (vec3(1.3, .85, .25) * 1.5 * seam + vec3(1., .95, .8) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(t) * 37.) - .5) / 255.;
    fragColor = vec4(finite(col), 1.);
}
