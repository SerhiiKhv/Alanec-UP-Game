shader_type canvas_item;
render_mode unshaded, blend_premul_alpha;
// Язик полум'я для місць: чаші, каміни, смолоскипи.
uniform vec3 hot : source_color = vec3(1.0, 0.86, 0.50);
uniform vec3 body : source_color = vec3(1.0, 0.48, 0.11);
uniform vec3 edge : source_color = vec3(0.45, 0.06, 0.02);
uniform float power = 0.72;
uniform sampler2D noise : filter_linear, repeat_enable;
varying float seed;
varying vec4 tone;

float n1(vec2 p) {
	return textureLod(noise, p, 0.0).r;
}

void vertex() {
	tone = COLOR;
	seed = fract(MODEL_MATRIX[3].x * 0.0137 + MODEL_MATRIX[3].y * 0.0071) * 7.0;
}

void fragment() {
	vec2 x = UV * 2.0 - 1.0;
	float up = (1.0 - x.y) * 0.5;
	vec2 p = vec2(x.x * 0.20 + seed, x.y * 0.26 + TIME * 0.85 + seed);
	float w = n1(p) * 0.64 + n1(p * 2.13 + 0.37) * 0.36;
	float w2 = n1(vec2(x.x * 0.42 + seed * 2.0, x.y * 0.50 + TIME * 1.5));
	float side = x.x + (w - 0.5) * up * 1.7;
	float wide = mix(0.58, 0.05, pow(up, 0.8)) * (0.55 + w2 * 0.8) * sqrt(smoothstep(0.0, 0.42, up)) + 0.001;
	float m = (1.0 - smoothstep(0.20, 1.05, abs(side) / wide)) * smoothstep(0.02, 0.26, up) * (1.0 - smoothstep(0.50, 0.98, up + (0.5 - w2) * 0.75));
	float h = m * (1.12 - up * 1.05);
	float o = smoothstep(0.03, 0.40, m);
	vec3 c = mix(mix(edge, body, smoothstep(0.10, 0.46, h)), hot, smoothstep(0.60, 0.98, h));
	COLOR = vec4(c * o, o * 0.38) * power * tone.a;
}
