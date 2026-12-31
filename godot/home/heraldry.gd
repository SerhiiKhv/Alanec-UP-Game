class_name Heraldry
extends Node2D
## Тринога з вимпелами на поручні тераси. Вимпели даються за перемогу, експедицію та ідеальний день.

const RODS := [6, 148, 287]

var valley: Valley
var _art := Ui.tex("terrace_regalia")


## Номери здобутих вимпелів.
static func earned() -> Array:
	var w: Dictionary = Game.world.w
	var own := [Realm.has_trophy(w, 0), Realm.has_trophy(w, 1), Game.fields.perfectDays > 0]
	return range(3).filter(func(i: int) -> bool: return own[i])


func _process(_dt: float) -> void:
	queue_redraw()


func _draw() -> void:
	var flags := earned()
	if flags.is_empty() or valley == null:
		return
	var tint := Color("dcb8ff").lerp(Tone.IVORY, valley.air.light)
	var shade := Color(.055, .025, .09)
	draw_set_transform(Vector2(1010, 493), 0, Vector2(1, .115))
	draw_circle(Vector2.ZERO, 52, Color(shade, .27), true, -1, true)
	draw_set_transform(Vector2.ZERO)
	draw_texture_rect_region(_art, Rect2(965, 333, 110, 166), Rect2(444, 12, 324, 490), tint)
	for i in flags.size():
		var dx := (i - (flags.size() - 1) * .5) * 70
		var part := Rect2(RODS[flags[i]], 54, 139, 407)
		var t := valley._t
		draw_set_transform(Vector2(968 + dx, 507 + .046 * dx), deg_to_rad(valley.air.breeze(t) * (1.2 + 1.5 * sin(t * 2.3 - i * .61))))
		draw_texture_rect_region(_art, Rect2(-29, -2, 65, 127), part, Color(shade, .41))
		draw_texture_rect_region(_art, Rect2(-32, -5, 65, 127), part, tint)
	draw_set_transform(Vector2.ZERO)
