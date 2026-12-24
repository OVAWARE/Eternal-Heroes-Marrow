#version 150

uniform sampler2D SrcSampler;
uniform vec4 Params; /* texel.xy, weight */
in vec2 texCoord;
out vec4 fragColor;

vec3 s(float x, float y) { return texture(SrcSampler, texCoord + vec2(x, y) * Params.xy).rgb; }

void main() {
    vec3 c = s(0., 0.) * 4. + (s(-1., 0.) + s(1., 0.) + s(0., 1.) + s(0., -1.)) * 2. + s(-1., -1.) + s(1., -1.) + s(-1., 1.) + s(1., 1.);
    fragColor = vec4(c / 16. * Params.z, 1.);
}
