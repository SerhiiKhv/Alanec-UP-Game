shader_type canvas_item;
render_mode unshaded, blend_premul_alpha;
// Полум'я. INSTANCE_CUSTOM: x = вид (0 летить уперед, 1 вибух, 2 язик угору), y = вік, z = зерно, w = сила.
uniform vec3 hot = vec3(1.0, 0.95, 0.72);
uniform vec3 body = vec3(1.0, 0.52, 0.10);
uniform vec3 edge = vec3(0.50, 0.07, 0.02);
uniform float clock = 0.0;
uniform sampler2D noise : filter_linear, repeat_enable;
varying vec4 q;
varying vec2 x;

float n1(vec2 p) {
	return textureLod(noise, p, 0.0).r;
}

float fbm(vec2 p) {
	return n1(p) * 0.64 + n1(p * 2.13 + 0.37) * 0.36;
}

void vertex() {
	q = INSTANCE_CUSTOM;
	x = UV * 2.0 - 1.0;
}

void fragment() {
	float age = q.y;
	float sd = q.z;
	float al = q.w;
	if (q.x < 0.5) {
		float b = clamp((0.62 - x.x) / 1.62, 0.0, 1.0);
		float w = fbm(vec2(x.x * 0.30 + clock * 1.55 + sd, x.y * 0.42 + sd));
		float w2 = n1(vec2(x.x * 0.55 + clock * 2.3, x.y * 0.8 + sd * 2.0));
		float y = x.y + (w - 0.5) * b * 1.15;
		float wd = mix(0.52, 0.10, b) * sqrt(clamp((1.0 - x.x) * 2.6, 0.0, 1.0));
		float m = 1.0 - smoothstep(0.30, 1.25, abs(y) / max(wd, 0.02) + (w2 - 0.5) * b * 1.6);
		m *= smoothstep(-1.0, -0.30, x.x + (w - 0.5) * 0.7) * (1.0 - smoothstep(0.82, 1.0, x.x));
		float h = m * (1.12 - b * 0.72) + (w2 - 0.5) * 0.22;
		float o = smoothstep(0.02, 0.42, m);
		vec3 c = mix(mix(edge, body, smoothstep(0.12, 0.55, h)), hot, smoothstep(0.62, 1.0, h));
		COLOR = vec4(c * o, o * 0.42) * al;
	} else if (q.x < 1.5) {
		float r = length(x);
		vec2 e = x * 0.33;
		float w = fbm(e + vec2(sd, sd * 0.7 - age * 0.20));
		float w2 = fbm(e * 1.9 + vec2(sd * 1.7, -age * 0.36));
		float shape = 1.0 - smoothstep(0.50, 0.90, r + (0.5 - w) * 0.95);
		float eat = smoothstep(age * 1.18 - 0.24, age * 1.18 + 0.10, w2 * 0.86 + (1.0 - r) * 0.22);
		float m = shape * eat;
		float h = m * (1.22 - age * 1.75) + (w2 - 0.5) * 0.75 - r * 0.34;
		float o = m * (1.0 - smoothstep(0.72, 1.0, age));
		vec3 smoke = vec3(0.105, 0.07, 0.08) + edge * 0.10 * w2;
		vec3 c = mix(smoke, edge, smoothstep(-0.16, 0.16, h));
		c = mix(mix(c, body, smoothstep(0.12, 0.50, h)), hot, smoothstep(0.58, 1.02, h));
		COLOR = vec4(c * o, o * mix(0.88, 0.52, smoothstep(0.1, 0.7, h))) * al;
	} else {
		float up = (1.0 - x.y) * 0.5;
		float w = fbm(vec2(x.x * 0.20 + sd, x.y * 0.26 + clock * 0.85 + sd));
		float w2 = n1(vec2(x.x * 0.42 + sd * 2.0, x.y * 0.50 + clock * 1.5));
		float side = x.x + (w - 0.5) * up * 1.7;
		float wd = mix(0.58, 0.05, pow(up, 0.8)) * (0.55 + w2 * 0.8) * sqrt(smoothstep(0.0, 0.42, up)) + 0.001;
		float m = (1.0 - smoothstep(0.20, 1.05, abs(side) / wd)) * smoothstep(0.02, 0.26, up) * (1.0 - smoothstep(0.50, 0.98, up + (0.5 - w2) * 0.75));
		float h = m * (1.12 - up * 1.05);
		float o = smoothstep(0.03, 0.40, m);
		vec3 c = mix(mix(edge, body, smoothstep(0.10, 0.46, h)), hot, smoothstep(0.60, 0.98, h));
		COLOR = vec4(c * o, o * 0.38) * al * (1.0 - smoothstep(0.6, 1.0, age));
	}
}
