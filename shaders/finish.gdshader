shader_type canvas_item;
render_mode unshaded, blend_disabled;
// Останній прохід: ударна хвиля, сяйво яскравих місць, віньєтка, почервоніння неба.
uniform sampler2D screen : hint_screen_texture, filter_linear_mipmap, repeat_disable;
uniform vec4 ring_a = vec4(0.0);
uniform vec4 ring_b = vec4(0.0);
uniform float glow = 0.62;
uniform float red = 0.0;
uniform vec3 wash = vec3(0.0);

vec2 push(vec2 at, vec4 ring) {
	vec2 aspect = vec2(13.0 / 6.0, 1.0);
	vec2 d = (at - ring.xy) * aspect;
	float r = length(d) + 0.0001;
	float e = (r - ring.z) / 0.055;
	return d / r / aspect * ring.w * exp(-e * e) * e;
}

vec3 bright(vec2 at, float lod) {
	vec3 c = textureLod(screen, at, lod).rgb;
	return c * smoothstep(0.50, 1.0, max(c.r, max(c.g, c.b)));
}

void fragment() {
	vec2 at = SCREEN_UV - push(SCREEN_UV, ring_a) - push(SCREEN_UV, ring_b);
	vec3 c = textureLod(screen, at, 0.0).rgb;
	c += (bright(at, 3.0) + bright(at, 4.0) + bright(at, 5.0)) * 0.32 * glow;
	vec2 v = (SCREEN_UV - vec2(0.5, 0.48)) * vec2(1.25, 1.0);
	float z = dot(v, v);
	c *= 1.0 - smoothstep(0.12, 0.62, z) * 0.72;
	c = mix(c, c * vec3(1.35, 0.55, 0.5), red * smoothstep(0.06, 0.4, z));
	c += wash;
	c /= 1.0 + max(max(c.r, max(c.g, c.b)) - 1.0, 0.0) * 0.55;
	COLOR = vec4(c, 1.0);
}
