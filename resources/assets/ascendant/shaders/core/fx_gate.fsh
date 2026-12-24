#version 150
#moj_import <ascendant:fx.glsl>

/* A way through. What is on the other side really is there: six small pictures of it, one for each way there is to look. A ray that
   goes in near the middle comes out much as it went in; one that only just goes in is swung most of the way round, so everything
   there is over there is squeezed into the rim.
   Params: time, how wide it has opened, whether there are any pictures, seed. Orb: centre, radius */
uniform sampler2D MaskSampler;
uniform vec4 Params;
uniform vec4 Orb;

vec3 picture(vec3 d) {
    vec3 a = abs(d), F, U = vec3(0., 1., 0.);
    float i;
    if (a.y > a.x && a.y > a.z) { i = d.y > 0. ? 4. : 5.; F = vec3(0., sign(d.y), 0.); U = vec3(0., 0., d.y > 0. ? -1. : 1.); }
    else if (a.x > a.z) { i = d.x > 0. ? 0. : 1.; F = vec3(sign(d.x), 0., 0.); }
    else { i = d.z > 0. ? 2. : 3.; F = vec3(0., 0., sign(d.z)); }
    vec3 R = cross(F, U);
    float n = float(textureSize(MaskSampler, 0).x) / 3.;
    vec2 p = clamp(vec2(dot(d, R), dot(d, U)) / dot(d, F) * .5 + .5, vec2(.6 / n), vec2(1. - .6 / n));
    return texture(MaskSampler, (vec2(mod(i, 3.), floor(i / 3.)) + p) / vec2(3., 2.)).rgb;
}

/* With nothing to look through, somewhere else altogether. */
vec3 elsewhere(vec3 d) {
    float n = fbm(d * 2.4 + vec3(0., Params.x * .05, Params.w), 4), v = ridge(d * 1.7 + n + Params.w, 3);
    vec3 q = d * 34., i = floor(q);
    return mix(vec3(.01, .05, .09), vec3(.06, .42, .46), n * n * 1.6) + vec3(.8, .16, .42) * pow(v, 5.) * .9 + step(.965, hash31(i)) * smoothstep(.5, 0., length(fract(q) - .5));
}

vec3 turn(vec3 v, vec3 k, float a) { float c = cos(a); return v * c + cross(k, v) * sin(a) + k * dot(k, v) * (1. - c); }

vec3 beyond(vec3 rd, vec3 axis, float a) {
    vec3 d = turn(rd, axis, a);
    return Params.z > .5 ? picture(d) : elsewhere(d);
}

void main() {
    vec3 rd = normalize(vPos), C = Orb.xyz;
    float r = max(.001, Orb.w), t = Params.x, along = dot(C, rd), sd = sceneDistance(rd);
    vec3 off = C - rd * along;
    float b = length(off) / r;
    vec3 to = off / max(1.0e-4, length(off));
    bool inside = length(C) < r;
    /* The edge is never quite still. */
    float ang = atan(dot(to, vec3(0., 1., 0.)), dot(to, normalize(cross(rd, vec3(0., 1., 0.)) + 1.0e-4)));
    b *= 1. + .012 * sin(ang * 5. + t * 3.1) * smoothstep(.4, 1., b) + (1. - Params.y) * .12 * sin(ang * 9. - t * 14.);
    if (b > 1.9 && !inside || along < 0. && !inside) discard;
    vec3 col = vec3(0.);
    float a = 0.;
    if (b < 1.) {
        float half_ = sqrt(1. - b * b) * r, near = inside ? 0. : along - half_;
        if (near > sd) discard;
        a = clamp((sd - near) / .12, 0., 1.);
        vec3 axis = normalize(cross(rd, to) + 1.0e-5);
        float deep = -log(max(1.0e-3, 1. - b * b * .992)), bend = .62 * b * b + .54 * deep, split = .035 * b * b * b;
        vec3 c = vec3(beyond(rd, axis, bend * (1. - split)).r, beyond(rd, axis, bend).g, beyond(rd, axis, bend * (1. + split)).b);
        /* The wall of the throat, ruled off, always running inwards. */
        float ring = fract(deep * 1.35 - t * .55 + Params.w), spoke = abs(fract(ang / TAU * 24. + deep * .12) - .5) * TAU / 24. * b;
        float lines = (step(abs(ring - .5), .035) + step(spoke, .006 + .004 * deep)) * smoothstep(.35, .98, b);
        c *= 1. - .50 * smoothstep(.70, .985, b);
        c = -log(1. - clamp(c, 0., .955)) / 1.15;
        c += vec3(.24, .95, .92) * min(1., lines) * .34 + vec3(.75, 1., .98) * smoothstep(.955, .985, b) * 2.6 + vec3(1., .30, .62) * smoothstep(.90, .955, b) * smoothstep(.985, .955, b) * .9;
        col = c * a;
    } else {
        /* Light that has been right round it. */
        float k = (b - 1.) * 9., seen = step(along, sd + r * .4);
        col = (vec3(.30, .95, .92) * exp(-k * 2.) * 1.3 + vec3(1., .30, .62) * exp(-pow((b - 1.16) * 26., 2.)) * .35 * (.5 + .5 * sin(ang * 3. + t * 1.7))) * seen;
    }
    fragColor = vec4(col, a) * smoothstep(0., .12, Params.y);
}
