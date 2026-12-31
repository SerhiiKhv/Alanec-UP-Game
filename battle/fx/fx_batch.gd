class_name FxBatch
extends MultiMeshInstance2D
## Сотні однакових прямокутників одним викликом. Щокадру: begin(), quad()…, finish().

const FLOATS := 16

static var _quad: ArrayMesh

var _buf := PackedFloat32Array()
var _n := 0
var _cap := 16


func _init(tex: Texture2D, mat: Material) -> void:
	if _quad == null:
		_quad = ArrayMesh.new()
		var a := []
		a.resize(Mesh.ARRAY_MAX)
		a[Mesh.ARRAY_VERTEX] = PackedVector2Array([Vector2(-1, -1), Vector2(1, -1), Vector2(-1, 1), Vector2(1, 1)])
		a[Mesh.ARRAY_TEX_UV] = PackedVector2Array([Vector2(0, 0), Vector2(1, 0), Vector2(0, 1), Vector2(1, 1)])
		a[Mesh.ARRAY_INDEX] = PackedInt32Array([0, 1, 2, 1, 3, 2])
		_quad.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, a)
	texture = tex
	material = mat
	multimesh = MultiMesh.new()
	multimesh.transform_format = MultiMesh.TRANSFORM_2D
	multimesh.use_colors = true
	multimesh.use_custom_data = true
	multimesh.mesh = _quad
	_grow()


func _ready() -> void:
	RenderingServer.canvas_item_set_custom_rect(get_canvas_item(), true, Rect2(-2000, -2000, 6000, 6000))


func _grow() -> void:
	multimesh.instance_count = _cap
	_buf.resize(_cap * FLOATS)


func begin() -> void:
	_n = 0


func put(m: Transform2D, c: Color, data := Color(0, 0, 0, 0)) -> void:
	if _n == _cap:
		_cap *= 2
		_grow()
	var i := _n * FLOATS
	_buf[i] = m.x.x
	_buf[i + 1] = m.y.x
	_buf[i + 3] = m.origin.x
	_buf[i + 4] = m.x.y
	_buf[i + 5] = m.y.y
	_buf[i + 7] = m.origin.y
	_buf[i + 8] = c.r
	_buf[i + 9] = c.g
	_buf[i + 10] = c.b
	_buf[i + 11] = c.a
	_buf[i + 12] = data.r
	_buf[i + 13] = data.g
	_buf[i + 14] = data.b
	_buf[i + 15] = data.a
	_n += 1


## Центр, половини сторін, поворот у радіанах.
func quad(at: Vector2, half: Vector2, angle: float, c: Color, data := Color(0, 0, 0, 0)) -> void:
	var dir := Vector2.from_angle(angle)
	put(Transform2D(dir * half.x, dir.orthogonal() * -half.y, at), c, data)


## Коло на підлозі: спершу обертання, потім стискання перспективою.
func on_floor(at: Vector2, radius: float, angle: float, c: Color, flat := 0.27) -> void:
	var dir := Vector2.from_angle(angle) * radius
	put(Transform2D(Vector2(dir.x, dir.y * flat), Vector2(-dir.y, dir.x * flat), at), c)


func finish() -> void:
	visible = _n > 0
	multimesh.visible_instance_count = _n
	if _n > 0:
		multimesh.buffer = _buf
