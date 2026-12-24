#version 150
#moj_import <ascendant:common.glsl>

/* The Last Hour. The ground is a sundial. A blade of shadow goes round it from the middle, and where it has been there is only moonlight, and marks. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Hour;    /* angle it started from, how much of the way round 0..1 */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }

/* A put-out sun straight up, with twelve marks round it, and what light still gets past. */
vec3 sky(vec3 d, float swept) {
    float t = Params.x, up = max(d.y, 0.);
    float bank = fbm(vec3(d.xz / (.30 + up) * 1.2, t * .04), 4);
    vec3 c = mix(vec3(.17, .10, .20), vec3(.020, .018, .045), smoothstep(0., .5, up + (bank - .5) * .5));
    vec2 q = d.xz / max(.05, d.y + .15);
    float l = length(q), a = atan(q.y, q.x), R = .34;
    if (d.y > 0.) {
        float ray = ridge(vec3(cos(a) * 3., sin(a) * 3., l - t * .1), 3);
        c += (vec3(1., .62, .50) * exp(-abs(l - R) * 38.) * 1.5 + vec3(.80, .42, .62) * pow(ray, 3.) * exp(-max(0., l - R) * 4.) * .9) * step(R - .01, l);
        c *= mix(.03, 1., smoothstep(R - .012, R, l));
        float h = mod(a - Hour.x, TAU) / TAU * 12., tick_ = abs(fract(h + .5) - .5) * TAU / 12. * l;
        c += vec3(1., .80, .70) * step(tick_, .011) * step(abs(l - .52), .035) * (floor(h + .5) / 12. <= swept ? .25 : 1.4);
    }
    return c;
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r, t = Params.x, R = max(.01, Domain.w), swept = Hour.y, on = 1. - Params.w * Params.w;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz, scene = texture(SceneSampler, texCoord).rgb;
    bool isSky = depth >= .999999;
    float far = isSky ? 1.0e5 : length(P), within = smoothstep(R + .5, R - 2.5, length(C.xz)), seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || far > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + t * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    gl_FragDepth = depth;
    vec3 col = scene, X = P - C;
    float cover = within * smoothstep(0., .2, Params.z) * on;
    if (isSky) {
        col = mix(scene, sky(rd, swept), cover);
        /* No clouds up there either. */
        if (cover > .4) { vec4 q = ViewProj * vec4(rd * 90., 1.); gl_FragDepth = q.z / q.w * .5 + .5; }
    } else {
        /* Everything lines up with the blocks: eight texels to one of them. */
        vec2 cell = (floor(X.xz * 8.) + .5) / 8.;
        float d = length(cell), l = dot(scene, vec3(.30, .55, .15));
        if (d < R && abs(X.y) < Params.y * .8) {
            float turn = mod(atan(cell.y, cell.x) - Hour.x, TAU) / TAU, h = turn * 12.;
            bool dark = turn <= swept;
            /* Not gone over yet: the last of the evening, low and red. Gone over: moonlight. */
            vec3 dusk = mix(scene * vec3(1., .70, .58), vec3(1.05, .50, .36) * (l * 1.05 + .02), .62) * .92, moon = vec3(.46, .44, .78) * (smoothstep(.02, .85, l) * .80 + .012) * (.45 + .9 * exp(-d * .07));
            /* Dark creeps after the hand rather than stopping dead behind it. */
            float behind = (swept - turn) * TAU * d, ink = dark ? exp(-max(0., behind) * .16) * step(swept, .999) : 0.;
            vec3 g = dark ? mix(moon, vec3(.006, .004, .014), ink * .93) : dusk;
            /* Carved into the floor: two rings, twelve long marks, sixty short ones. */
            float flat_ = smoothstep(2.6, .4, abs(X.y));
            float arc = abs(fract(h + .5) - .5) * TAU / 12. * d, small = abs(fract(turn * 60. + .5) - .5) * TAU / 60. * d;
            float carved = step(abs(d - R * .93), .14) + step(abs(d - R * .70), .08) + step(arc, .20) * step(R * .73, d) * step(d, R * .90) + step(small, .07) * step(R * .84, d) * step(d, R * .90);
            float passed = step(floor(h + .5) / 12., swept + .001);
            g += mix(vec3(1., .46, .30) * 1.5, vec3(.36, .33, .72) * .8, dark ? 1. : 0.) * min(1., carved) * flat_ * (.75 + .25 * hash21(cell * 8.));
            g += vec3(1., .82, .72) * step(arc, .20) * step(R * .73, d) * step(d, R * .90) * flat_ * passed * .35;
            /* The edge of the hand itself: a hair of light, where the day is being cut off. */
            if (swept < .999) g += vec3(1., .74, .60) * exp(-abs(behind) * 3.2) * 2.2 * smoothstep(.4, 2., d);
            col = mix(scene, g, on * smoothstep(0., .12, Params.z));
            col = mix(col, sky(vec3(rd.x, abs(rd.y), rd.z), swept), smoothstep(R * 1.2, R * 2.4, far) * cover);
        } else col = mix(scene, l * vec3(.12, .10, .20), cover);
        /* The rim, standing up a little way out of the ground. */
        col += vec3(1., .50, .34) * exp(-abs(d - R) * 2.4) * exp(-abs(X.y) * .8) * on * .8;
    }
    col += (vec3(.8, .45, .5) * seam * .9 + vec3(1.) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(t) * 37.) - .5) / 255.;
    fragColor = vec4(col, 1.);
}
