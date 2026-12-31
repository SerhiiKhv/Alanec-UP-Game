shader_type canvas_item;
// Ворог із намальованих поз: плащ, волосся й поли колишуться прямо на малюнку.
#include "res://shaders/figure.gdshaderinc"

uniform float clock = 0.0;
// Ноги нинішньої пози в клітинці та її зріст.
uniform vec3 foot = vec3(178.0, 351.0, 348.0);
// Тканина відстає від руху.
uniform float drag = 0.0;
const vec2 CELLS = vec2(3.0, 2.0);

void vertex() {
	paint = COLOR;
}

void fragment() {
	vec2 size = 1.0 / TEXTURE_PIXEL_SIZE / CELLS;
	vec2 cell = floor(UV * CELLS);
	vec2 p = (UV * CELLS - cell) * size;
	float up = max(0.0, (foot.y - p.y) / foot.z);
	float side = smoothstep(18.0, 150.0, p.x - foot.x) * smoothstep(-0.02, 0.22, up);
	vec2 move = side * vec2(8.0 * sin(clock * 2.5 - p.x * 0.034 + up * 3.0) + 3.5 * sin(clock * 4.3 - p.y * 0.04) + drag * 0.8,
			7.0 * cos(clock * 2.1 - p.x * 0.03) - abs(drag) * 0.12);
	move.x += (1.0 - smoothstep(0.12, 0.42, up)) * smoothstep(0.02, 0.1, up) * 3.4 * sin(clock * 2.2 + p.x * 0.05);
	vec2 at = p - move;
	vec2 inside = step(vec2(1.0), at) * step(at, size - 1.0);
	vec2 uv = (cell + at / size) / CELLS;
	vec3 n;
	COLOR = lit(texture(TEXTURE, uv) * vec4(1.0, 1.0, 1.0, inside.x * inside.y), paint, uv, dFdx(UV) / TEXTURE_PIXEL_SIZE, surface, n);
	NORMAL = n;
}
