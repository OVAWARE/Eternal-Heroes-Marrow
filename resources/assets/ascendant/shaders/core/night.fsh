#version 150
#moj_import <ascendant:common.glsl>

/* Domain Expansion: Moonless Night. The world stays where it is and its shadow comes up over it. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Moon;    /* where there ought to be a moon, how hard the ground was last hit */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

const vec3 JADE = vec3(.16, .92, .62);

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }

vec3 sky(vec3 d) {
    float up = clamp(d.y, -.1, 1.), t = Params.x;
    vec3 c = mix(vec3(.018, .068, .058), vec3(.003, .008, .012), smoothstep(-.05, .50, up));
    float bank = fbm(vec3(d.xz / (.35 + abs(up)) * .9, t * .02), 4);
    c = mix(c, vec3(.004, .010, .011), smoothstep(.42, .72, bank));
    /* A few stars, and none of them near it. */
    vec3 g = d * 70., id = floor(g);
    float far = 1. - dot(d, Moon.xyz), s = hash31(id);
    c += vec3(.75, 1., .92) * step(.985, s) * exp(-dot(fract(g) - .5, fract(g) - .5) * 26.) * (.5 + .5 * sin(t * 2. + s * 900.)) * smoothstep(.03, .16, far) * smoothstep(0., .2, up);
    /* The moon has been put out: what is left is the edge of it. */
    float r = sqrt(max(0., far) * 2.) / .185;
    vec3 x = normalize(cross(Moon.xyz, vec3(0., 1., 0.))), y = cross(x, Moon.xyz);
    float an = atan(dot(d, y), dot(d, x)), ray = fbm(vec3(cos(an) * 2.4, sin(an) * 2.4, t * .10 + r * .35), 4);
    c += JADE * smoothstep(.985, 1.03, r) * (exp(-(r - 1.) * 15.) * 2.6 + exp(-(r - 1.) * 2.6) * pow(ray, 1.6) * 1.5 + exp(-r * .8) * .10);
    c += vec3(.8, 1., .95) * exp(-pow((r - 1.015) * 42., 2.)) * (.7 + .8 * smoothstep(-.4, 1., sin(an - .6)));
    return mix(c, vec3(.001, .002, .003), smoothstep(1.0, .975, r));
}

