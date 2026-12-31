shader_type canvas_item;
// Тінь: поли плаща хвилюються що далі від грудей, то сильніше.
#include "res://shaders/figure.gdshaderinc"

uniform float clock = 0.0;
uniform vec2 chest = vec2(185.0, 130.0);

void vertex() {
	paint = COLOR;
	vec2 p = UV / TEXTURE_PIXEL_SIZE;
	float d = length(vec2(p.x - chest.x, (p.y - chest.y) * 0.9));
	// Лезо лежить на аркуші нижче за плащ і лишається жорстким.
	float w = smoothstep(75.0, 430.0, d) * smoothstep(118.0, 215.0, p.x + (p.y - 130.0) * 0.55) * step(p.y, 602.0);
	VERTEX += w * vec2(30.0 * sin(clock * 2.3 - d * 0.017) + 12.0 * sin(clock * 3.7 - d * 0.031 + p.y * 0.01),
			23.0 * cos(clock * 2.0 - d * 0.015 + 1.0) + 8.0 * sin(clock * 4.1 - d * 0.03));
}

void fragment() {
	vec3 n;
	COLOR = lit(texture(TEXTURE, UV), paint, UV, dFdx(UV) / TEXTURE_PIXEL_SIZE, surface, n);
	NORMAL = n;
}
