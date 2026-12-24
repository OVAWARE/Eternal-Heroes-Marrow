#version 150

/* pow() of a negative base is undefined, and real GPUs return NaN even for a rounding error below zero or for a plain square.
   Every caller here means the magnitude, so give them that. */
float powSafe(float a, float b) { return pow(abs(a), b); }
vec3 powSafe(vec3 a, vec3 b) { return pow(abs(a), b); }
#define pow powSafe

/* Drops NaN and runaway values, which would otherwise spread through the bloom. */
float finite(float x) { return x > -1.0e4 && x < 1.0e4 ? x : 0.; }
vec3 finite(vec3 c) { return vec3(finite(c.r), finite(c.g), finite(c.b)); }
vec4 finite(vec4 c) { return vec4(finite(c.rgb), finite(c.a)); }

const float PI = 3.14159265;
const float TAU = 6.2831853;

float hash11(float p) { p = fract(p * .1031); p *= p + 33.33; p *= p + p; return fract(p); }
float hash21(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float hash31(vec3 p) { p = fract(p * .1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
vec3 hash33(vec3 p) { p = fract(p * vec3(.1031, .1030, .0973)); p += dot(p, p.yxz + 33.33); return fract((p.xxy + p.yxx) * p.zyx); }

float noise3(vec3 x) {
    vec3 i = floor(x), f = fract(x);
    f = f * f * (3. - 2. * f);
    return mix(mix(mix(hash31(i), hash31(i + vec3(1, 0, 0)), f.x), mix(hash31(i + vec3(0, 1, 0)), hash31(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash31(i + vec3(0, 0, 1)), hash31(i + vec3(1, 0, 1)), f.x), mix(hash31(i + vec3(0, 1, 1)), hash31(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

const mat3 FBM_ROT = mat3(0., .8, .6, -.8, .36, -.48, -.6, -.48, .64);

float fbm(vec3 p, int octaves) {
    float a = .5, s = 0.;
    for (int i = 0; i < octaves; i++) { s += a * noise3(p); p = FBM_ROT * p * 2.02; a *= .5; }
    return s;
}

/* Filaments: bright where the noise crosses its midpoint. */
float ridge(vec3 p, int octaves) {
    float a = .5, s = 0.;
    for (int i = 0; i < octaves; i++) { float n = 1. - abs(noise3(p) * 2. - 1.); s += a * n * n; p = FBM_ROT * p * 2.1; a *= .5; }
    return s;
}

mat2 rot2(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }

/* View-space distance from a hardware depth sample, for a standard GL perspective matrix. */
float linearDepth(float d, mat4 proj) { return proj[3][2] / (d * 2. - 1. + proj[2][2]); }

/* Evenly bright rainbow; the usual HSV wheel lurches at yellow and cyan. */
vec3 rainbow(float h) {
    vec3 c = .5 + .5 * cos(TAU * (h + vec3(0., .33, .67)));
    return mix(c, vec3(1.), .10) * (1.06 - .12 * c.g);
}
/* Signed distance to a rounded flower: n petals, radius about 1. */
float flower(vec2 p, float n, float depth) {
    float a = atan(p.y, p.x);
    return length(p) - (1. - depth + depth * pow(abs(cos(a * n * .5)), .55));
}

/* The four suits, about -1..1 with y up: below zero is inside. 0 spade, 1 heart, 2 club, 3 diamond. */
float pipHeart(vec2 p) { p.x = abs(p.x); return min(length(p - vec2(.47, .36)) - .51, max(p.y - .2, (p.x - (p.y + 1.) * .80) * .78)); }
float pipStem(vec2 p) { return max(max(p.y + .1, -1. - p.y), abs(p.x) - .08 - .30 * pow(max(0., -.1 - p.y), 2.)); }
float pip(vec2 p, float k) {
    if (k < .5) return min(pipHeart(vec2(p.x, .1 - p.y)), pipStem(p));
    if (k < 1.5) return pipHeart(p);
    if (k < 2.5) return min(min(length(p - vec2(0., .50)) - .44, length(vec2(abs(p.x) - .50, p.y + .14)) - .44), pipStem(p));
    return (abs(p.x) / .74 + abs(p.y) - 1.) * .6;
}
vec3 pipColor(float k) { return k < .5 ? vec3(.66, .40, 1.) : k < 1.5 ? vec3(1., .26, .44) : k < 2.5 ? vec3(.46, .95, .34) : vec3(1., .84, .28); }
