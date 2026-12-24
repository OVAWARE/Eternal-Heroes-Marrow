#version 150
#moj_import <ascendant:fx.glsl>

/* Somebody's shadow, burned on. The mask is what they looked like from where the light was; it is laid over whatever the scene has there the way a
   shadow would be, so it runs along the ground, down steps and up walls. Sixteen texels to the block, like everything else.
   Params: time, how far it has worn away, how fresh it is, whether somebody is still in there. Orb: where their feet were, texels' worth of blocks behind them.
   Axis: which way it falls (x, z), width, length. Shape: length per block of height, seed */
uniform sampler2D MaskSampler;
uniform vec4 Params;
uniform vec4 Orb;
uniform vec4 Axis;
uniform vec4 Shape;

float mask(ivec2 p) {
    ivec2 s = textureSize(MaskSampler, 0);
    return any(lessThan(p, ivec2(0))) || any(greaterThanEqual(p, s)) ? 0. : step(.3, texelFetch(MaskSampler, p, 0).a);
}

void main() {
    vec3 rd = normalize(vPos), P = rd * sceneDistance(rd), X = P - Orb.xyz;
    if (X.y < -1.6 || X.y > 3.2) discard;
    /* A carpet or a layer of snow doesn't bend it. */
    if (abs(X.y) < .14) X.y = 0.;
    float t = Params.x, seed = Shape.y;
    vec2 f = Axis.xy, r = vec2(-f.y, f.x), g = vec2(dot(X.xz, r) + Axis.z * .5, dot(X.xz, f) + X.y * Shape.x + Orb.w) * 16.;
    if (g.x < -6. || g.y < -6. || g.x > Axis.z * 16. + 6. || g.y > Axis.w * 16. + 6.) discard;
    ivec2 p = ivec2(floor(g));
    float worn = hash21(vec2(p) + seed * 31.);
    ivec2 at = p;
    /* They haven't stopped moving. */
    at.x += int(floor(.5 + Params.w * 1.4 * sin(float(p.y) * .22 + t * 3.1 + seed) * smoothstep(4., 44., float(p.y))));
    float m = mask(at), e = max(max(mask(at + ivec2(1, 0)), mask(at - ivec2(1, 0))), max(mask(at + ivec2(0, 1)), mask(at - ivec2(0, 1))));
    float soot = 0.;
    for (int i = 0; i < 8; i++) { float a = float(i) * .785; soot += mask(at + ivec2(vec2(cos(a), sin(a)) * 3.6)); }
    soot = soot / 8. * (1. - m) * step(.35, worn);
    float inner = m * (1. - min(min(mask(at + ivec2(1, 0)), mask(at - ivec2(1, 0))), min(mask(at + ivec2(0, 1)), mask(at - ivec2(0, 1)))));
    float left = step(Params.y, worn), hot = Params.z;
    /* White-hot round the edge to begin with, then embers, then nothing but black. */
    vec3 c = (vec3(1., .92, .86) * hot * hot * 5. + vec3(1., .36, .22) * hot * 2.2) * ((e - m) * step(0., e - m) + inner * .8) * (.5 + .7 * worn) + vec3(1., .42, .28) * m * hot * hot * step(.86, worn) * 2.5;
    c += vec3(.17, .13, .28) * inner * Params.w * (.35 + .65 * step(.55, noise3(vec3(vec2(p) * .14, t * 1.4))));
    float light = smoothstep(.05, .4, length(P));
    fragColor = vec4(c, m * .95 + soot * .42 * (1. - m)) * left * light;
}
