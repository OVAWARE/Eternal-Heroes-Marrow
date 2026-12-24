#version 150
#moj_import <ascendant:fx.glsl>

/* What a blaster has to say. uv.x blocks from the mouth, uv.y across. Params: time, length, power, seed. All in pixels, and almost all of it white. */
uniform vec4 Params;

void main() {
    float t = Params.x, L = Params.y, x = (floor(uv.x * 6.) + .5) / 6., y = floor(uv.y * 13. + .5) / 13., d = abs(y);
    float pulse = .035 * sin(x * 1.3 - t * 34.) + .05 * (hash21(vec2(floor(x * 3. - t * 50.), Params.w + sign(y))) - .5), body = d + pulse;
    if (body > 1.) discard;
    float chip = step(.72, hash21(vec2(floor(x * 2.5 - t * 40.), floor(y * 6.5) + 30.))), rib = step(.86, fract(x * .30 - t * 6.));
    vec3 cyan = vec3(.30, .84, 1.), blue = vec3(.10, .34, .95), white = vec3(1.);
    vec3 c = body < .56 ? white * (1.75 + .5 * rib) : body < .70 ? mix(cyan, white, .55) * 1.6 : body < .82 ? cyan * 1.15 : blue * chip * 1.5;
    float a = body < .82 ? .95 : .30 * chip, v = Params.z * nearFade(.8) * smoothstep(L + .1, L - .25, uv.x) * vColor.a;
    fragColor = vec4(c * v, a * v);
}
