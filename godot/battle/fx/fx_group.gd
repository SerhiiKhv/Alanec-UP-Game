class_name FxGroup
extends Node2D
## Один шар ефектів сцени. Порядок усередині: темне, предмети, полум'я, світло, верх.

const RAMP := {
	"fire": [Color(1, .95, .72), Color(1, .52, .10), Color(.50, .07, .02)],
	"ice": [Color(.92, 1, 1), Color(.35, .78, 1), Color(.04, .20, .52)],
	"torch": [Color(1, .86, .50), Color(1, .48, .11), Color(.45, .06, .02)],
	"sun": [Color(1, 1, .9), Color(1, .84, .36), Color(.55, .28, .03)],
	"dark": [Color(.95, .8, 1), Color(.58, .2, .95), Color(.16, .02, .32)],
	"venom": [Color(.95, 1, .75), Color(.45, .85, .15), Color(.06, .28, .03)],
	"arcane": [Color(1, .92, 1), Color(.85, .45, 1), Color(.3, .05, .45)],
}

static var _mask: ShaderMaterial
static var _paint: ShaderMaterial
static var _fire := {}
static var _textures := {}

var _parts := {}
var _ranks := {}


static func tex(name: String) -> Texture2D:
	if not _textures.has(name):
		_textures[name] = load("res://battle/fx/tex/%s.png" % name)
	return _textures[name]


static func tick(clock: float) -> void:
	for n: String in _fire:
		_fire[n].set_shader_parameter(&"clock", fmod(clock, 97.0))


static func _effect(mask: bool) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load("res://shaders/effect.gdshader")
	m.set_shader_parameter(&"mask", mask)
	return m


static func _flame(ramp: String) -> ShaderMaterial:
	if not _fire.has(ramp):
		var m := ShaderMaterial.new()
		m.shader = load("res://shaders/fire.gdshader")
		m.set_shader_parameter(&"noise", tex("noise"))
		m.set_shader_parameter(&"hot", RAMP[ramp][0])
		m.set_shader_parameter(&"body", RAMP[ramp][1])
		m.set_shader_parameter(&"edge", RAMP[ramp][2])
		_fire[ramp] = m
	return _fire[ramp]


func _part(rank: int, name: String, make: Callable) -> Node2D:
	var key := "%d/%s" % [rank, name]
	if not _parts.has(key):
		if _mask == null:
			_mask = _effect(true)
			_paint = _effect(false)
		var node: Node2D = make.call()
		_parts[key] = node
		_ranks[node] = rank
		add_child(node)
		var i := 0
		while i < get_child_count() - 1 and _ranks[get_child(i)] <= rank:
			i += 1
		move_child(node, i)
	return _parts[key]


## Дим, сажа, тінь: альфа кольору закриває те, що позаду.
func dark(name: String) -> FxBatch:
	return _part(0, name, func() -> FxBatch: return FxBatch.new(tex(name), _mask))


## Предмети з власним малюнком: лід, каміння, тріщини.
func solid(name: String) -> FxBatch:
	return _part(1, name, func() -> FxBatch: return FxBatch.new(tex(name), _paint))


func fire(ramp: String) -> FxBatch:
	return _part(2, ramp, func() -> FxBatch: return FxBatch.new(tex("noise"), _flame(ramp)))


## Чисте світло: лише додає яскравість.
func light(name: String) -> FxBatch:
	return _part(3, name, func() -> FxBatch: return FxBatch.new(tex(name), _mask))


func ribbon(name: String) -> FxRibbon:
	return _part(3, "ribbon_" + name, func() -> FxRibbon: return FxRibbon.new(tex(name), _mask))


func top(name: String) -> FxBatch:
	return _part(4, name, func() -> FxBatch: return FxBatch.new(tex(name), _paint))


func flame(ramp: String, kind: int, at: Vector2, half: Vector2, angle: float, age: float, grain: float, power: float) -> void:
	fire(ramp).quad(at, half, angle, Color.WHITE, Color(kind, age, grain, power))


func begin() -> void:
	for n: Node in _parts.values():
		n.begin()


func finish() -> void:
	for n: Node in _parts.values():
		n.finish()
