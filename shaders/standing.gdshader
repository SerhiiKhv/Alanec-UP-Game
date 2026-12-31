shader_type canvas_item;
render_mode unshaded;
// Намальована постать дихає, перевалюється й повертає голову. Ступні та зброя стоять на місці.
// Сітка: x від осі ступень у висотах постаті, y 0 (маківка) … 1 (підлога).
uniform float breath = 0.0;
uniform float lean = 0.0;
uniform float hair = 0.0;
uniform float tilt = 0.0;
uniform vec2 neck = vec2(0.03, 0.12);
uniform vec2 cloak = vec2(0.28, 0.69);
uniform float fold[8];
uniform vec3 tint = vec3(1.0);
uniform vec3 fill = vec3(0.0);
uniform vec4 rim = vec4(0.0);

float bend(float part) {
	float at = clamp(part, 0.0, 1.0) * 7.0;
	int i = min(int(at), 6);
	return mix(fold[i], fold[i + 1], at - float(i));
}

void vertex() {
	vec2 p = VERTEX;
	float u = UV.x;
	float y = UV.y;
	float spine = 1.0 - smoothstep(0.22, 0.47, y);
	float pitch = tilt * (1.0 - smoothstep(neck.y - 0.03, neck.y + 0.025, y));
	float part = smoothstep(0.38, 0.86, y) * (1.0 - smoothstep(0.87, 0.97, y));
	float angle = bend(part);
	float turn = pitch * (1.0 - smoothstep(0.061, 0.091, abs(p.x - neck.x)));
	float body = spine * (1.0 - smoothstep(cloak.y, cloak.y + 0.11, u));
	float cloth = 1.0 - smoothstep(cloak.x - 0.16, cloak.x, u);
	float locks = (1.0 - smoothstep(0.05, 0.13, y)) * (1.0 - smoothstep(0.34, 0.48, u));
	float z = part * sin(angle) * 0.075 * cloth + 0.007 * breath * body * smoothstep(0.12, 0.2, y);
	float near = 3.0 / (3.0 - z);
	VERTEX.x = (p.x + (y - 0.39) * lean * body - part * sin(angle) * 0.11 * cloth + hair * locks - (y - neck.y) * turn) * near;
	VERTEX.y = 0.39 + (y - 0.39 - (0.0045 * breath + p.x * lean) * body - part * (1.0 - cos(angle)) * 0.34 * cloth + (p.x - neck.x) * turn) * near;
}

void fragment() {
	vec4 c = texture(TEXTURE, UV);
	float side = clamp(c.a - texture(TEXTURE, UV + vec2(TEXTURE_PIXEL_SIZE.x * rim.a, -TEXTURE_PIXEL_SIZE.y * rim.a * 0.4)).a, 0.0, 1.0);
	COLOR = vec4(c.rgb * tint + fill + rim.rgb * side, c.a);
}
