shader_type canvas_item;
render_mode unshaded;
varying float fade;

void vertex() {
	fade = COLOR.a;
}

void fragment() {
	COLOR = vec4(1.0, 1.0, 1.0, texture(TEXTURE, UV).a * fade);
}
