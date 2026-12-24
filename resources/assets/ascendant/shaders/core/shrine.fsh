#version 150
#moj_import <ascendant:common.glsl>

/* Domain Expansion: Malevolent Shrine. There is no barrier and no other place: this paints straight onto the world that is there. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Altar;   /* camera-relative foot of the shrine, how far the fire has got (0 not lit) */
uniform vec4 Clash;   /* the border with a rival domain: normal toward it, offset; offset > 1e3 when there is none */

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }

/* Ink and old blood. */
vec3 sky(vec3 d) {
    float up = clamp(d.y, -.15, 1.), t = Params.x * .018;
    vec3 q = vec3(d.xz / (.32 + abs(up)) * .55, t * 3.);
    float a = fbm(q + vec3(t, 0., 0.), 4), b = fbm(q * 2.2 + a * 2.4, 4);
    float ink = smoothstep(.34, .70, a * .6 + b * .5);
    vec3 c = mix(vec3(.46, .030, .034), vec3(.050, .004, .012), smoothstep(-.02, .62, up));
    c = mix(c, vec3(.010, .001, .004), ink * .92);
    return c + vec3(.95, .16, .10) * pow(ridge(q * 1.3 + b, 3), 9.) * (1. - ink) * .8;
}

/* Whole planes of the world parting for an instant: every surface one passes through shows the line. */
float cuts(vec3 X, out float shade_) {
    float light = 0.;
    shade_ = 0.;
    for (int i = 0; i < 7; i++) {
        float f = float(i), beat = Params.x * (1.5 + .23 * f) + f * .31, id = floor(beat), k = fract(beat);
        vec3 h = hash33(vec3(id, f, 3.)), g = hash33(vec3(id, f, 11.));
        vec3 n = normalize(vec3(h.x - .5, (h.y - .5) * .8, h.z - .5)), along = normalize(cross(n, vec3(.3, 1., .2)));
        vec3 at = (g - .5) * vec3(1.5, .25, 1.5) * Domain.w;
        float d = abs(dot(X - at, n)), s = dot(X - at, along) / (6. + 9. * g.y);
        float sweep = smoothstep(-1., 1., s) , run = smoothstep(sweep - .02, sweep + .05, k * 4.) * (1. - abs(clamp(s, -1., 1.)));
        float fade = run * exp(-k * 5.5) * step(abs(s), 1.);
        light += smoothstep(.055, .010, d) * fade * 2.2 + exp(-d * 5.) * fade * .16;
        shade_ += smoothstep(.14, .05, d) * run * (1. - k) * .7;
    }
    return light;
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), C = Domain.xyz;
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float R = Domain.w, open = Params.z, close = Params.w;
    /* Clouds sit far overhead and are part of the sky that gets replaced. */
    bool isSky = depth >= .999999 || P.y - C.y > 45. && length(P) > 60.;
    vec3 X = P - C;
    float flat_ = length(X.xz), dist = isSky ? 1.0e5 : length(X * vec3(1., .72, 1.));
    float edgeN = (fbm(vec3(X.xz * .22, Params.x * .12), 3) - .5) * 7.;
    /* Standing in it, the sky belongs to it too. */
    float within = smoothstep(R + 1., R - 6., length(C * vec3(1., .5, 1.)));
    float k = isSky ? within * smoothstep(-.2, .9, open * 1.5 - .6 * max(0., rd.y)) : 1. - smoothstep(R - 5., R, dist + edgeN);
    /* Beyond its reach the land still lies under its sky. */
    if (!isSky) k = max(k, within * .55 * (1. - close));
    float rim = isSky ? 0. : exp(-pow((dist + edgeN - R + 1.5) * .55, 2.));

    float seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || length(P) > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + Params.x * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    if (k < .004 && rim < .01) discard;
    /* Clouds are drawn after this, and would float in front of a sky that is no longer there. */
    gl_FragDepth = isSky && k > .35 && close < .5 ? min(depth, .9995) : depth;

    float l = dot(scene, vec3(.30, .55, .15));
    vec3 col;
    if (isSky) col = sky(rd);
    else {
        /* Drained to black and red; whatever was already warm keeps a little of itself. */
        float warm = clamp((scene.r - scene.b) * 1.6, 0., 1.);
        col = mix(vec3(.012, .002, .006), vec3(.80, .185, .150), smoothstep(.0, .95, l * 1.15));
        col = mix(col, scene * vec3(1., .42, .36), .26 + .22 * warm);
        vec3 g = cross(dFdx(P), dFdy(P));
        bool top = abs(g.y) > max(abs(g.x), abs(g.z)) * 1.2;
        float pond = length((P - Altar.xyz).xz) + (fbm(vec3(P.xz - C.xz, 0.) * .35, 3) - .5) * 7.;
        float wet = top && abs(X.y) < 1.3 ? smoothstep(17., 14.5, min(pond, flat_ * 1.5 + 4.)) * smoothstep(0., .6, open) : 0.;
        if (wet > .01) {
            /* Standing blood, ringed by whatever drips into it. */
            vec2 w = X.xz;
            vec2 grad = (vec2(noise3(vec3(w * 1.1, Params.x * .4)), noise3(vec3(w * 1.1 + 31., Params.x * .4))) - .5) * .07;
            for (int i = 0; i < 3; i++) {
                float b = Params.x * .7 + float(i) * .33, id = floor(b), t = fract(b);
                vec2 c = (hash33(vec3(id, float(i), 5.)).xz - .5) * 18. + (Altar.xz - C.xz) * .6;
                float r = length(w - c);
                grad += (w - c) / max(r, .05) * sin((r - t * 6.) * 5.) * exp(-pow((r - t * 6.) * 1.3, 2.)) * (1. - t) * .10;
            }
            vec3 n = normalize(vec3(grad.x, 1., grad.y)), rr = reflect(rd, n);
            rr.y = abs(rr.y) + .01;
            float fres = mix(.10, 1., pow(1. - max(0., dot(-rd, n)), 4.));
            vec3 blood = vec3(.105, .004, .008) + sky(rr) * (fres * 1.5 + .25) + vec3(1., .55, .5) * pow(max(0., dot(rr, normalize(vec3(.3, .5, .2)))), 60.) * .5;
            col = mix(col, blood, wet * .93);
        }
        float dark, bright = Altar.w > 0. ? 0. : cuts(X, dark);
        if (Altar.w > 0.) dark = 0.;
        float on = smoothstep(.5, 1., open) * (1. - close) * step(dist, R);
        col *= 1. - clamp(dark, 0., .85) * on;
        col += (vec3(1., .90, .86) * bright + vec3(1., .10, .08) * bright * .5) * on;
        /* Lit: the dust of everything it has cut goes up, from the middle out. */
        if (Altar.w > 0.) {
            float front = Altar.w * (R + 8.), reach = smoothstep(front + 1., front - 5., flat_), lead = exp(-pow((flat_ - front) * .35, 2.));
            vec3 q = vec3(X.x, X.y - Params.x * 5.5, X.z) * .42;
            float f = fbm(q, 4), f2 = fbm(q * 2.7 + 4., 3), h = clamp(f * 1.5 - .28 + (f2 - .5) * .5, 0., 1.);
            vec3 fire = mix(vec3(.42, .03, .0), vec3(1., .42, .06), smoothstep(.18, .52, h));
            fire = mix(fire, vec3(1., .90, .55), smoothstep(.55, .85, h));
            col = mix(col, fire, reach * smoothstep(.05, .32, h) * .92) + vec3(1., .72, .36) * lead * 1.3;
            col = mix(col, col * vec3(.24, .10, .07), smoothstep(.75, 1., Altar.w * .6) * (1. - h) * reach);
        }
    }
    if (isSky && Altar.w > 0.) col += vec3(1., .30, .05) * exp(-max(0., rd.y) * 3.2) * smoothstep(0., .4, Altar.w) * (.5 + .5 * fbm(vec3(rd.xz * 4., Params.x * 1.5), 3));
    col = mix(scene, col, k * (1. - close * close));
    col += vec3(1., .10, .07) * rim * (.35 + 1.3 * (1. - open)) * (1. - close);
    col += (vec3(1., .20, .16) * seam * .9 + vec3(1., .85, .8) * pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(Params.x) * 37.) - .5) / 255.;
    fragColor = vec4(col, 1.);
}
