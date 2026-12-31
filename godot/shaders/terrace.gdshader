shader_type canvas_item;
render_mode unshaded;
// Панорама тераси: денна й нічна картини, світло за годиною, вітер у листі та прапорі.
uniform sampler2D night : filter_linear_mipmap;
uniform sampler2D wind : filter_linear;
uniform float light = 1.0;
uniform float gold = 0.0;
uniform float violet = 0.0;
uniform float gust = 0.5;
uniform float clock = 0.0;
uniform float dim = 1.0;

void fragment() {
	vec3 w = texture(wind, UV).rgb;
	vec2 leaf = vec2(sin(clock * 1.9 + UV.x * 61.0 + UV.y * 23.0), 0.7 * cos(clock * 2.3 + UV.y * 71.0 - UV.x * 17.0));
	float cloth = sin(clock * 1.25 + UV.y * 9.0) + 0.45 * sin(clock * 2.6 + UV.y * 19.0);
	vec2 at = UV + leaf * w.r * (0.0004 + 0.0012 * gust) + vec2(cloth * w.g * (0.0006 + 0.0022 * gust), 0.0);
	float day = smoothstep(0.215, 0.285, light);
	vec3 c = day > 0.0 ? texture(TEXTURE, at).rgb : vec3(0.0);
	float sky = 1.0 - smoothstep(0.25, 0.75, UV.y);
	vec3 low = mix(vec3(0.55, 0.52, 0.80), vec3(1.0), smoothstep(0.2, 0.8, light));
	c *= mix(low, vec3(1.13, 0.93, 0.70), gold * 0.72);
	c += vec3(0.20, 0.085, 0.0) * gold * (0.35 + 0.65 * sky) * c.r;
	c = mix(c, c * vec3(1.02, 0.82, 1.16), violet * 0.7);
	if (day < 1.0) {
		vec3 n = texture(night, at).rgb;
		n *= mix(vec3(1.0), vec3(1.10, 1.02, 1.16), violet);
		n += vec3(0.055, 0.040, 0.085) * smoothstep(0.0, 0.25, light);
		c = mix(n, c, day);
	}
	COLOR = vec4(c * dim, 1.0);
}
