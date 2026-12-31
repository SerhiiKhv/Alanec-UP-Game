shader_type canvas_item;
render_mode blend_add;
// Малюнок на чорному: темне тло зникає, світле лягає сяйвом.

void fragment() {
	vec4 c = texture(TEXTURE, UV);
	COLOR = vec4(max(c.rgb - .09, vec3(0.0)) * 1.12, COLOR.a);
}
