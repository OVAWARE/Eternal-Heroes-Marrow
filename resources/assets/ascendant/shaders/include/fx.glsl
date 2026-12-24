#version 150
#moj_import <ascendant:common.glsl>

/* Everything in the glow buffer is premultiplied: rgb is emitted light (HDR), a is how much of the scene it hides. */
in vec3 vPos;
in vec2 uv;
in vec4 vColor;
out vec4 fragColor;

uniform sampler2D DepthSampler;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec2 ScreenSize;

/* Distance along the current view ray to the scene. */
float sceneDistance(vec3 rd) {
    float z = linearDepth(texture(DepthSampler, gl_FragCoord.xy / ScreenSize).r, ProjMat);
    vec3 fwd = -vec3(ModelViewMat[0][2], ModelViewMat[1][2], ModelViewMat[2][2]);
    return z / max(.05, dot(rd, fwd));
}

/* Soft intersection against the scene for flat geometry. */
float soft(float width) {
    float d = length(vPos);
    return clamp((sceneDistance(vPos / d) - d) / width, 0., 1.);
}
/* Geometry right at the lens fades out instead of clipping. */
float nearFade(float width) { return clamp((length(vPos) - .08) / width, 0., 1.); }
