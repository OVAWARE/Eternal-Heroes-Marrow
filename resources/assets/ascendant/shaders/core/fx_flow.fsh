#version 150
#moj_import <ascendant:fx.glsl>

/* The shock standing in front of a hero in boost: a paraboloid, shaded with its true normal so it reads as a thin,
   glowing shell instead of a painted cone.
   Params: time, strength, sonic 0..1, layer (0 bow shock, 1 burning sheath, 2 seen from inside)
   Axis: direction of travel, nose offset. Origin: hero centre, curvature. */
uniform vec4 Params;
uniform vec4 Axis;
uniform vec4 Origin;

/* Re-entry plasma, by temperature. */
vec3 plasma(float t) {
    vec3 c = mix(vec3(.10, .03, .30), vec3(.80, .06, .16), smoothstep(.02, .28, t));
    c = mix(c, vec3(1., .30, .05), smoothstep(.22, .50, t));
    c = mix(c, vec3(1., .70, .28), smoothstep(.45, .74, t));
    return mix(c, vec3(1., .96, .90), smoothstep(.72, 1., t));
}

void main() {
    vec3 rel = vPos - Origin.xyz;
    float along = dot(rel, Axis.xyz);
    vec3 radial = rel - Axis.xyz * along;
    float r = length(radial), back = Axis.w - along;              /* distance behind the nose */
    vec3 rn = radial / max(r, 1.0e-3);
    /* back = curvature * r^2, so the slope is exact. */
    vec3 n = normalize(rn * (2. * Origin.w * r) + Axis.xyz);
    float a = atan(dot(rn, normalize(cross(Axis.xyz, vec3(.31, .9, .27)))), dot(rn, normalize(cross(cross(Axis.xyz, vec3(.31, .9, .27)), Axis.xyz))));
    float layer = Params.w, t = Params.x, sonic = Params.z;

    /* Filaments dragged along the surface, bending as they go. */
    vec2 ring = vec2(cos(a), sin(a));
    float warp = fbm(vec3(ring * 1.6, back * .5 - t * 5.), 3) - .5;
    ring = rot2(warp * .9) * ring;
    float fine = ridge(vec3(ring * 5.5, back * .42 - t * 10.), 3);
    float wide = fbm(vec3(ring * 2.2, back * .55 - t * 7.), 3);
    float stream = pow(fine, 3.2) * 2.6;

    if (layer > 1.5) {
        float i = stream * smoothstep(9., 2.5, back) * Params.y * nearFade(1.4) * soft(.4) * .55;
        fragColor = vec4(mix(vec3(.72, .86, 1.), vec3(1., .72, .48), sonic * .55) * i, i * .08);
        return;
    }

    float facing = abs(dot(n, normalize(vPos)));
    float rim = pow(1. - facing, layer < .5 ? 2.4 : 1.5);
    float nose = exp(-back * (layer < .5 ? 1.5 : .9));
    float tail = layer < .5 ? smoothstep(4.6 + 2.2 * wide, .6, back) : smoothstep(2.2 + 3.4 * wide, .2, back);
    float flick = .86 + .14 * noise3(vec3(t * 21., layer * 5., 0.));
    vec3 c;
    float i, cover;
    if (layer < .5) {
        /* Bow shock: almost invisible face-on, a crisp line at its edge, hottest where it stagnates. */
        float line = rim * (.55 + .7 * stream) * tail;
        float temp = clamp(nose * .95 + rim * .28 * tail + stream * .10 - back * .045, 0., 1.);
        c = mix(vec3(.66, .84, 1.), plasma(temp), sonic);
        c = mix(c, vec3(.55, .62, 1.), smoothstep(1.4, 4.2, back) * .75 * sonic);
        i = line * 1.5 + nose * (.18 + .55 * rim) * (.7 + wide) + nose * nose * .35;
        cover = .10;
    } else {
        /* Sheath: tongues of fire peeling back off the fists and shoulders. */
        float tongue = smoothstep(.34, .80, wide * .75 + fine * .42 - back * .085) * tail;
        float temp = clamp(nose * .75 + tongue * .62 - back * .10 + (fine - .5) * .22, 0., 1.);
        c = mix(vec3(.74, .87, 1.) * .5, plasma(temp), smoothstep(.15, .8, sonic));
        i = (tongue * (.45 + .8 * stream) * (.45 + .75 * rim) + nose * .30) * mix(.35, 1.25, sonic);
        cover = .22;
    }
    i *= Params.y * flick * nearFade(1.2) * soft(.35);
    fragColor = vec4(c * i * 1.5, clamp(i * cover, 0., .5));
}
