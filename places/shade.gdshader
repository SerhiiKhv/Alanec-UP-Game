shader_type canvas_item;
// Темний край згори й знизу, щоб написи читалися на будь-якій картині.
void fragment() {
	float a = max(smoothstep(.2, 0., UV.y) * .72, smoothstep(.78, 1., UV.y) * .5);
	COLOR = vec4(.06, .03, .1, a);
}
