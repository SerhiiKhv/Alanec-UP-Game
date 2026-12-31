class_name Posed
extends Foe
## Ворог із шести намальованих поз. Доріжка Pose/Sprite:frame в анімації каже, котру показати.
## Тут лише м'який перехід між позами й інерція тіла.

const SWAP := .075

@onready var _sprite: PoseSprite = %Sprite
@onready var _before: PoseSprite = %Before
@onready var _echoes: Array[Node] = $Body/Echoes.get_children()

var _now := 0
var _age := 1.0
var _pop := Spring.new(210, 13)
var _lean := Spring.new(60, 7)
var _cloth := Spring.new(34, 5)
var _last := Vector2.INF


func _live(h: float) -> void:
	if alive() and not playing():
		var calm := &"stance" if charging or stunned else &"idle"
		if player.current_animation != calm:
			player.play(calm, .1)
	if _sprite.frame != _now:
		_before.frame = _now
		_now = _sprite.frame
		_age = 0
		_pop.v += 5.2 if _now == 3 else -3.4
	_age += h
	if h > 0:
		var v := (position.x - _last.x) / h if _last != Vector2.INF else 0.0
		_lean.step(clampf(-v * .03, -34, 34), h)
		_cloth.step(clampf(-v * .05, -70, 70), h)
		_pop.step(0, h)
	_last = position
	var squash := 1 + clampf(_pop.x, -.16, .16)
	body.scale = Vector2(1 / squash, squash)
	body.skew = _lean.x / height
	var mix := Calc.clamp01(_age / SWAP)
	_sprite.position.x = 26 * (1 - mix)
	_sprite.self_modulate.a = minf(1, mix * 1.6)
	_before.visible = mix < 1
	_before.position.x = -26 * mix
	_before.self_modulate.a = minf(1, (1 - mix) / .4)
	for e: PoseSprite in _echoes:
		e.frame = _now


func playing() -> bool:
	return super() and player.current_animation not in [&"stance", &"die"]


func shine() -> float:
	return super() + (.45 + .35 * sin(time * 9) if charging else 0.0)


func apply_look() -> void:
	super()
	look(&"foot", _sprite.foot())
	look(&"drag", _cloth.x)
