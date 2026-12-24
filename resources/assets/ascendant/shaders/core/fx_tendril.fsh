#version 150
#moj_import <ascendant:fx.glsl>

/* A piece of the dark with a will of its own. uv.x: along, uv.y: across. Params: time, how much light catches its edge, -, seed */
uniform vec4 Params;

void main() {
    float f = floor(Params.x * 14.), y = abs(uv.y);
    float edge = .58 + .40 * noise3(vec3(floor(uv.x * 11.) * .55, sign(uv.y) * 3. + f * .35, Params.w));
    float mask = step(y, edge), rim = step(edge - .20, y) * mask;
    float a = mask * vColor.a * soft(.08) * nearFade(.3);
    fragColor = vec4(vec3(.56, .44, .92) * rim * Params.y * a, a * .97);
}
