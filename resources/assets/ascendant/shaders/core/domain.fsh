#version 150
#moj_import <ascendant:common.glsl>

/* Domain Expansion: Infinite Void.
   Drawn after opaque terrain and before entities, writing depth, so everything alive is seen against the void. */
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;  /* camera-relative centre, current radius */
uniform vec4 Params;  /* time, full radius, open 0..1, close 0..1 */
uniform vec4 Clash;   /* border with a rival domain: normal toward it, offset; offset > 1e3 when there is none */
uniform vec4 Hole;    /* unit direction to the singularity, seconds since opening */

in vec2 texCoord;
out vec4 fragColor;

float stars(vec3 d, float scale, float density) {
    vec3 p = d * scale, i = floor(p), f = fract(p) - .5;
    float h = hash31(i);
    if (h > density) return 0.;
    vec3 o = (hash33(i + 7.) - .5) * .6;
    float r = length(f - o);
    return smoothstep(.16, 0., r) * (.35 + .65 * hash31(i + 3.)) * (.75 + .25 * sin(Params.x * 3. + h * 900.));
}

vec3 nebula(vec3 d) {
    vec3 q = d * 1.7 + vec3(0., 0., Params.x * .012);
    float warp = fbm(q * 1.3 + 4., 3);
    float a = fbm(q * 1.6 + warp * 1.9, 4);
    float b = fbm(q * 2.6 - warp * 1.4 + 11., 4);
    float band = exp(-pow(dot(d, normalize(vec3(.35, .82, -.25))) * 1.9 + (warp - .5) * 1.3, 2.));
    vec3 c = vec3(.055, .10, .42) * pow(a, 2.2) * 2.4;
    c += vec3(.36, .10, .62) * pow(b, 3.) * 3.2 * band;
    c += vec3(.20, .66, 1.) * pow(a * b * 2.4, 3.) * 1.5 * band;
    c += vec3(1., .62, .86) * pow(ridge(q * 2.1 + warp, 3), 7.) * 1.5 * band;
    return c;
}

vec3 sky(vec3 d) {
    vec3 c = nebula(d);
    c += vec3(.85, .93, 1.) * (stars(d, 46., .10) * 1.1 + stars(d, 95., .10) * .6 + pow(stars(d, 18., .035), 1.5) * 2.6);
    return c + vec3(.004, .006, .018);
}

/* Schwarzschild-flavoured light bending past a thin accretion disc. */
vec3 voidLight(vec3 ro, vec3 rd, int steps) {
    vec3 H = Hole.xyz * 21.;
    vec3 p = ro - H, v = rd;
    float tc = -dot(p, v);
    float b = length(p + v * tc);
    if (tc < 0. || b > 13.) return sky(rd);
    p += v * max(0., tc - 14.);
    vec3 n = normalize(cross(Hole.xyz, vec3(0., 1., 0.)));
    vec3 up = normalize(cross(n, Hole.xyz));
    /* Disc seen almost edge-on, rolled for drama. */
    vec3 dn = normalize(up * .975 - Hole.xyz * .20 + n * .26);
    vec3 dx = normalize(cross(dn, vec3(.3, .1, .9))), dy = cross(dn, dx);
    vec3 h = cross(p, v);
    float h2 = dot(h, h);
    vec3 acc = vec3(0.);
    float through = 1., side = dot(p, dn);
    const float RS = 1.55;
    bool fell = false;
    for (int i = 0; i < steps; i++) {
        float r = length(p);
        if (r < RS) { fell = true; break; }
        if (r > 15. && dot(p, v) > 0.) break;
        float dt = clamp((r - RS * .7) * .20, .06, 1.1) * (steps > 60 ? 1. : 1.6);
        v = normalize(v - 1.5 * RS * h2 * p / pow(r, 5.) * dt);
        vec3 np = p + v * dt;
        float ns = dot(np, dn);
        if (ns * side < 0.) {
            vec3 x = mix(p, np, side / (side - ns));
            float dr = length(x);
            if (dr > RS * 1.75 && dr < 9.5) {
                float a = atan(dot(x, dy), dot(x, dx));
                float spin = a - Params.x * 5.2 / pow(dr, 1.5) * 1.6;
                vec2 cs = vec2(cos(spin), sin(spin));
                float gas = fbm(vec3(cs * dr * .55, dr * 2.6), 4);
                float rings = .55 + .45 * noise3(vec3(dr * 7., cs * .6));
                float fall = smoothstep(9.5, 4.2, dr) * smoothstep(RS * 1.75, RS * 2.05, dr);
                /* Approaching side beams brighter. */
                float beam = 1. + .75 * dot(normalize(cross(dn, x)), normalize(-rd));
                float e = fall * (gas * gas * 3.4 * rings + .12) * beam * beam;
                vec3 tint = mix(vec3(.38, .22, 1.), mix(vec3(.55, .84, 1.), vec3(1., .97, .95), smoothstep(5., 2.9, dr)), smoothstep(9., 4.6, dr));
                acc += through * tint * e * (2.2 + 4.5 * smoothstep(5., 2.6, dr));
                through *= 1. - clamp(e * .75, 0., .92);
            }
        }
        side = ns;
        p = np;
    }
    if (!fell) acc += through * sky(v);
    /* Halo */
    acc += vec3(.30, .50, 1.) * exp(-max(0., b - 2.4) * .55) * .16;
    return acc;
}

