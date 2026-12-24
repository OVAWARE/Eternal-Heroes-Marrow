#version 150
#moj_import <ascendant:common.glsl>

/* The Closed World. The land itself has already been drawn, rolled up; this is what there is where there isn't any. */
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform mat4 ViewProj;
uniform vec4 Domain;
uniform vec4 Params;  /* time, full radius, open, close */
uniform vec4 World;   /* along (x, z), how far it has rolled, 1 if the land could not be */
uniform vec4 Clash;

in vec2 texCoord;
out vec4 fragColor;

vec3 unproject(vec2 ndc, float d) { vec4 p = InvViewProj * vec4(ndc, d * 2. - 1., 1.); return p.xyz / p.w; }
float ruled(vec2 p, float w) { vec2 g = abs(fract(p + .5) - .5); return smoothstep(w, w * .3, min(g.x, g.y)); }

/* Paper, with the squares on it, and the holes where nobody has folded it yet. */
vec3 empty(vec3 d) {
    float t = Params.x;
    vec3 A = vec3(World.x, 0., World.y);
    float z = dot(d, A), a = atan(d.y, dot(d, vec3(-World.y, 0., World.x))), deep = 1. / max(.06, 1. - abs(z));
    float cloud = fbm(d * 2.2 + vec3(0., t * .03, 0.), 4), vein = ridge(d * 1.5 + cloud, 3);
    vec3 c = mix(vec3(.010, .035, .055), vec3(.035, .20, .24), cloud * cloud * 1.7) + vec3(.55, .10, .30) * pow(vein, 6.) * .55;
    c += vec3(.22, .80, .80) * ruled(vec2(a / TAU * 28., log(deep) * 4. - t * .35 * sign(z)), .035) * .34 * smoothstep(9., 2., deep);
    vec3 q = d * 70., i = floor(q);
    c += vec3(.8, 1., 1.) * step(.988, hash31(i)) * step(length(fract(q) - .5), .30) * .8;
    return c + vec3(.55, 1., .98) * pow(abs(z), 60.) * 1.1;
}

void main() {
    vec2 ndc = texCoord * 2. - 1.;
    float depth = texture(DepthSampler, texCoord).r, on = World.z;
    vec3 near = unproject(ndc, 0.), P = unproject(ndc, depth), rd = normalize(unproject(ndc, 1.) - near), scene = texture(SceneSampler, texCoord).rgb;
    bool isSky = depth >= .999999;
    float far = isSky ? 1.0e5 : length(P), seam = 0.;
    if (Clash.w < 1.0e3) {
        vec3 q = isSky || far > 90. ? rd * 90. : P;
        float s = dot(q, Clash.xyz) - Clash.w + (fbm(q * .16 + Params.x * .8, 3) - .5) * 5.;
        if (s > 0.) discard;
        seam = exp(s * .9);
    }
    gl_FragDepth = depth;
    vec3 col = scene;
    if (isSky) {
        col = mix(scene, empty(rd), smoothstep(0., .35, on));
        if (on > .2) { vec4 q = ViewProj * vec4(rd * 90., 1.); gl_FragDepth = q.z / q.w * .5 + .5; }
    } else {
        if (World.w > .5) {
            vec3 X = P - Domain.xyz;
            float l = dot(scene, vec3(.3, .55, .15));
            col = mix(scene, mix(scene, vec3(.10, .32, .40) * (l * 1.9 + .05), .6) + vec3(.32, .95, .92) * ruled(X.xz / 8., .012) * .7, on);
        }
        col = mix(col, empty(rd), smoothstep(46., 96., far) * on * .92);
    }
    col += (vec3(.3, .9, .9) * seam * .9 + pow(seam, 8.)) * step(Clash.w, 1.0e3);
    col += (hash21(gl_FragCoord.xy + fract(Params.x) * 37.) - .5) / 255.;
    fragColor = vec4(col, 1.);
}
