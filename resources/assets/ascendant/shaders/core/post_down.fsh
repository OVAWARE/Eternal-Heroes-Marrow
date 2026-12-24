#version 150

/* 13-tap downsample (Jimenez). Karis weighting on the first level stops tiny hot pixels from flickering. */
uniform sampler2D SrcSampler;
uniform vec4 Params; /* texel.xy, first */
in vec2 texCoord;
out vec4 fragColor;

/* One bad pixel would otherwise grow into a block at every level. Comparisons with NaN are false. */
float ok(float x) { return x >= 0. ? min(x, 24.) : 0.; }
vec3 s(float x, float y) { vec3 c = texture(SrcSampler, texCoord + vec2(x, y) * Params.xy).rgb; return vec3(ok(c.r), ok(c.g), ok(c.b)); }
float w(vec3 c) { return Params.z > .5 ? 1. / (1. + max(c.r, max(c.g, c.b))) : 1.; }

void main() {
    vec3 a = s(-2., 2.), b = s(0., 2.), c = s(2., 2.), d = s(-2., 0.), e = s(0., 0.), f = s(2., 0.), g = s(-2., -2.), h = s(0., -2.), i = s(2., -2.);
    vec3 j = s(-1., 1.), k = s(1., 1.), l = s(-1., -1.), m = s(1., -1.);
    vec3 q0 = (j + k + l + m) * .25, q1 = (a + b + d + e) * .25, q2 = (b + c + e + f) * .25, q3 = (d + e + g + h) * .25, q4 = (e + f + h + i) * .25;
    float w0 = w(q0) * .5, w1 = w(q1) * .125, w2 = w(q2) * .125, w3 = w(q3) * .125, w4 = w(q4) * .125;
    fragColor = vec4((q0 * w0 + q1 * w1 + q2 * w2 + q3 * w3 + q4 * w4) / (w0 + w1 + w2 + w3 + w4), 1.);
}