/* Thoughts arriving: thin streaks racing out of the singularity. */
float streaks(vec3 d, float amount) {
    vec3 n = normalize(cross(Hole.xyz, vec3(0., 1., 0.))), u = cross(n, Hole.xyz);
    float a = atan(dot(d, u), dot(d, n)), r = acos(clamp(dot(d, Hole.xyz), -1., 1.));
    float cell = floor(a * 70.), h = hash11(cell * 1.37 + 5.);
    float line = smoothstep(.5, .1, abs(fract(a * 70.) - .5));
    float run = fract(h * 7. - Hole.w * (.5 + h) * .9 + r * .32);
    return line * step(1. - amount, hash11(cell * 2.9)) * pow(run, 9.) * smoothstep(.22, .7, r);
}

float side(vec3 q) { return dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + Params.x * .8, 3) - .5) * 5.; }

/* Which side of the front line a point is on, and the light along it. */
float border(vec3 q) {
    if (Clash.w > 1.0e3) return 0.;
    float s = side(q);
    if (s > 0.) discard;
    return exp(s * .9);
}

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }
float depthOf(vec3 p) { vec4 c = ViewProj * vec4(p, 1.); return clamp(c.z / c.w * .5 + .5, 0., 1.); }
vec3 tone(vec3 c) { c = c * 1.25; return pow(clamp(c * (2.51 * c + .03) / (c * (2.43 * c + .59) + .14), 0., 1.), vec3(.86)); }

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth);
    vec3 rd = normalize(unproject(ndc, 1.) - near);
    vec3 C = Domain.xyz;
    float R = Domain.w, full = Params.y, open = Params.z, close = Params.w;
    bool isSky = depth >= .999999;
    float scene = isSky ? 1.0e5 : length(P);
    float tc = dot(C, rd), h2 = R * R - (dot(C, C) - tc * tc);
    bool inside = dot(C, C) < R * R;

    float t0 = h2 > 0. ? tc - sqrt(h2) : -1.;
    /* A rival has cut the near half away: look in through the open face. */
    if (!inside && t0 > 0. && Clash.w < 1.0e3 && side(rd * t0) > 0.) {
        float face = Clash.w / dot(rd, Clash.xyz);
        if (dot(rd, Clash.xyz) > 0. || face < t0 || length(rd * face - C) > R || scene < face) discard;
        inside = true;
    }
    if (!inside) {
        /* From outside: a black pearl with the sky's reflection sliding over it. */
        if (t0 < 0. || scene < t0) discard;
        vec3 q = rd * t0, n = (q - C) / R;
        float line = border(q);
        float fres = pow(1. - max(0., dot(-rd, n)), 3.);
        float swirl = ridge(n * 2.3 + vec3(0., Params.x * .12, 0.), 3);
        vec3 c = vec3(.004, .004, .012) + nebula(reflect(rd, n)) * .22;
        c += vec3(.36, .46, 1.) * fres * (.35 + swirl * .8) + vec3(.9, .95, 1.) * pow(fres, 6.) * 1.1;
        c += vec3(.55, .75, 1.) * exp(-max(0., scene - t0) * 2.2) * 1.1;   /* contact line with the ground */
        c += vec3(.8, .9, 1.) * (1. - open) * .7;
        c += vec3(.5, .8, 1.) * line;
        fragColor = vec4(tone(c), 1.);
        gl_FragDepth = depthOf(q);
        return;
    }

    float t1 = tc + sqrt(max(0., h2));
    float line = border(isSky || scene > 90. ? rd * 90. : P);
    /* While opening, the void washes outward over the terrain and swallows the sky last. */
    float rough = fbm(rd * 5. + 3., 3);
    float reachSky = open * 1.35 - (.35 + .55 * max(0., rd.y) + (rough - .5) * .5);
    bool converted = isSky || scene > t1 ? (open >= .999 && close <= 0.) || reachSky > close * 1.6 : true;
    float front = isSky || scene > t1 ? abs(reachSky - close * 1.6) * 6. : max(0., (R - length(P - C)) * 1.4);
    float rim = (open < .999 || close > 0.) ? exp(-front * 1.6) : 0.;
    if (!converted) {
        if (rim < .02) discard;
        fragColor = vec4(vec3(.75, .88, 1.) , 1.);
        if (rim < .55) discard;
        gl_FragDepth = depth;
        return;
    }

    vec3 ro = -C * .035;               /* a hint of parallax as you walk */
    vec3 col;
    float outDepth;
    float early = exp(-Hole.w * .55);
    if (scene < t1) {
        vec3 X = P - C;
        vec3 g = cross(dFdx(P), dFdy(P));
        vec3 N = abs(g.x) > abs(g.y) && abs(g.x) > abs(g.z) ? vec3(1, 0, 0) : abs(g.y) > abs(g.z) ? vec3(0, 1, 0) : vec3(0, 0, 1);
        if (dot(N, rd) > 0.) N = -N;
        /* Only ground near the caster's level becomes water. Trees, walls and hills are dissolved into the void itself. */
        bool top = N.y > .5 && abs(X.y + .5) < 2.6;
        float dist = length(X.xz);
        vec3 M = N;
        float wave = 0.;
        if (top) {
            /* Black water. Rings leave the caster forever. */
            float ph = dist * 1.9 - Params.x * 2.4;
            wave = pow(.5 + .5 * sin(ph), 14.) * exp(-dist * .10);
            vec2 grad = X.xz / max(dist, .01) * cos(ph) * .035 * exp(-dist * .08);
            grad += (vec2(noise3(vec3(X.xz * 1.3, Params.x * .5)), noise3(vec3(X.xz * 1.3 + 40., Params.x * .5))) - .5) * .05;
            M = normalize(vec3(grad.x, 1., grad.y));
        }
        vec3 rr = reflect(rd, M);
        rr.y = top ? abs(rr.y) + .015 : rr.y;
        float fres = mix(.16, 1., pow(1. - max(0., dot(-rd, M)), 4.));
        vec3 refl = top ? voidLight(ro, normalize(rr), 44) : nebula(rr) * .5;
        col = refl * fres * (top ? .85 : .5) + vec3(.003, .004, .012);
        col += vec3(.35, .62, 1.) * wave * .55;
        if (!top) col = voidLight(ro, rd, 96) + vec3(.10, .18, .42) * pow(1. - max(0., dot(-rd, N)), 4.) * .16 * smoothstep(9., 2., scene);
        /* Distance dissolves ground into sky, so the floor has no edge. */
        float melt = smoothstep(.34, .86, length(X) / full);
        if (melt > .001 && open >= .999) col = mix(col, voidLight(ro, rd, 96), melt);
        outDepth = depth;
    } else {
        col = voidLight(ro, rd, 96);
        outDepth = depthOf(rd * t1);
    }
    col += vec3(.8, .92, 1.) * streaks(rd, .10 + .75 * early) * (.35 + 2.2 * early);
    col += vec3(.7, .86, 1.) * rim * 1.6;
    col += vec3(.85, .93, 1.) * exp(-Hole.w * 2.6) * .55;
    col += vec3(.45, .75, 1.) * line * .9 + vec3(1.) * pow(line, 8.);
    col = tone(col);
    /* Banding is very visible in near-black gradients. */
    col += (hash21(gl_FragCoord.xy + fract(Params.x) * 37.) - .5) / 255.;
    fragColor = vec4(col, 1.);
    gl_FragDepth = outDepth;
}
