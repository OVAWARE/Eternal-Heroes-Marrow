#version 150
#moj_import <ascendant:fx.glsl>

/* A cut. The middle of it is nothing at all: no light, no scene; the light is what leaks around the edges.
   Params: time, mode (0 edge-on spindle, 1 the blade seen flat, 2 a cut left hanging), life 0..1, seed. vColor: glow, strength */
uniform vec4 Params;

void main() {
    float t = Params.z, x = uv.x, v = vColor.a * nearFade(.8);
    if (Params.y > .5 && Params.y < 1.5) {
        /* Crescent: a sharp leading edge bowed forward, and torn air behind it. */
        float front = .86 - 1.05 * x * x, d = front - uv.y, tip = smoothstep(1., .55, abs(x));
        float rag = fbm(vec3(x * 7. + Params.w, uv.y * 1.3 + Params.x * 3., Params.w), 3);
        float wake = smoothstep(0., .03, d) * exp(-max(d, 0.) * (2.4 + 3.5 * rag)) * tip;
        float edge = exp(-abs(d) * 34.) * tip, scratch = pow(noise3(vec3(x * 60., uv.y * 1.2, Params.w)), 3.);
        vec3 c = vColor.rgb * wake * (.30 + scratch * 1.5) + (vec3(1., .92, .90) * 2.6 + vColor.rgb) * edge;
        float o = clamp(wake * .5 * rag + edge * .4, 0., 1.);
        v *= soft(.25);
        fragColor = vec4(c * v, o * v);
        return;
    }
    /* Spindle. A hanging cut opens at one end and closes from there, too. */
    float s = x * .5 + .5, k = 1.;
    if (Params.y > 1.5) {
        float head = clamp(t * 7., 0., 1.), tail = smoothstep(.45, 1., t);
        k = smoothstep(head, head - .18, s) * smoothstep(tail - .02, tail + .25, s + .0001);
        if (s > head) discard;
    }
    float wob = (noise3(vec3(x * 5., Params.w, 1.)) - .5) * .16;
    float half_ = pow(max(0., 1. - x * x), .8) * k * (Params.y > 1.5 ? (1. - t * .75) : 1.);
    float d = abs(uv.y + wob * (1. - abs(x))) / max(.02, half_);
    float core = smoothstep(.30, .16, d), rim = exp(-pow((d - .30) * 7., 2.)), halo = exp(-d * 2.4) * step(.01, half_);
    vec3 c = (vec3(1., .95, .94) * 2.4 + vColor.rgb * .8) * rim * (1. - core) + vColor.rgb * halo * .75 * (1. - core);
    v *= smoothstep(1., .9, abs(uv.y)) * step(.004, half_);
    fragColor = vec4(c * v, clamp(core * .97 + rim * .5, 0., 1.) * v);
}
