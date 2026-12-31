class_name Spell
extends RefCounted
## Сценарій закляття. Для нового успадкуй цей клас, додай його в Battle.spells і вибери в Cue.
## Цілі в b.marks, головна b.target, шкода через b.strike(ціль, частка).
## step рухає події, under малює на підлозі, over поверх бійців. t = секунди від початку.

var clip: String
var tint: Color
var length: float
var b: Battle
var _done := {}


func once(key: String, ready: bool) -> bool:
	if ready and not _done.has(key):
		_done[key] = true
		return true
	return false


func step(_t: float, _dt: float) -> void:
	pass


func under(_t: float, _g: FxGroup) -> void:
	pass


func over(_t: float, _g: FxGroup) -> void:
	pass


## Коло рун під героєм.
func hero_rune(g: FxGroup, t: float, radius: float, turn: float, k: float) -> void:
	b.magic.rune_floor(g, b.hero.rig.home + Vector2(8, 2), radius, turn, tint, k)
