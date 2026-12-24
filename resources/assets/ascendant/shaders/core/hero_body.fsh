#version 150
#moj_import <ascendant:common.glsl>

/* A hero's body as pure colour. mode 0: tint laid over the costume. 1: afterimage. 2: Omega. 3: Omega's outline. */
uniform float GameTime;

in vec3 vPos;
in vec3 vNormal;
in vec4 vColor;
flat in int mode;
out vec4 fragColor;

void main() {
    float t = GameTime * 1200.;
    float facing = abs(dot(normalize(vNormal), normalize(vPos)));
    if (mode == 0) {
        fragColor = vec4(mix(vColor.rgb, vec3(1.), pow(1. - facing, 2.) * .5), vColor.a);
    } else if (mode == 1) {
        fragColor = vec4(vColor.rgb * (.80 + .20 * facing) + pow(1. - facing, 3.) * .30, vColor.a);
    } else if (mode >= 4) {
        fragColor = vec4(vColor.rgb + (mode == 4 ? pow(1. - facing, 3.) * vec3(.13, .10, .20) : mode == 7 ? pow(1. - facing, 3.) * vec3(.050, .053, .066) : vec3(0.)), 1.);
    } else {
        float hue = vPos.y * .50 + vPos.x * .13 - vPos.z * .13 - t * .42 + .10 * sin(vPos.y * 5. + t * 2.3);
        vec3 c = rainbow(hue);
        if (mode == 2) {
            float sheen = pow(1. - facing, 2.5);
            float band = smoothstep(.93, 1., sin(vPos.y * 5.5 - t * 5.));
            c = mix(c, vec3(1.), .46 + .22 * band) * (1.02 + .10 * facing);
            c = mix(c, rainbow(hue + .08), sheen * .55);
        } else {
            c = c * .52 + .02;
        }
        fragColor = vec4(c, 1.);
    }
}
