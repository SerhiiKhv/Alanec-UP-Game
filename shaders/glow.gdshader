shader_type canvas_item;
render_mode unshaded, blend_add;
// Світло, що ледь мерехтить, як від свічки. У кожного джерела свій ритм.
uniform float halo = 0.34;
uniform float core = 0.4;
uniform float flicker = 0.2;
varying float seed;
varying vec4 tone;

void vertex() {
	tone = COLOR;
	seed = MODEL_MATRIX[3].x * 0.37 + MODEL_MATRIX[3].y * 0.21;
}

void fragment() {
	float r = length(UV * 2.0 - 1.0);
	float far = pow(max(0.0, 1.0 - r), 2.0) * halo;
	float near = pow(max(0.0, 1.0 - r * 3.0), 2.0) * core;
	float beat = 1.0 - flicker * (0.5 - 0.5 * sin(5.3 * TIME + seed) * 0.6 - 0.32 * sin(9.7 * TIME + seed * 2.0));
	COLOR = vec4(tone.rgb * far + mix(tone.rgb, vec3(1.0), 0.4) * near, 1.0) * beat;
	COLOR.a = tone.a;
}