/* Things looking up out of it, a pair at a time. */
float eyes(vec2 w, float t) {
    float sum = 0.;
    for (int i = 0; i < 2; i++) {
        vec2 g = w / (i == 0 ? 4.2 : 6.7) + float(i) * 7.3, id = floor(g);
        vec3 h = hash33(vec3(id, 3. + float(i)));
        if (h.x > .46) continue;
        vec2 p = rot2(h.y * TAU) * (fract(g) - .5 - (h.yz - .5) * .4) * (i == 0 ? 4.2 : 6.7) / (.55 + .6 * h.z + float(i) * .5);
        float open = smoothstep(.1, .3, sin(t * (.5 + h.z * .5) + h.y * 40.)) * smoothstep(.03, .10, abs(fract(t * .21 + h.x * 9.) - .5));
        p = vec2(abs(p.x) - .42, p.y / max(open, .04));
        p = rot2(.42) * p;
        sum += smoothstep(1., .55, length(vec2(p.x, p.y * (2. + 2.4 * p.x)) / .30)) * step(.05, open) + .12 * exp(-length(p) * 2.6) * open;
    }
    return sum;
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz;
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float R = Domain.w, open = Params.z, close = Params.w, t = Params.x, on = 1. - close * close;
    bool isSky = depth >= .999999 || P.y - C.y > 45. && length(P) > 60.;
    float within = smoothstep(R + 1., R - 6., length(C * vec3(1., .5, 1.)));
    float seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || length(P) > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + t * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }

    /* The top of the flood. Anything under it is simply not there any more. */
    float level = C.y + .13 * smoothstep(0., .5, open) - .5 * close, far = isSky ? 1.0e5 : length(P), hit = rd.y < -1.0e-4 ? level / rd.y : -1.;
    vec3 W = rd * hit;
    vec2 w = W.xz - C.xz;
    float out_ = length(w) + (fbm(vec3(w * .24, t * .10), 3) - .5) * 6. + (noise3(vec3(w * 1.3, t * .3)) - .5) * .8, edge = R - 1.5 - out_;
    bool wet = hit > 0. && hit < far + .02 && edge > 0.;
    vec3 col;
    float k;
    gl_FragDepth = depth;
    if (wet) {
        /* Slow swell, and a crawl of light along the creases. */
        vec2 e = vec2(.12, 0.);
        float f = fbm(vec3(w * .55, t * .22), 3), fx = fbm(vec3((w + e.xy) * .55, t * .22), 3), fy = fbm(vec3((w + e.yx) * .55, t * .22), 3);
        vec3 n = normalize(vec3((f - fx) * 2.2, 1., (f - fy) * 2.2)), rr = reflect(rd, n);
        rr.y = abs(rr.y) + .01;
        float fres = mix(.05, 1., pow(1. - max(0., dot(-rd, n)), 4.));
        col = vec3(.004, .009, .009) + sky(rr) * (fres * 1.25 + .10);
        float vein = pow(ridge(vec3(w * .42 + f * 1.4, t * .09), 3), 7.);
        col += JADE * vein * .55 * smoothstep(40., 8., hit);
        col += vec3(.45, 1.35, .98) * eyes(w, t) * smoothstep(.6, 1., open) * smoothstep(1.5, 5., edge) * 1.2;
        col += JADE * (exp(-pow((edge - .10) * 5., 2.)) * 1.1 + exp(-edge * 1.1) * .16);
        /* A blow goes through it as a ring. */
        k = on;
        vec4 clip = ViewProj * vec4(W, 1.);
        gl_FragDepth = close < .7 ? clip.z / clip.w * .5 + .5 : depth;
        if (k < .5) gl_FragDepth = depth;
    } else if (isSky) {
        col = sky(rd);
        k = within * smoothstep(-.2, .9, open * 1.5 - .6 * max(0., rd.y)) * on;
        if (k > .35 && close < .5) gl_FragDepth = min(depth, .9995);
    } else {
        vec3 X = P - C;
        float d = length(X.xz) + (fbm(vec3(X.xz * .22, t * .1), 3) - .5) * 7., in_ = 1. - smoothstep(R - 4., R + 1., d), l = dot(scene, vec3(.30, .55, .15));
        /* Lit from underneath, by not very much. */
        vec3 night = mix(vec3(.004, .010, .012), vec3(.19, .31, .30), smoothstep(0., 1., l)) + scene * .10;
        float tall = P.y - level;
        night += JADE * exp(-max(0., tall) * .8) * .10 * in_;
        /* It climbs whatever it touches. */
        float climb = fbm(vec3(X.x * 1.3, X.y * .35 - t * .12, X.z * 1.3), 3) * 2.6 - .55, ink = smoothstep(.12, -.08, tall - climb) * in_;
        night = mix(night, vec3(.005, .011, .011), ink * .96) + JADE * exp(-pow((tall - climb) * 9., 2.)) * .35 * in_;
        /* Beyond the edge of it there is nothing to see from in here. */
        float gone = smoothstep(R * 1.3, R * 3., far) * within;
        col = mix(night, sky(normalize(vec3(rd.x, abs(rd.y) + .01, rd.z))), gone);
        k = max(in_, max(within * .72, gone)) * smoothstep(0., .5, open) * on;
    }
    if (k < .004) discard;
    col = mix(scene, col, k);
    col += (JADE * seam * .9 + vec3(.8, 1., .95) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(t) * 37.) - .5) / 255.;
    fragColor = vec4(col, 1.);
}
