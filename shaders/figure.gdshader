shader_type canvas_item;
// Герой і голем: жорсткі шари на скелеті.
#include "res://shaders/figure.gdshaderinc"

void vertex() {
	paint = COLOR;
}

void fragment() {
	vec3 n;
	COLOR = lit(texture(TEXTURE, UV), paint, UV, dFdx(UV) / TEXTURE_PIXEL_SIZE, surface, n);
	NORMAL = n;
}
