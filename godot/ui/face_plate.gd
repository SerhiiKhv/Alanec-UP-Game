class_name FacePlate
extends Control
## Портрет, обрізаний за колом або м'яким квадратом, із золотим краєм.

var picture: Texture2D:
	set(v):
		picture = v
		queue_redraw()
var round_frame := false


func _init() -> void:
	mouse_filter = MOUSE_FILTER_IGNORE


func _draw() -> void:
	if picture == null:
		return
	var r := minf(size.x, size.y) / 2 if round_frame else 14.0
	var points := PackedVector2Array()
	var box := Rect2(Vector2.ZERO, size)
	for k in 4:
		var c: Vector2 = [Vector2(r, r), Vector2(size.x - r, r), size - Vector2(r, r), Vector2(r, size.y - r)][k]
		for i in 13:
			points.append(c + Vector2.from_angle(PI + PI / 2 * (k + i / 12.0)) * r)
	var uv := PackedVector2Array()
	var part := picture as AtlasTexture
	for p in points:
		uv.append((part.region.position + p / size * part.region.size) / part.atlas.get_size() if part else p / size)
	draw_colored_polygon(points, Color("522565"))
	draw_colored_polygon(points, Color.WHITE, uv, picture)
	points.append(points[0])
	var ink := PackedColorArray()
	for p in points:
		var u := (p.x / size.x + p.y / size.y) / 2
		ink.append(JewelBox._mix(PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD]), u))
	draw_polyline_colors(points, ink, 2.4, true)
