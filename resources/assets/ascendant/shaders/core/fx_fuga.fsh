#version 150
#moj_import <ascendant:fx.glsl>

/* An arrow made of nothing but fire. uv.x 0 at the end of the wake .. 1 just past the point, uv.y -1..1.
   Params: time, power, seed, 0 held on the string .. 1 in flight */
uniform vec4 Params;
/* Length over half-width, so that nothing is stretched. */
uniform float Aspect;

void main() {
    float t = Params.x, fly = Params.w, run = mix(5., 13., fly);
    /* In half-widths, the point of the arrow at the origin and the tail at minus x. */
    vec2 p = vec2((uv.x - 1.) * Aspect + .45, uv.y);
    float room = Aspect - .45, back = max(0., -p.x), k = clamp(back / room, 0., 1.);
    /* Everything is carried backward and wavers more the further it gets from the point. */
    vec3 f1 = vec3(p.x * .55 + t * run * .55, p.y * 1.3, Params.z + t * 1.1);
    vec2 bend = vec2(fbm(f1, 3), fbm(f1 + 17., 3)) - .47;
    float loose = smoothstep(.1, 4.5, back);
    vec2 q = p + bend * vec2(.7, .75) * loose;
    float y = abs(q.y);
    /* Head: a long narrow blade, its two barbs drawn out behind it into tails of flame. */
    float h = back / 2.1, blade = .30 * pow(clamp(h, 0., 1.), .85);
    float notch = .46 * smoothstep(.86, 1.75, h), tail = blade + .20 * smoothstep(.7, 1.7, h);
    float head = max(y - tail, notch - y) + .30 * smoothstep(1.2, 2.3, h);
    /* Shaft: a white-hot line that frays at the end. */
    float end = room * mix(.92, .62, fly), shaft = y - .085 * smoothstep(end, end * .35, back) * smoothstep(.0, 1.6, back) * (1. + .5 * bend.x) + .14 * smoothstep(end * .55, end, back);
    float solid = p.x > 0. ? length(p) + .03 : min(head, shaft);
    /* Flame: ragged licks streaming off both. */
    float n = fbm(vec3(q.x * .95 + t * run, q.y * 2.6 + bend.y * 2., Params.z + t * 1.4), 4);
    float lick = ridge(vec3(q.x * .50 + t * run * .72, q.y * 2.0 + bend.y * 2.6, Params.z + 4. + t * .9), 4);
    float girth = (.10 + .52 * smoothstep(0., 2.6, back)) * mix(1., mix(.30, .55, fly), smoothstep(.45, 1., k)) * (.30 + 1.35 * n);
    float body = 1. - y / max(.02, girth);
    float flame = clamp(body * 1.5 + (lick - .46) * 2.3 * smoothstep(-1.1, .5, body), 0., 1.);
    flame *= smoothstep(1., .62, k + (n - .5) * .9 - (lick - .5) * .35) * smoothstep(.02, -.25, p.x) * smoothstep(1., .80, abs(uv.y));
    /* Hottest at the surface of the arrow and along each lick; dark red where it lets go. */
    float hot = exp(-max(solid, 0.) * 11.), heat = clamp(flame * (.36 + .62 * pow(lick, 1.4)) + hot * .55 * (1. - .4 * k), 0., 1.25);
    vec3 c = mix(vec3(.50, .015, .0), vec3(1., .15, .005), smoothstep(.10, .42, heat));
    c = mix(c, vec3(1.15, .47, .03), smoothstep(.36, .70, heat));
    c = mix(c, vec3(1.5, 1.05, .42), smoothstep(.68, 1.08, heat));
    float core = smoothstep(.05, -.06, solid);
    c = mix(c, mix(vec3(1.3, .74, .16), vec3(2.2, 1.9, 1.25), clamp(smoothstep(-.06, -.015, solid) + smoothstep(.95, .1, h) * .8 + exp(-y * 16.), 0., 1.)), core * (1. - .55 * smoothstep(.25, .9, k)));
    float cover = clamp(smoothstep(.02, .34, flame) + core + hot * .55, 0., 1.);
    c *= cover;
    /* Light it throws on the air, and the shock standing off the point in flight. */
    c += vec3(1., .22, .02) * exp(-max(0., y - girth * .5) * 4.2) * .22 * (1. - k) * smoothstep(.35, -.3, p.x) * smoothstep(1., .55, abs(uv.y));
    c += vec3(1., .62, .26) * exp(-abs(p.x + 1.7 * p.y * p.y - .13) * 24.) * fly * smoothstep(.75, .0, abs(p.y)) * .55;
    float v = Params.y * vColor.a * soft(.2) * nearFade(.45) * smoothstep(0., .05, uv.x);
    fragColor = vec4(c * v, cover * .94 * min(1., v));
}
