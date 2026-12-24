#version 150
#moj_import <ascendant:fx.glsl>

/* Heat vision burn on a block face. uv in [-1,1]^2. vColor.r = age 0..1, vColor.g = seed */
uniform vec4 Params;

void main() {
    float dist = length(vPos);
    if (sceneDistance(vPos / dist) < dist - .10) discard;
    float age = vColor.r, seed = vColor.g * 40.;
    float n = fbm(vec3(uv * 2.4, seed), 3);
    float r = length(uv) + (n - .5) * .7;
    float mask = 1. - smoothstep(.45, .8, r);
    float heat = max(0., 1. - age * 2.6 - r * .55);
    float cracks = pow(ridge(vec3(uv * 3.2, seed + 3.), 2), 3.) * max(0., 1. - age * 1.5);
    vec3 glow = mix(vec3(1., .10, .01), vec3(1., .72, .32), heat) * (heat * heat * 5. + cracks * 1.3) * mask;
    float gone = smoothstep(1., .7, age);
    fragColor = vec4(glow * gone, mask * .82 * gone);
}
