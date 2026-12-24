#version 150
#moj_import <light.glsl>
#moj_import <fog.glsl>

/* Every block there is, on land that has been folded. The sums are the ones in Bend.java. */
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;
uniform vec4 Origin;  /* relative to the camera; which kind */
uniform vec4 Axis;    /* along, slack */
uniform vec4 Shape;   /* amount, length, width, tightness */
uniform vec4 Anchor;  /* the viewer before, and after */
uniform vec4 Paint;   /* grid, glow, tilt */

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec3 frame;
out float hidden;
out vec3 seen;

vec3 o;

float leg(float s, float len, float turn) {
    float d = clamp(s, 0., len);
    if (abs(turn) > 1.0e-4) {
        float r = len / turn, to = o.z + turn * d / len;
        o.x += r * (sin(to) - sin(o.z));
        o.y += r * (cos(o.z) - cos(to));
        o.z = to;
    } else o.xy += vec2(cos(o.z), sin(o.z)) * d;
    return s - len;
}

float smooth_(float x) { x = clamp(x, 0., 1.); return x * x * (3. - 2. * x); }

void main() {
    vec3 pos = Position + ChunkOffset;
    vec3 q = pos - Origin.xyz;
    vec3 A = vec3(Axis.x, 0., Axis.y), B = vec3(-Axis.y, 0., Axis.x);
    float a = dot(q, A), c = dot(q, B);
    frame = vec3(a, q.y, c);
    hidden = 0.;
    if (Origin.w > .5) {
        bool roll = Origin.w > 1.5;
        float s = roll ? abs(c) : a, u = roll ? a : c, side = roll && c < 0. ? -1. : 1.;
        o = vec3(0.);
        if (!roll) {
            float k = Shape.x * smooth_(1. - (abs(u) - Shape.z) / (Shape.z * 1.6));
            if (s <= 0. || k < 1.0e-4) o.x = s;
            else {
                float h = Shape.w, m = Shape.y / 2. - 2. * h, left = leg(s, h, k);
                if (left > 0.) left = leg(left, m, 0.);
                if (left > 0.) left = leg(left, 2. * h, -2. * k);
                if (left > 0.) left = leg(left, m, 0.);
                if (left > 0.) left = leg(left, h, k);
                if (left > 0.) o.x += left + (Shape.y - o.x) * smooth_(left / Axis.z);
            }
        } else {
            float k = Shape.x * smooth_((Shape.z - abs(u)) / (Shape.z * .45));
            float left = leg(s, Shape.y, 0.);
            if (left > 0.) left = leg(left, 3.14159265 * Shape.w, 3.14159265 * k);
            if (left > 0.) leg(left, 1.0e6, 0.);
            /* Past where the two sides meet, there is no more of it. */
            hidden = (.02 - o.x) * step(1.7, o.z);
        }
        vec2 p = vec2((o.x - sin(o.z) * q.y) * side, o.y + cos(o.z) * q.y) - Anchor.zw;
        float cs = cos(Paint.z), sn = sin(Paint.z);
        p = vec2(p.x * cs + p.y * sn, p.y * cs - p.x * sn) + Anchor.xy;
        pos = Origin.xyz + (roll ? B * p.x + A * u : A * p.x + B * u) + vec3(0., p.y, 0.);
    }
    seen = pos;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.);
    vertexDistance = fog_distance(pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
}
