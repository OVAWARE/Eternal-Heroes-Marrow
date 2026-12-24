#version 150
#moj_import <ascendant:fx.glsl>

/* A tornado, marched through as a volume rather than painted on a cone.
   Orb: foot of the funnel relative to the camera, height. Params: time, growth 0..1, seed, brightness of the day. vColor: dust */
uniform vec4 Orb;
uniform vec4 Params;

const int STEPS = 40;
const float REACH = 5.6;

/* The funnel leans and wanders, more so the higher it gets. */
vec2 axis(float h) {
    float t = Params.x;
    return vec2(sin(h * 3.4 - t * 1.7 + Params.z) + .5 * sin(h * 7.1 - t * 2.9), cos(h * 2.9 - t * 1.4 + Params.z) + .5 * cos(h * 6.3 + t * 2.3)) * (.10 + .62 * h * h);
}
float girth(float h) { return (.42 + .75 * h + 2.7 * h * h * h) * (.35 + .65 * Params.y); }

/* p is measured from the foot. out: outward direction, for the light. */
float dust(vec3 p, out vec2 n) {
    float h = p.y / Orb.w, t = Params.x;
    vec2 q = p.xz - axis(h);
    float r = length(q), R = girth(h), k = r / R;
    n = q / max(r, .001);
    float low = exp(-p.y * 1.15);
    if (k > 1.9 && low < .05) return 0.;
    /* Low frequency around and high frequency up it: sheets drawn out along the spin, climbing as they go. */
    vec2 w = rot2(t * (7.5 - 3. * h) + h * 5.) * n;
    float sheet = fbm(vec3(w * 1.25, p.y * 1.15 - t * 2.4 + k * 1.7 + Params.z), 3);
    float clump = noise3(vec3(rot2(t * 5.2 + h * 3.) * q * 1.7, p.y * 1.1 - t * 1.9));
    float torn = sheet * .85 + clump * .32;
    /* A dense wall with a ragged outside, thinner in the middle, unravelling into nothing at the top. */
    float wall = exp(-pow((k - .74 - (clump - .5) * .55) * 2.7, 2.)) + .42 * smoothstep(1., .2, k);
    float d = wall * smoothstep(.35, .64, torn) * mix(2.6, .62, smoothstep(.05, .85, h));
    d *= smoothstep(1., .52, h + (torn - .45) * .75);
    /* Loose rags thrown off the side. */
    d += .34 * smoothstep(.56, .74, sheet) * exp(-pow((k - 1.28) * 3.2, 2.)) * smoothstep(1., .45, h);
    /* What it tears off the ground, spreading outward in a rolling skirt. */
    float roll = fbm(vec3(rot2(t * 3.1) * p.xz * .85, p.y * 1.4 - t * 1.2), 3), len = length(p.xz);
    d += 1.7 * low * smoothstep(.34, .70, roll + .10) * smoothstep(4.6, 1.2, len + (roll - .5) * 2.) * smoothstep(.0, .25, p.y + .12);
    return d * Params.y;
}

void main() {
    vec3 rd = normalize(vPos), ro = -Orb.xyz;
    /* Stay inside an upright cylinder around it. */
    float a = dot(rd.xz, rd.xz), b = dot(ro.xz, rd.xz), c = dot(ro.xz, ro.xz) - REACH * REACH, disc = b * b - a * c;
    if (disc <= 0. || a < 1e-6) discard;
    float s = sqrt(disc), t0 = max((-b - s) / a, .15), t1 = (-b + s) / a;
    float inv = 1. / (abs(rd.y) < 1e-4 ? 1e-4 : rd.y), y0 = (-.1 - ro.y) * inv, y1 = (Orb.w - ro.y) * inv;
    t0 = max(t0, min(y0, y1)); t1 = min(t1, max(y0, y1));
    float scene = sceneDistance(rd);
    t1 = min(t1, scene);
    if (t1 <= t0) discard;

    float dt = (t1 - t0) / float(STEPS), at = t0 + dt * fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715))) + Params.x * 7.);
    float beat = floor(Params.x * 11.), spark = step(.66, hash11(beat + Params.z));
    vec3 lamp = vec3(0., Orb.w * (.12 + .6 * hash11(beat * 1.7)), 0.);
    lamp.xz = axis(lamp.y / Orb.w);
    vec3 light = vec3(0.);
    float clear = 1.;
    for (int i = 0; i < STEPS; i++) {
        vec3 p = ro + rd * at;
        vec2 n;
        float d = dust(p, n) * smoothstep(0., .7, scene - at) * smoothstep(.2, 2., at);
        if (d > .004) {
            float h = p.y / Orb.w, o = 1. - exp(-d * dt * 1.55);
            /* Lit from one side and above, dark where it is thick and near the ground. */
            float sun = clamp(.5 + .5 * dot(n, vec2(.62, .78)), 0., 1.);
            vec3 col = vColor.rgb * mix(vec3(.24, .22, .23), vec3(1.16, 1.10, 1.0), sun * (.40 + .60 * smoothstep(.0, .75, h))) * mix(1.12, .58, clamp(d * .42, 0., 1.)) * Params.w;
            vec3 q = p - lamp;
            col += vec3(1., .66, .20) * spark * exp(-dot(q, q) * 1.9) * 1.9;
            light += clear * o * col;
            clear *= 1. - o;
            if (clear < .02) break;
        }
        at += dt;
    }
    float o = (1. - clear) * vColor.a;
    fragColor = finite(vec4(light * vColor.a, o));
}
