#version 150
#moj_import <ascendant:common.glsl>

/* Domain Expansion: Coffin of the Iron Mountain. The inside of a volcano: plates of rock on lava, walls that lean in, and a hole a long way up. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Heat;    /* how far into the finale */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

const float FOOT = 38., LEAN = .52, MOUTH = 44.;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }

/* Lava in flat steps, from skin to white-hot. */
vec3 lava(float h) { return h > .80 ? vec3(1.75, 1.25, .42) : h > .62 ? vec3(1.45, .70, .12) : h > .44 ? vec3(1.10, .36, .04) : h > .28 ? vec3(.66, .13, .015) : vec3(.26, .042, .012); }

vec2 plates(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    float a = 9., b = 9., id = 0.;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = vec2(x, y), o = g + .12 + .76 * vec2(hash21(i + g), hash21(i + g + 37.)) - f;
        float d = dot(o, o);
        if (d < a) { b = a; a = d; id = hash21(i + g + 11.); } else if (d < b) b = d;
    }
    return vec2(sqrt(b) - sqrt(a), id);
}

vec3 floorAt(vec2 w, float dist, out float wet) {
    float t = Params.x, fine = 1. - smoothstep(20., 60., dist);
    vec2 s = mix(w, (floor(w * 8.) + .5) / 8., step(.02, fine));
    float r = length(s), grain = .82 + .36 * hash21(floor(w * 8.)) * fine;
    vec2 g = plates(s / 3.6 + 20.);
    /* An island in the middle, and less and less to stand on further out. */
    float gap = .07 + .30 * smoothstep(7., 22., r) * noise3(vec3(s * .10, 3.)) * 1.5 + .06 * Heat.x * (.5 + .5 * sin(t * 9.));
    float flow = noise3(vec3(s * .42 + vec2(t * .22, -t * .15), t * .16)) * .62 + noise3(vec3(s * 1.5 - t * .3, t * .4)) * .38;
    wet = step(g.x, gap);
    if (wet > .5) {
        vec3 c = lava(clamp(flow * 1.15 + .02 + .30 * Heat.x - .30 * step(gap - .035, g.x), 0., 1.));
        /* Bubbles. */
        vec2 cell = floor(s / 1.5), b = (fract(s / 1.5) - .5) * 1.5;
        float life = fract(t * .55 + hash21(cell) * 9.), size = .42 * life;
        if (hash21(cell + floor(t * .55 + hash21(cell) * 9.)) > .80) c = mix(c, vec3(1.9, 1.5, .6), step(abs(length(b) - size), .07) * step(life, .9));
        return c;
    }
    vec3 rock = mix(vec3(.072, .054, .050), vec3(.140, .108, .098), g.y) * grain;
    if (g.x < gap + .05) return vec3(.42, .075, .012) + rock;
    float crack = ridge(vec3(s * .55, 7.), 2);
    if (crack > .665) return lava(.34 + .2 * flow + .2 * Heat.x) * .8;
    return rock + vec3(.12, .028, .006) * exp(-(g.x - gap) * 9.);
}

