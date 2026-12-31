shader_type canvas_item;
// Крамар дихає й ледь похитується: малюнок м'яко зсувається лише біля його постаті.
uniform vec2 middle = vec2(0.5, 0.40);
uniform vec2 reach = vec2(0.17, 0.34);
uniform float counter = 0.72;

void fragment() {
	vec2 d = (UV - middle) / reach;
	float m = smoothstep(1.0, 0.25, length(d)) * smoothstep(counter, counter - 0.22, UV.y);
	float t = TIME;
	float high = clamp((counter - UV.y) / counter, 0.0, 1.0);
	vec2 px = TEXTURE_PIXEL_SIZE;
	vec2 off = vec2((sin(t * 0.71) + 0.4 * sin(t * 1.37)) * 3.4 * high, sin(t * 1.55) * 2.6) * px;
	off.x += (UV.x - middle.x) * sin(t * 1.55) * 0.012;
	COLOR = texture(TEXTURE, UV + off * m) * COLOR;
}
