#version 150
#moj_import <ascendant:fx.glsl>

/* Lens-like glow. uv in [-1,1]^2. Params: streak, squash, -, - */
uniform vec4 Params;

void main() {
    float r = length(uv);
    float g = exp(-r * 7.) * 1.6 + exp(-r * r * 90.) * 3.;
    float s = exp(-abs(uv.y) * 46.) * exp(-abs(uv.x) * 3.2) * Params.x;
    float k = vColor.a * 4. * (1. - smoothstep(.8, 1., r)) * soft(.3);
    fragColor = vec4((vColor.rgb * (g + s) + vec3(1.) * exp(-r * r * 220.) * 2.) * k, 0.);
}
