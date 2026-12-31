shader_type canvas_item;
// Тло арени: темнішає під час заклять і слабше за бійців ловить їхнє світло.
uniform vec3 ambient = vec3(1.0);
uniform float lit = 0.42;
uniform float glow = 0.08;

void fragment() {
	vec4 c = texture(TEXTURE, UV);
	float hot = clamp((c.r - c.b * 1.5 - 0.2) * 2.0, 0.0, 1.0);
	COLOR = vec4(c.rgb * ambient + hot * glow * vec3(1.0, 0.42, 0.08), 1.0);
	NORMAL = vec3(0.0, 0.0, 1.0);
}

void light() {
	vec3 add = LIGHT_COLOR.rgb * LIGHT_ENERGY * lit * texture(TEXTURE, UV).rgb * 1.7 * (LIGHT_DIRECTION.z * 0.55 + 0.45);
	LIGHT = vec4(add / (1.0 + max(add.r, max(add.g, add.b)) * 0.7), 1.0);
}
