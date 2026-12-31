@tool
class_name JewelBox
extends StyleBox
## Рамка «Аметист і золото»: гладкий перелив, золотий край, за бажання кутові прикраси.
## Малюється фігурами, тому чітка на будь-якому екрані.

@export var fill := PackedColorArray([Color("39194f"), Color("241036"), Color("161022")])
@export var edge := PackedColorArray([Color("987156"), Color("6d338e"), Color("987156")])
@export var edge_width := 1.5
@export var radius := 16.0
## Радіус правих кутів; -1 — такий самий, як ліворуч.
@export var right := -1.0
@export var corners := false
## Світла смуга під верхнім краєм.
@export var gloss := 0.0

const ARC := 6


static func _mix(stops: PackedColorArray, u: float) -> Color:
	var x := clampf(u, 0, 1) * (stops.size() - 1)
	var i := mini(int(x), stops.size() - 2) if stops.size() > 1 else 0
	return stops[0] if stops.size() == 1 else stops[i].lerp(stops[i + 1], x - i)


func _draw(item: RID, rect: Rect2) -> void:
	var top := minf(rect.size.x, rect.size.y) / 2
	var r := minf(radius, top)
	var r2 := minf(right, top) if right >= 0 else r
	var rows := PackedFloat32Array()
	for q: float in [r, r2]:
		for i in ARC + 1:
			rows.append(q - q * cos(PI / 2 * i / ARC))
			rows.append(rect.size.y - (q - q * cos(PI / 2 * i / ARC)))
	for i in range(1, fill.size() - 1):
		rows.append(rect.size.y * i / (fill.size() - 1))
	rows.sort()
	var levels := PackedVector3Array()
	for y in rows:
		if levels and y - levels[-1].z < .01:
			continue
		levels.append(Vector3(_inset(y, rect.size.y, r), _inset(y, rect.size.y, r2), y))
	var points := PackedVector2Array()
	var colors := PackedColorArray()
	var index := PackedInt32Array()
	for i in levels.size():
		var q := levels[i]
		var c := _mix(fill, q.z / maxf(rect.size.y, 1))
		if gloss > 0:
			c = c.lerp(Color(1, 1, 1, c.a), gloss * maxf(0, 1 - q.z / maxf(rect.size.y * .45, 1)))
		points.append(rect.position + Vector2(q.x, q.z))
		points.append(rect.position + Vector2(rect.size.x - q.y, q.z))
		colors.append(c)
		colors.append(c)
		if i > 0:
			var k := i * 2
			index.append_array([k - 2, k - 1, k, k - 1, k + 1, k])
	RenderingServer.canvas_item_add_triangle_array(item, index, points, colors)
	if edge_width <= 0:
		return
	var line := PackedVector2Array()
	var ink := PackedColorArray()
	var half := edge_width / 2
	var box := rect.grow(-half)
	for k in 4:
		var rr := maxf(0, (r2 if k in [1, 2] else r) - half)
		var c: Vector2 = [box.position + Vector2(rr, rr), Vector2(box.end.x - rr, box.position.y + rr), box.end - Vector2(rr, rr), Vector2(box.position.x + rr, box.end.y - rr)][k]
		for i in ARC + 1:
			line.append(c + Vector2.from_angle(PI + PI / 2 * (k + float(i) / ARC)) * rr)
	line.append(line[0])
	for p in line:
		var u := (p - rect.position) / rect.size.max(Vector2.ONE)
		ink.append(_mix(edge, (u.x + u.y) / 2))
	RenderingServer.canvas_item_add_polyline(item, line, ink, edge_width, true)
	if corners and rect.size.x > 90 and rect.size.y > 66:
		_ornaments(item, rect)


## Наскільки заокруглення відступає від краю на висоті y.
static func _inset(y: float, tall: float, r: float) -> float:
	var d := maxf(r - y, y - (tall - r))
	return 0.0 if d <= 0 else r - sqrt(maxf(0, r * r - d * d))


func _ornaments(item: RID, rect: Rect2) -> void:
	var gold := PackedColorArray([Color("d6a957")])
	for sx: int in [1, -1]:
		for sy: int in [1, -1]:
			var at := Vector2(rect.position.x + 9 if sx == 1 else rect.end.x - 9, rect.position.y + 9 if sy == 1 else rect.end.y - 9)
			var s := Vector2(sx, sy) * 15
			RenderingServer.canvas_item_add_polyline(item, PackedVector2Array([at + s * Vector2(1, 0), at + s * Vector2(.38, 0),
				at + s * Vector2(0, .38), at + s * Vector2(0, 1)]), gold, 1.5, true)
