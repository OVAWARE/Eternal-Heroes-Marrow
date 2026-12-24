#version 150
#moj_import <ascendant:fx.glsl>

/* The bow Fuga is shot from: shards of flame standing up and down out of the fist.
   Params: time, how much of it has grown, seed, kind (0 the bow, uv.x 0..1 from one tip to the other; 1 the string)
   uv.y runs from the string side (-1) to the outside (1). */
uniform vec4 Params;

/* One long thin blade from b to e: x how far outside it, y how deep in, z which of its two faces. */
vec3 shard(vec2 p, vec2 b, vec2 e, float w) {
    vec2 ax = e - b;
    float l = length(ax), u = dot(p - b, ax) / l, v = (p.y - b.y) * ax.x / l - (p.x - b.x) * ax.y / l, h = u / l;
    float girth = w * min(smoothstep(-.02, .22, h), max(0., (1. - h) / .74));
    float d = max(abs(v) - girth, max(-u, u - l));
    return vec3(d, clamp(-d / (w * .55), 0., 1.), step(0., v));
}

void main() {
    float t = Params.x, grown = Params.y, seed = Params.z, s = uv.x * 2. - 1., a = abs(s), id = step(0., s) * 7. + seed;
    float v = vColor.a * soft(.12) * nearFade(.22);
    if (Params.w > .5) {
        float line = exp(-uv.y * uv.y * 30.), run = pow(.5 + .5 * sin(a * 26. - t * 34.), 6.);
        fragColor = vec4((vec3(1., .34, .04) * exp(-uv.y * uv.y * 5.) * .55 + vec3(1.6, 1.1, .5) * line * (.75 + .8 * run)) * v * grown, line * .7 * v * grown);
        return;
    }
    /* Blades fanned out of the fist, a long one for the limb itself and shorter ones breaking off it. */
    vec2 p = vec2(a * 7.4, uv.y * 2.1);
    p.y += (noise3(vec3(a * 5. - t * 4., id, t * 2.)) - .5) * .22 * a;
    float beat = .92 + .08 * sin(t * 7. + id);
    vec3 best = vec3(1.0e3, 0., 0.);
    float which = 0.;
    for (int i = 0; i < 4; i++) {
        vec3 q = i == 0 ? shard(p, vec2(.15, -.05), vec2(7.35, -.10), .46) : i == 1 ? shard(p, vec2(.9, .12), vec2(5.6, 1.10) * vec2(beat, 1.), .34)
               : i == 2 ? shard(p, vec2(.35, .10), vec2(3.1, 1.55) * vec2(1., beat), .30) : shard(p, vec2(.7, -.15), vec2(3.9 * beat, -.95), .20);
        if (q.x < best.x) { best = q; which = float(i); }
    }
    float d = best.x, blade = smoothstep(.04, -.03, d) * step(a, grown);
    /* Flat faces, as if they had been cut out of light: pale on one side of the ridge and orange on the other. */
    vec3 c = mix(vec3(1.05, .30, .02), vec3(1.30, .74, .09), smoothstep(.02, .30, best.y));
    c = mix(c, vec3(1.65, 1.38, .50), smoothstep(.30, .85, best.y) * (1. - .72 * best.z));
    c *= (which == 0. ? 1.05 : .86) * (1. - .16 * best.z);
    c = mix(c, vec3(1.1, .22, .01), smoothstep(.62, 1., a) * .45);
    /* Loose fire streaming off them toward the tips. */
    float away = max(0., d), lick = ridge(vec3(a * 4.2 - t * 2.6, p.y * 1.1 - a * 1.5, id + t * .8), 4), body = 1. - away / (.30 + .45 * (1. - a));
    float flame = clamp(body * 1.05 + (lick - .55) * 2.0 - .30, 0., 1.) * smoothstep(1.02, .78, a) * smoothstep(1., .82, abs(uv.y)) * step(a, grown + .06);
    vec3 fire = mix(vec3(.75, .05, .0), vec3(1.15, .42, .03), smoothstep(.12, .6, flame));
    fire = mix(fire, vec3(1.45, .95, .25), smoothstep(.6, 1., flame));
    float cover = clamp(smoothstep(.03, .38, flame), 0., 1.);
    vec3 col = mix(fire * cover, c, blade);
    float alpha = max(cover * .9, blade);
    /* A white edge where it is still growing, and heat in the air around it. */
    col += vec3(1.8, 1.2, .5) * exp(-abs(a - grown) * 26.) * alpha * step(grown, .995);
    col += vec3(1., .26, .02) * exp(-away * 3.6) * .20 * smoothstep(1., .5, a) * smoothstep(1., .5, abs(uv.y)) * grown;
    fragColor = finite(vec4(col * v, alpha * v));
}
