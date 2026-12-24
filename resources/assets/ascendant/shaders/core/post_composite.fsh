#version 150
#moj_import <ascendant:common.glsl>

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D GlowSampler;
uniform sampler2D BloomSampler;

uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec2 ScreenSize;
uniform vec4 Params;   /* time, bloom, radial blur, chromatic aberration */
uniform vec4 Vignette; /* rgb, strength */
uniform vec4 Flash;    /* rgb, strength */
uniform vec4 Grade;    /* saturation, impact frame, shatter, darken */
uniform vec4 Sky;      /* stage backdrop: rgb, strength */
uniform vec4 Still;    /* where time was stopped, camera-relative, and how far that has spread */
uniform vec4 Time;     /* slowed time around the camera, stopped time */
uniform vec4 Split;    /* the picture itself cut in two: line normal, how far apart the halves are, line offset */
uniform vec4 SplitTint; /* light along the edges of it */
uniform vec4 Focus;    /* blur centre (uv), impact hue mix, time running backwards */
/* Refraction sources. DistN: camera-relative centre + radius. DtypN: type, strength, width, spare.
   type 1 = expanding pressure shell, 2 = gravity well, 3 = heat shimmer, 4 = repulsion */
uniform vec4 Dist0; uniform vec4 Dtyp0;
uniform vec4 Dist1; uniform vec4 Dtyp1;
uniform vec4 Dist2; uniform vec4 Dtyp2;
uniform vec4 Dist3; uniform vec4 Dtyp3;
uniform vec4 Dist4; uniform vec4 Dtyp4;
uniform vec4 Dist5; uniform vec4 Dtyp5;

in vec2 texCoord;
out vec4 fragColor;

vec2 project(vec3 p) {
    vec4 c = ViewProj * vec4(p, 1.);
    return c.xy / max(c.w, .001) * .5 + .5;
}

/* Anything nearer than this stands in front of every active source and must not be smeared behind it. */
float guard = 1.0e4;

vec2 refraction(vec3 rd, float scene, vec4 s, vec4 k) {
    int type = int(k.x + .5);
    if (type == 0) return vec2(0.);
    vec3 C = s.xyz;
    float R = s.w, tc = dot(C, rd);
    vec3 off = rd * tc - C;                /* from centre to the closest point on the ray */
    float b = length(off);
    vec3 outward = off / max(b, .001);
    float amp = 0.;
    vec3 dir = outward;
    float at = max(tc, .5);
    if (type == 1) {
        /* Silhouette of the shell, easing out as the wave passes over the camera so it never ends in a hard plane... */
        float rim = exp(-pow((b - R) / k.z, 2.)) * smoothstep(0., R * .45 + 1.5, tc) * smoothstep(-.2, .6, scene - tc + R * .35);
        if (tc - R >= scene) rim = 0.;
        vec3 p = rd * max(tc, 1.5);
        vec2 o = project(p) - project(p + outward * rim * k.y);
        /* ...and where it is currently sweeping across the terrain, thinning out toward the horizon. */
        vec3 P = rd * scene - C;
        float d = length(P);
        float g = exp(-pow((d - R) / (k.z * 1.3), 2.)) * .8 * (1. - smoothstep(60., 160., scene)) * (1. - rim);
        p = rd * scene;
        if (g > .001) o += clamp(project(p) - project(p + P / max(d, .001) * g * k.y), vec2(-.04), vec2(.04));
        return clamp(o, vec2(-.12), vec2(.12));
    } else if (type == 2 || type == 4) {
        if (tc < 0.) return vec2(0.);
        /* Things standing in front of the source must not bend with it. */
        float x = b / R;
        amp = (type == 2 ? -1. : 1.) * exp(-x * x * .55) * min(1., x * 2.2) * smoothstep(tc - R * .6, tc - R * .1, scene);
        if (x < 2.5) guard = min(guard, tc - R * .6);
    } else {
        if (tc < 0. || scene < tc - R) return vec2(0.);
        float x = b / R, t = Params.x;
        float m = exp(-x * x * 2.2);
        vec3 q = off * 4.5 / max(R, .4);
        return (vec2(noise3(q + vec3(0., -t * 5., 0.)), noise3(q + vec3(7., -t * 5., 3.))) - .5) * m * k.y * .05 / max(1., tc * .12);
    }
    /* World-space displacement, projected, so strength falls off naturally with distance. */
    vec3 p = rd * at;
    vec2 o = project(p) - project(p + dir * amp * k.y);
    return clamp(o, vec2(-.25), vec2(.25));
}

vec3 sceneAt(vec2 p) { return texture(SceneSampler, clamp(p, vec2(.001), vec2(.999))).rgb; }

