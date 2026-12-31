shader_type canvas_item;
render_mode unshaded, blend_premul_alpha;
// Ефекти. mask: текстура = яскравість, колір дає екземпляр, а альфа 0 = чисте світло, 1 = фарба.
uniform bool mask = true;
varying vec4 paint;

void vertex() {
	paint = COLOR;
}

void fragment() {
	vec4 c = texture(TEXTURE, UV);
	COLOR = mask ? vec4(paint.rgb * c.r, paint.a * c.r) : vec4(c.rgb * c.a * paint.rgb, c.a * paint.a);
}
