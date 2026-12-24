#version 150
#moj_import <ascendant:backdrop.glsl>

/* Two forces and the thing they make. */
vec3 theme(vec2 p, float t) {
    vec3 d = normalize(vec3(p, 1.1));
    float w = fbm(d * 2.2 + vec3(0., 0., t * .02), 3);
    vec3 c = vec3(.012, .012, .035) + vec3(.07, .06, .30) * pow(fbm(d * 2.6 + w * 1.7, 4), 2.) * 1.8;
    vec3 q = d * 60., i = floor(q);
    c += vec3(.85, .92, 1.) * step(hash31(i), .035) * smoothstep(.35, 0., length(fract(q) - .5)) * (.5 + .5 * sin(t * 2. + hash31(i + 2.) * 40.));
    float orbit = .52 + .03 * sin(t * .5);
    vec2 b = p - vec2(-cos(t * .22) * orbit, sin(t * .22) * .13), r = p - vec2(cos(t * .22) * orbit, -sin(t * .22) * .13);
    float lb = length(b), lr = length(r);
    float ab = atan(b.y, b.x), ar = atan(r.y, r.x);
    c += vec3(.08, .38, 1.) * (exp(-lb * 5.) * 1.2 + pow(ridge(vec3(cos(ab + .4 / (lb + .1) + t), sin(ab + .4 / (lb + .1) + t), lb * 4.), 3), 4.) * exp(-lb * 4.6) * 4.) + vec3(.8, .95, 1.) * exp(-lb * lb * 420.);
    c += vec3(1., .07, .10) * (exp(-lr * 5.) * 1.2 + pow(ridge(vec3(cos(ar), sin(ar), lr * 4. - t * 1.4), 3), 4.) * exp(-lr * 4.6) * 4.) + vec3(1., .88, .8) * exp(-lr * lr * 420.);
    float a = atan(p.y, p.x), l = length(p);
    c += vec3(.50, .12, 1.) * pow(ridge(vec3(cos(a) * 1.4, sin(a) * 1.4, l * 2.2 - t * .35), 4), 5.) * 2.2 * exp(-l * 2.1);
    return c;
}
