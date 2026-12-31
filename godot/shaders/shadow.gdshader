shader_type canvas_item;
render_mode unshaded, blend_premul_alpha;
// Розмитий силует бійців, покладений на підлогу.
uniform vec4 tone = vec4(0.028, 0.006, 0.045, 0.62);

void fragment() {
	vec2 d = TEXTURE_PIXEL_SIZE * 1.1;
	float a = texture(TEXTURE, UV).a * 0.25;
	for (int i = -1; i <= 1; i += 2) {
		a += (texture(TEXTURE, UV + vec2(d.x * float(i), 0.0)).a + texture(TEXTURE, UV + vec2(0.0, d.y * float(i))).a) * 0.125;
		a += (texture(TEXTURE, UV + d * vec2(float(i), 1.0)).a + texture(TEXTURE, UV + d * vec2(float(i), -1.0)).a) * 0.0625;
	}
	COLOR = tone * a;
}