void main() {
    /* Each half slides its own way along the line, and there is nothing in between. */
    vec2 tc = texCoord, wide = vec2(ScreenSize.x / ScreenSize.y, 1.);
    float gap = 0., lip = 0.;
    /* Wound back like a tape: whole rows of it slip sideways, and a thick bar of worse rolls through. */
    float tape = 0.;
    if (Focus.w > .002) {
        float rows = 108., row = floor(tc.y * rows), beat = floor(Params.x * 20.);
        float torn = step(.80, hash21(vec2(floor(row / 7.), beat))), roll = 1. - smoothstep(0., .07, abs(fract(tc.y - Params.x * 1.6) - .5));
        tc.x = clamp(tc.x + (hash21(vec2(row, beat)) - .5) * (torn * .05 + roll * .10) * Focus.w, .001, .999);
        tape = max(torn * .45, roll) * Focus.w;
    }
    if (Split.z > .0004) {
        float s = dot((tc - .5) * wide, Split.xy) - Split.w, side = s < 0. ? -1. : 1.;
        vec2 slide = vec2(-Split.y, Split.x) * side * Split.z + Split.xy * side * Split.z * .45;
        gap = smoothstep(Split.z * .45, Split.z * .45 - .0025, abs(s));
        lip = exp(-max(0., abs(s) - Split.z * .45) * 90.) * smoothstep(0., .02, Split.z);
        tc = clamp(tc - slide / wide, .001, .999);
    }
    vec2 ndc = tc * 2. - 1.;
    float depth = texture(DepthSampler, tc).r;
    vec4 n4 = InvViewProj * vec4(ndc, -1., 1.), f4 = InvViewProj * vec4(ndc, 1., 1.), p4 = InvViewProj * vec4(ndc, depth * 2. - 1., 1.);
    vec3 rd = normalize(f4.xyz / f4.w - n4.xyz / n4.w);
    float scene = depth >= 1. ? 1.0e4 : length(p4.xyz / p4.w);

    vec2 off = refraction(rd, scene, Dist0, Dtyp0) + refraction(rd, scene, Dist1, Dtyp1) + refraction(rd, scene, Dist2, Dtyp2)
             + refraction(rd, scene, Dist3, Dtyp3) + refraction(rd, scene, Dist4, Dtyp4) + refraction(rd, scene, Dist5, Dtyp5);

    /* Nor may a bent ray pick up a nearer silhouette and smear it over the background. */
    if (dot(off, off) > 1.0e-8) {
        vec2 q = clamp(tc + off, vec2(.001), vec2(.999));
        vec4 h4 = InvViewProj * vec4(q * 2. - 1., texture(DepthSampler, q).r * 2. - 1., 1.);
        if (guard < 9.0e3 && length(h4.xyz / h4.w) < guard) off = vec2(0.);
    }

    /* Domain collapse: the image itself breaks like glass. */
    float crack = 0., shardLight = 0.;
    if (Grade.z > .001) {
        vec2 g = (tc - .5) * vec2(ScreenSize.x / ScreenSize.y, 1.) * 5.;
        g *= 1. + .5 * length(g);
        vec2 id = floor(g), best = vec2(0.); float d1 = 9., d2 = 9.;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            vec2 c = id + vec2(x, y);
            vec2 o = c + vec2(hash21(c), hash21(c + 19.7)) - g;
            float d = dot(o, o);
            if (d < d1) { d2 = d1; d1 = d; best = c; } else if (d < d2) d2 = d;
        }
        float h = hash21(best + 4.);
        off += (vec2(hash21(best), hash21(best + 8.)) - .5) * .16 * Grade.z * (.4 + h);
        crack = (1. - smoothstep(0., .07, sqrt(d2) - sqrt(d1))) * Grade.z;
        shardLight = (h - .5) * Grade.z * .5;
    }

    /* Rays bent past the frame have nothing to show; ease off instead of stretching the border. */
    vec2 rim = smoothstep(vec2(0.), vec2(.10), min(tc, 1. - tc));
    off *= rim.x * rim.y;
    vec2 base = tc + off;
    vec2 toFocus = Focus.xy - tc;
    float edge = dot(toFocus, toFocus);
    vec3 col;
    float ca = min(Params.w * (.18 + edge * 1.3) + length(off) * .05, .006);
    vec2 cd = (length(off) > 1.0e-4 ? normalize(off) : -normalize(toFocus + 1.0e-4)) * ca;
    if (Params.z > .001) {
        const int N = 10;
        float j = hash21(gl_FragCoord.xy + fract(Params.x) * 61.);
        vec3 sum = vec3(0.);
        for (int i = 0; i < N; i++) {
            vec2 p = base + toFocus * edge * Params.z * (float(i) + j) / float(N);
            sum += vec3(sceneAt(p + cd).r, sceneAt(p).g, sceneAt(p - cd).b);
        }
        col = sum / float(N);
    } else if (ca > 2.0e-4) {
        col = vec3(sceneAt(base + cd).r, sceneAt(base).g, sceneAt(base - cd).b);
    } else {
        col = sceneAt(base);
    }

    if (Focus.w > .002) {
        float grey = dot(col, vec3(.3, .59, .11)), rows = 108.;
        vec2 cell = floor(texCoord * vec2(rows * wide.x, rows));
        vec3 old = mix(vec3(grey), col, mix(.38, 1.15, smoothstep(.04, .16, col.r - col.g))) * vec3(1.06, .95, .90);
        old *= .90 + .10 * step(.5, fract(texCoord.y * rows));
        old += step(.90, hash21(cell + floor(Params.x * 20.) * 7.)) * tape * vec3(.55, .50, .45);
        col = mix(col, old, Focus.w);
    }

    if (Sky.a > .002) {
        if (depth >= 1.) {
            /* The sky becomes a stage: flat colour, drifting stripes, and slow giant flowers. */
            float t = Params.x, up = rd.y * .5 + .5;
            vec2 s = rd.xz / (1. + max(rd.y, -.4)) * 1.7; /* seamless all the way round */
            vec3 deep = Sky.rgb * vec3(.34, .28, .42), lite = mix(Sky.rgb, vec3(1.), .22);
            vec3 stage = mix(mix(Sky.rgb, vec3(1., .96, .90), .45), deep, smoothstep(.46, .92, up));
            float stripe = smoothstep(.46, .54, abs(fract((s.x + s.y * .8) * 1.25 - t * .05) - .5) * 2. - .02);
            stage = mix(stage, stage * .86 + lite * .06, stripe);
            for (int i = 0; i < 2; i++) {
                float f = float(i);
                vec2 g = rot2(.35 + f * .5) * s * (1.15 + f * .85) + vec2(t * (.035 + f * .02), -t * .025);
                vec2 id = floor(g), q = fract(g) - .5;
                float h = hash21(mod(id, 64.) + f * 31.);
                if (h > .42) {
                    q = rot2(t * (h - .7) * .8 + h * 20.) * q;
                    float size = .20 + h * .16, d = flower(q / size, 5. + step(.7, h), .42);
                    float edge = fwidth(d) + .01;
                    stage = mix(stage, mix(lite, vec3(1.), .20 + .30 * f), (1. - smoothstep(-edge, edge, d)) * (.42 - .12 * f));
                    stage = mix(stage, vec3(1.), (1. - smoothstep(-edge, edge, length(q) / size - .28)) * .5);
                }
            }
            col = mix(col, stage, Sky.a);
        } else {
            /* Distance takes on the colour too, so the land belongs to the same scene. */
            float haze = smoothstep(20., 190., scene) * .55 + .10;
            col = mix(col, mix(col * (.65 + Sky.rgb * .7), Sky.rgb * .85 + .1, smoothstep(60., 200., scene) * .5), Sky.a * haze);
        }
    }
    if (Sky.a < -.002) {
        /* The Roaring: nothing up there but stars, all of them going down the same drain. */
        float night = -Sky.a, t = Params.x;
        /* What is there after bending, not before, or bent sky ends up painted on the trees. The clouds go with the sky. */
        float deep = texture(DepthSampler, base).r;
        vec4 b4 = InvViewProj * vec4(base * 2. - 1., deep * 2. - 1., 1.);
        if (deep >= 1. || rd.y > .10 && length(b4.xyz / b4.w) > 100.) {
            vec2 s = rd.xz / (1. + max(rd.y, -.35));
            float r = length(s) + 1.0e-3, lr = log(r), sky = 0.;
            for (int i = 0; i < 3; i++) {
                float f = float(i), n = 14. + 9. * f;
                vec2 g = vec2(lr * n / TAU * 1.0 + t * (.35 + .25 * f), (atan(s.y, s.x) / TAU + lr * .22 + t * .012 * (f + 1.)) * n);
                vec2 id = floor(g), q = fract(g) - .5;
                id.y = mod(id.y, n);
                float h = hash21(id + f * 17.);
                if (h < .55) continue;
                q += (vec2(hash21(id + 5.), hash21(id + 9.)) - .5) * .5;
                float inside = smoothstep(.5, .35, max(abs(q.x), abs(q.y)));
                /* The lattice leans; the stars on it shouldn't. */
                q.y -= .22 * TAU * q.x;
                q = rot2(h * 20. + t * .6) * q;
                float size = .05 + .13 * h * h, k = length(q) / size, a = atan(q.y, q.x);
                float point = k * (1. + .9 * abs(sin(a * 3.)));
                float fw = fwidth(k) + .02;
                if (fw < 1.5) sky += smoothstep(1. + fw, 1. - fw, point) * inside;
            }
            float arm = powSafe(.5 + .5 * sin(atan(s.y, s.x) * 3. + lr * 5. + t * .8), 5.) * smoothstep(1.4, .1, r);
            vec3 stage = vec3(.010, .004, .018) + vec3(.09, .035, .14) * arm + vec3(.35, .02, .05) * exp(-r * 7.) + vec3(.95, .92, 1.) * sky;
            col = mix(col, stage, night);
        } else {
            float l = dot(col, vec3(.299, .587, .114)), red = clamp((col.r - max(col.g, col.b)) * 2., 0., 1.);
            vec3 dim = mix(vec3(l) * vec3(.52, .46, .66), col * .8, red) * (.75 + .5 * l);
            col = mix(col, dim * mix(1., .25, smoothstep(30., 150., scene)), night);
        }
    }
    if (Time.x > .002) {
        /* Slowed: late, golden light. Colour drains out of everything that isn't warm, and shadows close in. */
        float l = dot(col, vec3(.299, .587, .114)), warm = clamp((col.r - col.b) * 2.2, 0., 1.);
        vec3 slow = mix(vec3(l), col, .34 + .6 * warm);
        slow *= mix(vec3(.88, .62, .36), vec3(1.20, .97, .52), smoothstep(.05, .80, l));
        float far = smoothstep(.10, .62, length((tc - .5) * vec2(1.1, 1.)));
        col = mix(col, slow * (1. - .30 * far), Time.x * (.55 + .45 * far));
    }
    float wave = 0.;
    if (Time.y > .002) {
        vec3 P = rd * min(scene, 400.) - Still.xyz;
        float d = length(P), in_ = 1. - smoothstep(Still.w - .6, Still.w + .2, d);
        if (scene > 400.) in_ = smoothstep(20., 60., Still.w);
        float l = dot(col, vec3(.299, .587, .114)), gold = smoothstep(.22, .55, col.r - col.b);
        /* And, when it is being wound back, whoever used to be here. */
        gold = max(gold, smoothstep(.06, .18, col.r - col.g) * Focus.w);
        /* Stopped: silver, still, and a stop darker, with only gold left its colour. */
        vec3 held = mix(vec3(l) * vec3(.80, .86, 1.) * (.42 + .62 * l), col, gold * .85);
        col = mix(col, held, in_ * Time.y);
        /* The front itself, marked off like a clock face. */
        float ang = atan(P.z, P.x) / TAU * 60., tick = abs(fract(ang) - .5), five = step(abs(fract(ang / 5.) - .5), .1);
        float band = scene > 400. ? 0. : exp(-pow((d - Still.w) * .9, 2.));
        float mark = (1. - smoothstep(.05, .09, tick)) * smoothstep(Still.w - 2.2 - 2.5 * five, Still.w - .2, d) * step(d, Still.w);
        wave = (band * .9 + mark * (scene > 400. ? 0. : 1.) * (.5 + .8 * five)) * (1. - smoothstep(34., 64., Still.w)) * Time.y;
    }
    col *= 1. - Grade.w;
    vec4 glow = finite(texture(GlowSampler, tc + off * .35));
    vec3 bloom = finite(texture(BloomSampler, tc).rgb) * Params.y;
    vec3 light = glow.rgb + bloom + vec3(1., .72, .22) * wave * 1.6;
    /* Bright effects push scene exposure down a little, so saturated light stays saturated at noon. */
    float adapt = 1. - .55 * clamp(1. - exp(-dot(light, vec3(.35))), 0., 1.);
    col = col * (1. - clamp(glow.a, 0., 1.)) * adapt;
    vec3 toned = 1. - exp(-light * 1.15);
    col = col + toned * (1. - col * .55);

    col = mix(vec3(dot(col, vec3(.299, .587, .114))), col, Grade.x);
    col += shardLight * col + crack * vec3(.85, .93, 1.);

    /* Impact frame: two-tone ink. */
    if (Grade.y > .001) {
        float l = dot(col, vec3(.35, .5, .15));
        float ink = smoothstep(.30, .42, l);
        vec3 inkCol = mix(vec3(.97), vec3(.01, 0., .03), ink);
        inkCol = mix(inkCol, inkCol * (.4 + Flash.rgb), Focus.z);
        col = mix(col, inkCol, Grade.y);
    }
    col = mix(col + SplitTint.rgb * lip, SplitTint.rgb * SplitTint.a, gap);
    float v = smoothstep(.25, .85, length((tc - .5) * vec2(1.15, 1.)));
    col = mix(col, Vignette.rgb, v * Vignette.a);
    col = mix(col, Flash.rgb, Flash.a);
    fragColor = vec4(col, 1.);
}