/* Walls and sky for a direction. */
vec3 inside(vec3 d) {
    vec3 C = Domain.xyz;
    float t = Params.x;
    /* The wall is a cone that closes upward: radius FOOT - LEAN * y. */
    float a = LEAN * LEAN, b0 = FOOT + LEAN * C.y, A = dot(d.xz, d.xz) - a * d.y * d.y, B = -dot(d.xz, C.xz) + LEAN * d.y * b0, K = dot(C.xz, C.xz) - b0 * b0;
    float disc = sqrt(max(0., B * B - A * K)), s0 = abs(A) < 1.0e-4 ? -K / (2. * B) : (-B + disc) / A, s1 = abs(A) < 1.0e-4 ? s0 : (-B - disc) / A;
    float s = min(s0 > 0. ? s0 : 1.0e6, s1 > 0. ? s1 : 1.0e6), y = d.y * s - C.y;
    /* The sky, through the hole. */
    vec2 up = d.xz / max(.05, d.y);
    vec2 u2 = floor(up * 40.) / 40.;
    float smoke = fbm(vec3(u2 * 1.6 + vec2(t * .05, -t * .03), t * .05), 4);
    vec3 sky = mix(vec3(.62, .20, .05), vec3(.10, .035, .028), smoothstep(.34, .62, smoke)) + vec3(1., .55, .16) * pow(max(0., d.y), 18.) * .5;
    if (s > 1.0e5 || y > MOUTH) return sky;
    vec2 q = d.xz * s - C.xz;
    float an = atan(q.y, q.x) / TAU + .5, rad = max(4., FOOT - LEAN * y), u = an * TAU * FOOT;
    vec2 g = floor(vec2(u, y) * 2.) / 2.;
    /* Ledges: each layer a bit further out than the one above it. */
    float layer = floor((g.y + 1.6 * noise3(vec3(cos(an * TAU) * 5., sin(an * TAU) * 5., 1.))) / 3.2), shelf = fract((g.y + 1.6 * noise3(vec3(cos(an * TAU) * 5., sin(an * TAU) * 5., 1.))) / 3.2);
    vec3 loop_ = vec3(cos(an * TAU), sin(an * TAU), 0.) * 9.;
    float n = fbm(loop_ + vec3(0., 0., g.y * .28), 3), chip = hash21(vec2(g.x, g.y) + 3.);
    vec3 c = mix(vec3(.060, .042, .040), vec3(.165, .116, .098), n * .75 + .25 * hash11(layer + 2.)) * (.80 + .4 * chip);
    c *= shelf > .80 ? 1.55 : shelf < .14 ? .50 : 1.;
    float vein = ridge(loop_ * .55 + vec3(0., 0., g.y * .16), 2);
    if (vein > .690) c = lava(.36 + .25 * sin(t * 1.4 + g.y * .3)) * .75;
    /* Falls. */
    float N = 9., id = floor(an * N), side = (fract(an * N) - .5) * TAU * FOOT / N, wide = 1.3 + 1.7 * hash11(id + 4.), from = 15. + 22. * hash11(id * 3. + 1.);
    side += (hash11(id + 9.) - .5) * 7.;
    float bend = side + 1.1 * sin(floor(y * 2.) * .11 + id * 2.);
    if (y < from && abs(bend) < wide * (1. + .5 * smoothstep(8., 0., y))) {
        float run = noise3(vec3(floor(bend * 2.) * .9 + id * 7., (floor(y * 2.) / 2. + t * 5.) * .34, id)) * .7 + noise3(vec3(floor(bend * 4.) * .7, (y + t * 8.) * .8, id + 5.)) * .3;
        c = lava(clamp(run * 1.1 + .16 - .22 * step(wide * .72, abs(bend)) + .15 * Heat.x, 0., 1.));
    } else c += vec3(.62, .17, .03) * exp(-max(0., abs(bend) - wide) * .55) * smoothstep(from + 2., from - 3., y) * .42;
    /* Lit from below. */
    c *= mix(1.7, .55, smoothstep(0., 30., y));
    c += vec3(.52, .13, .02) * exp(-max(0., y) * .17) * (.62 + .5 * Heat.x);
    return mix(c, sky, smoothstep(MOUTH * .62, MOUTH, y) * .8);
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz;
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float R = Domain.w, open = Params.z, close = Params.w, t = Params.x, on = 1. - close * close;
    bool isSky = depth >= .999999 || P.y - C.y > 48. && length(P) > 60.;
    float within = smoothstep(R + 1., R - 5., length(C * vec3(1., .5, 1.)));
    float seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || length(P) > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + t * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    float level = C.y + .13 * smoothstep(0., .4, open) - .5 * close, far = isSky ? 1.0e5 : length(P), hit = rd.y < -1.0e-4 ? level / rd.y : -1.;
    vec3 W = rd * hit;
    vec2 w = W.xz - C.xz;
    float edge = R - length(w), k;
    bool ground = hit > 0. && hit < far + .02 && edge > 0.;
    vec3 col;
    gl_FragDepth = depth;
    if (ground) {
        float wet;
        col = floorAt(w, hit, wet);
        /* The front as it spreads: everything molten first. */
        float front = smoothstep(4., 0., edge) * step(open, .98);
        col = mix(col, lava(.55 + .5 * hash21(floor(w * 2.) + floor(t * 12.))), front);
        col = mix(col, vec3(.34, .095, .022), (1. - exp(-hit * .012)) * .7);
        k = on;
        vec4 clip = ViewProj * vec4(W, 1.);
        if (close < .7) gl_FragDepth = clip.z / clip.w * .5 + .5;
    } else {
        vec3 X = P - C;
        float d = length(X.xz), in_ = isSky ? 0. : 1. - smoothstep(R - 1., R + 1.5, d), l = dot(scene, vec3(.30, .55, .15));
        /* Whatever was already here, by this light. */
        vec3 stage = scene * vec3(.92, .54, .36) + vec3(.30, .085, .015) * (.30 + l) * exp(-max(0., P.y - level) * .16);
        float gone = isSky ? within : smoothstep(FOOT * .72, FOOT * .92, d) * within;
        col = gone > .001 ? mix(stage, inside(rd), gone) : stage;
        k = max(in_, max(within * .6, gone)) * smoothstep(0., .55, open - (isSky ? .35 * max(0., rd.y) : 0.)) * on;
        if (isSky && k > .35 && close < .5) gl_FragDepth = min(depth, .9995);
    }
    if (k < .004) discard;
    col = mix(scene, col, k);
    col += (vec3(1.4, .42, .06) * 1.5 * seam + vec3(1., .9, .7) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(t) * 37.) - .5) / 255.;
    fragColor = vec4(finite(col), 1.);
}
