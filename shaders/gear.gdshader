shader_type canvas_item;
// Класові речі: фіалкові акценти зсуваються до кольору класу, метал лишається металом.
uniform float shift = 0.0;
uniform bool steel = false;

void fragment() {
	vec4 t = texture(TEXTURE, UV);
	vec3 c = t.rgb;
	if (steel) {
		c = c * vec3(0.98, 1.10, 1.19) + vec3(0.0, 0.024, 0.059);
	} else if (shift != 0.0) {
		float a = cos(shift);
		float b = sin(shift);
		vec3 turned = vec3(
			dot(c, vec3(0.213 + a * 0.787 - b * 0.213, 0.715 - a * 0.715 - b * 0.715, 0.072 - a * 0.072 + b * 0.928)),
			dot(c, vec3(0.213 - a * 0.213 + b * 0.143, 0.715 + a * 0.285 + b * 0.140, 0.072 - a * 0.072 - b * 0.283)),
			dot(c, vec3(0.213 - a * 0.213 - b * 0.787, 0.715 - a * 0.715 + b * 0.715, 0.072 + a * 0.928 + b * 0.072)));
		c = clamp(mix(c, turned, 0.85), 0.0, 1.0);
	}
	COLOR = vec4(c, t.a) * COLOR;
}
