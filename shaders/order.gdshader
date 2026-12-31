shader_type canvas_item;
// Малюнок дії м'яко розчиняється до країв кнопки.
void fragment() {
	vec4 c = texture(TEXTURE, UV);
	c.a *= smoothstep(0.62, 0.38, length(UV - 0.5));
	COLOR = c * COLOR;
}
