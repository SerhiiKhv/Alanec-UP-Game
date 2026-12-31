class_name FxRibbon
extends Node2D
## Стрічки зі світла: блискавки та слід меча.

var texture: Texture2D
var _points := PackedVector2Array()
var _uvs := PackedVector2Array()
var _colors := PackedColorArray()
var _index := PackedInt32Array()


func _init(tex: Texture2D, mat: Material) -> void:
	texture = tex
	material = mat


func begin() -> void:
	_points.clear()
	_uvs.clear()
	_colors.clear()
	_index.clear()


## Лінія зі шириною, що змінюється від k0 до k1.
func line(p: PackedVector2Array, width: float, c: Color, k0 := 1.0, k1 := 1.0) -> void:
	var n := p.size()
	if n < 2:
		return
	var base := _points.size()
	for i in n:
		var side := (p[mini(i + 1, n - 1)] - p[maxi(i - 1, 0)]).normalized().orthogonal()
		var w := width * lerpf(k0, k1, float(i) / (n - 1))
		_vertex(p[i] + side * w, Vector2(0.5, 0), c)
		_vertex(p[i] - side * w, Vector2(0.5, 1), c)
	_strip(base, n)


## Слід удару між лезом і вістрям. age: 1 = щойно, 0 = згас.
func edge(inner: PackedVector2Array, outer: PackedVector2Array, age: PackedFloat32Array, c: Color) -> void:
	var base := _points.size()
	for i in inner.size():
		_vertex(inner[i], Vector2(age[i], 0), c)
		_vertex(outer[i], Vector2(age[i], 1), c)
	_strip(base, inner.size())


func _vertex(p: Vector2, uv: Vector2, c: Color) -> void:
	_points.append(p)
	_uvs.append(uv)
	_colors.append(c)


func _strip(base: int, n: int) -> void:
	for i in n - 1:
		var k := base + i * 2
		_index.append_array([k, k + 1, k + 2, k + 1, k + 3, k + 2])


func finish() -> void:
	visible = not _index.is_empty()
	queue_redraw()


func _draw() -> void:
	if not _index.is_empty():
		RenderingServer.canvas_item_add_triangle_array(get_canvas_item(), _index, _points, _colors, _uvs, PackedInt32Array(), PackedFloat32Array(), texture.get_rid())
