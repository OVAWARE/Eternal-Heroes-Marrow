#version 150
#moj_import <ascendant:fx.glsl>

/* A round hole lying flat in the air or the ground. Through it is whatever is behind the other one, which is a picture taken from exactly
   as far beyond that one as the camera is in front of this one, so it only has to be cut out.
   Params: time, how wide it has opened, 0 for the one in the ground and 1 for the one above, 0 nothing to show / 1 a picture, 2 more if this is part of a picture itself
   Shape: seed, radius, size of what is being drawn on */
uniform sampler2D MaskSampler;
uniform vec4 Params;
uniform vec4 Shape;

void main() {
    float t = Params.x;
    bool nested = Params.w > 1.5, has = mod(Params.w, 2.) > .5;
    /* Cut out of blocks, sixteen texels to each. */
    vec2 q = (floor(uv * Shape.y * 1.25 * 16.) + .5) / 16. / Shape.y;
    float r = length(q), a = atan(q.y, q.x), w = Params.y;
    if (w < .01) discard;
    r /= w * (1. + .025 * sin(a * 6. + t * 4.) * (1.3 - w));
    float hole = step(r, .93), lip = step(r, 1.) * (1. - hole);
    float spin = step(.55, fract(a / TAU * 14. + t * (Params.z > .5 ? -.7 : .7)));
    vec3 c = vec3(0.);
    if (hole > .5) {
        if (has) c = texture(MaskSampler, gl_FragCoord.xy / Shape.zw).rgb;
        else {
            /* As far down as anybody has drawn: rings of light, going away. */
            float z = 1. / max(.05, 1. - r * .9), k = fract(z * 1.6 - t * 1.8);
            c = vec3(.01, .06, .08) + vec3(.10, .50, .50) * step(.86, k) * r;
        }
        c = mix(c, c * vec3(.62, .98, 1.) + vec3(0., .02, .03), .30 + .5 * smoothstep(.55, .93, r));
    }
    vec3 rim = (vec3(.38, 1., .96) * (.7 + spin) + vec3(1., .30, .62) * spin * .9) * lip + vec3(.30, .95, .92) * step(1., r) * exp(-(r - 1.) * 16.) * .7;
    if (nested) {
        if (r > 1.) discard;
        fragColor = vec4(min(vec3(1.), c * hole + rim * .8), 1.);
        return;
    }
    if (r > 1.24) discard;
    float see = clamp((sceneDistance(normalize(vPos)) - length(vPos) + .10) / .06, 0., 1.);
    c = -log(1. - clamp(c, 0., .955)) / 1.15;
    fragColor = vec4(c * hole + rim * 1.6, max(hole, lip)) * see;
}
