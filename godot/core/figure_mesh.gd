class_name FigureMesh
extends RefCounted
## Збирає всю постать в один список трикутників, тож телефон малює її за один виклик.
## Колір вершини несе: r, g = поворот шару (для карти поверхні), b = яскравість, a = непрозорість.

var points := PackedVector2Array()
var uvs := PackedVector2Array()
var colors := PackedColorArray()
var indices := PackedInt32Array()


func clear() -> void:
	points.clear()
	uvs.clear()
	colors.clear()
	indices.clear()


func append(m: FigureMesh) -> void:
	var base := points.size()
	points.append_array(m.points)
	uvs.append_array(m.uvs)
	colors.append_array(m.colors)
	for i in m.indices:
		indices.append(base + i)


## Жорсткий шар.
func part(sheet: Sheet, name: String, m: Transform2D, shade := 1.0, alpha := 1.0) -> void:
	var dir := m.x.normalized()
	quad(sheet, name, m, dir, shade, alpha)


func quad(sheet: Sheet, name: String, m: Transform2D, dir: Vector2, shade := 1.0, alpha := 1.0) -> void:
	var p := sheet.parts[name]
	var base := points.size()
	var a := p.org
	var b := p.org + p.size
	points.append(m * a)
	points.append(m * Vector2(b.x, a.y))
	points.append(m * Vector2(a.x, b.y))
	points.append(m * b)
	var r := Rect2(p.region.position / sheet.size, p.region.size / sheet.size)
	uvs.append(r.position)
	uvs.append(Vector2(r.end.x, r.position.y))
	uvs.append(Vector2(r.position.x, r.end.y))
	uvs.append(r.end)
	var c := pack(dir, shade, alpha)
	for i in 4:
		colors.append(c)
	indices.append_array([base, base + 1, base + 2, base + 1, base + 3, base + 2])


## Гнучкий шар: `bend` отримує точку вихідного малюнка й повертає точку сцени.
func grid(sheet: Sheet, name: String, cols: int, rows: int, dir: Vector2, bend: Callable, alpha := 1.0) -> void:
	var p := sheet.parts[name]
	var base := points.size()
	var c := pack(dir, 1.0, alpha)
	for r in rows + 1:
		for q in cols + 1:
			var u := Vector2(float(q) / cols, float(r) / rows)
			points.append(bend.call(p.org + p.size * u))
			uvs.append((p.region.position + p.region.size * u) / sheet.size)
			colors.append(c)
	for r in rows:
		for q in cols:
			var i := base + r * (cols + 1) + q
			indices.append_array([i, i + 1, i + cols + 1, i + 1, i + cols + 2, i + cols + 1])


static func pack(dir: Vector2, shade: float, alpha: float) -> Color:
	return Color(dir.x * 0.5 + 0.5, dir.y * 0.5 + 0.5, shade, alpha)
