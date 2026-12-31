shader_type canvas_item;
// Бійці: малюнок, загальне світло сцени й джерела PointLight2D по карті поверхні.
// COLOR вершини: rg = поворот шару, b = яскравість, a = непрозорість (див. FigureMesh).

uniform sampler2D surface : filter_linear_mipmap;
uniform vec3 ambient = vec3(1.0);
uniform vec3 tint : source_color = vec3(1.0);
uniform float flash = 0.0;
uniform vec3 flash_color = vec3(1.0, 0.93, 0.8);
uniform float glow = 0.0;
uniform vec3 glow_color = vec3(1.0, 0.42, 0.08);
uniform float frost = 0.0;
uniform vec3 frost_color = vec3(0.62, 0.88, 1.15);
uniform float dissolve = 0.0;

varying vec4 pack;

float grain(vec2 x) {
	x = floor(x);
	return fract(sin(dot(x, vec2(12.98, 78.23))) * 43758.5);
}

void vertex() {
	pack = COLOR;
}

void fragment() {
	vec4 c = texture(TEXTURE, UV);
	vec3 base = c.rgb * pack.b;
	vec2 dir = pack.rg * 2.0 - 1.0;
	vec3 n = texture(surface, UV).xyz * 2.0 - 1.0;
	NORMAL = normalize(vec3(n.x * dir.x - n.y * dir.y, n.x * dir.y + n.y * dir.x, n.z + 0.001));
	base = mix(base, (dot(base, vec3(0.3, 0.59, 0.11)) * 1.25 + 0.10) * frost_color, frost);
	vec3 o = base * ambient * tint;
	float hot = glow_color.r > glow_color.b
			? clamp((c.r - c.b * 1.5 - 0.2) * 2.0, 0.0, 1.0)
			: clamp((c.g - c.r * 1.35 - 0.03) * 5.0, 0.0, 1.0);
	o += hot * glow * glow_color;
	o = mix(o, flash_color, flash);
	float a = c.a * pack.a;
	if (dissolve > 0.0) {
		float z = grain(UV * 430.0);
		if (z < dissolve) {
			a = 0.0;
		} else if (z < dissolve + 0.08) {
			o += glow_color;
		}
	}
	float m = max(o.r, max(o.g, o.b));
	if (m > 0.68) {
		o *= (0.68 + 0.32 * (1.0 - exp((0.68 - m) / 0.5))) / m;
	}
	COLOR = vec4(o, a);
}

void light() {
	vec4 c = texture(TEXTURE, UV);
	float e = max(dot(NORMAL, LIGHT_DIRECTION) * 0.85 + 0.15, 0.0);
	float rim = pow(1.0 - max(NORMAL.z, 0.0), 2.0) * max(dot(normalize(NORMAL.xy + 0.0001), LIGHT_DIRECTION.xy), 0.0);
	vec3 add = LIGHT_COLOR.rgb * LIGHT_ENERGY * (c.rgb * pack.b * e * 1.7 + rim * 0.55) * (1.0 - flash);
	// М'яка межа: навіть кілька джерел разом не роблять постать білою плямою.
	LIGHT = vec4(add / (1.0 + max(add.r, max(add.g, add.b)) * 0.7), 1.0);
}
