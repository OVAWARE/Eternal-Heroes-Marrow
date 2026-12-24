#version 150
#moj_import <ascendant:common.glsl>

/* Ability tile. uv in [-1,1]^2 with a margin for glow. Params: time, cooldown 0..1, active 0..1, charge 0..1
   State: toggled, affordable, ready flash, hover. Tint: hero colour */
uniform sampler2D Sampler0;
uniform vec4 Params;
uniform vec4 State;
uniform vec4 Tint;

in vec2 uv;
in vec4 vColor;
out vec4 fragColor;

/* Chamfered square: reads as plated armour at HUD size. */
float plate(vec2 p, float s, float c) {
    p = abs(p);
    return max(max(p.x, p.y) - s, (p.x + p.y - (2. * s - c)) * .7071);
}

void main() {
    float d = plate(uv, .72, .26), px = fwidth(d);
    float fill = 1. - smoothstep(-px, px, d);
    float line = 1. - smoothstep(px, px * 2., abs(d + .035) - .018);
    float on = max(Params.z, State.x * .85);
    vec3 base = mix(vec3(.035, .04, .06), Tint.rgb * .16, .35 + .4 * uv.y * .5) + Tint.rgb * on * .22;
    float a = atan(uv.x, uv.y) / TAU + .5;
    a = fract(a + .5);
    float cooling = step(a, Params.y) * step(.001, Params.y);
    vec4 icon = texture(Sampler0, uv * .5 / .62 * .5 / .5 * vec2(1., 1.) + .5);
    icon.a *= step(max(abs(uv.x), abs(uv.y)), .62);
    vec3 iconCol = mix(vec3(.93), vec3(1.), on);
    float dim = State.y > .5 ? 1. : .35;
    dim *= Params.y > .001 ? .4 : 1.;
    vec3 col = mix(base, iconCol, icon.a * dim);
    col = mix(col, col * .45, cooling * .75);
    float sweep = Params.y > .001 ? exp(-abs(a - Params.y) * 90.) : 0.;
    col += Tint.rgb * sweep * .8;
    vec3 edge = mix(Tint.rgb * .55, mix(Tint.rgb, vec3(1.), .45), on);
    if (State.y < .5 || Params.y > .001) edge *= .45;
    col = mix(col, edge, line);
    if (Params.w > .001) {
        float ring = 1. - smoothstep(px, px * 2., abs(d - .06) - .028);
        float lit = step(a, Params.w);
        col += mix(Tint.rgb, vec3(1.), step(.999, Params.w)) * ring * lit;
        fill = max(fill, ring * lit);
    }
    col += vec3(1.) * State.z * (1. - smoothstep(0., .7, abs(uv.y + uv.x * .6 - (1. - State.z) * 3. + 1.5))) * fill * .7;
    float glow = exp(-max(d, 0.) * 9.) * (on * (.65 + .15 * sin(Params.x * 6.)) + State.z * .5);
    float alpha = max(fill * .92, glow * (1. - fill) * .8);
    fragColor = vec4(mix(Tint.rgb, col, fill), alpha) * vColor;
    if (fragColor.a < .004) discard;
}
