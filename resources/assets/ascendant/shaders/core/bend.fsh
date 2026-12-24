#version 150
#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 Origin;
uniform vec4 Shape;
uniform vec4 Paint;
uniform vec4 Clip;   /* nothing on the wrong side of this plane */
uniform vec4 Cut;    /* how clear is clear, seconds */

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 frame;
in float hidden;
in vec3 seen;
out vec4 fragColor;

/* A line every n blocks, a texel thick. */
float ruled(vec2 p, float n, float w) { vec2 g = abs(fract(p / n + .5) - .5) * n; return step(min(g.x, g.y), w); }

void main() {
    if (hidden > 0. || dot(Clip.xyz, seen) + Clip.w < 0.) discard;
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < Cut.x) discard;
    if (Paint.x > .004) {
        /* Space, and the squares it is measured in. */
        float l = dot(color.rgb, vec3(.3, .55, .15)), big = ruled(frame.xz, 8., .063), small = ruled(frame.xz, 2., .032);
        float run = .55 + .45 * sin((abs(frame.z) + abs(frame.x)) * .35 - Cut.y * 5.);
        vec3 dusk = mix(color.rgb, vec3(.10, .32, .40) * (l * 1.9 + .05), .45);
        if (Origin.w > 1.5) {
            /* Daylight stays down here; further round it is evening, and overhead it is somebody else's night. Both ends are open and let light in. */
            float round_ = clamp(abs(frame.z) / 46., 0., 1.), ends = smoothstep(14., 60., abs(frame.x)), near = exp(-dot(frame.xz, frame.xz) / 420.);
            vec3 side = mix(vec3(.16, .46, .56), vec3(.44, .25, .52), smoothstep(.30, .95, round_));
            dusk = mix(color.rgb * vec3(.80, .92, .90), side * (l * 2.3 + .02), smoothstep(.0, .45, round_) * .78 + .16);
            dusk *= .50 + .75 * near + .30 * smoothstep(.6, 1., round_);
            dusk += vec3(.16, .62, .66) * ends * (.25 + l) * .9 + vec3(.95, .30, .60) * exp(-abs(round_ - 1.) * 14.) * .20;
        }
        vec3 ink = Origin.w > 1.5 ? mix(vec3(.32, .95, .92), vec3(1., .46, .76), smoothstep(.45, .95, abs(frame.z) / 46.)) : vec3(.32, .95, .92);
        color.rgb = mix(color.rgb, dusk + ink * (big * (.22 + .5 * run) + small * .045), Paint.x);
    }
    if (Paint.y > .004 && Origin.w > .5 && Origin.w < 1.5) {
        /* The crease itself shines, and so do the two edges it hangs from. */
        float d = min(abs(frame.x - Shape.y * .5), min(abs(frame.x), abs(frame.x - Shape.y)) + .45), in_ = 1. - smoothstep(Shape.z * .9, Shape.z * 1.5, abs(frame.z));
        color.rgb += (vec3(1., .36, .70) * exp(-floor(d * 8.) / 8. * 2.2) * 1.1 + vec3(.30, .95, .95) * ruled(frame.xz, 2., .035) * .45 * step(0., frame.x) * step(frame.x, Shape.y)) * Paint.y * in_;
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
