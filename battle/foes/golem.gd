class_name Golem
extends Foe
## Голем: кам'яні брили на скелеті. Переможений розвалюється на частини.

signal chunk_landed(where: Vector2)
signal stomped(where: Vector2)

class Chunk:
	var speed: Vector2
	var spin: float
	var delay: float

@onready var _shins: Array[Bone2D] = [%ShinLeft, %ShinRight]
@onready var _skin: Node2D = $Body/Skin

var _up := [false, false]
var _chunks: Dictionary[Polygon2D, Chunk] = {}


## Кулак, що трощить.
func fist() -> Vector2:
	return at_stage(%Tip)


func _live(h: float) -> void:
	for i in 2:
		var up := _shins[i].position.y < _shins[i].rest.origin.y - 3
		if _up[i] and not up and alive():
			stomped.emit(Vector2(at_stage(_shins[i]).x, position.y))
		_up[i] = up
	if not alive():
		_crumble(h)


func shine() -> float:
	return maxf(-.7, 1 - dead * 1.6) if dead >= 0 else glow + burn * 1.1 - frost * .75


## Кожна брила від'єднується від скелета й далі падає сама.
func die() -> void:
	super()
	var i := 0
	for p: Polygon2D in _skin.get_children():
		var bone := p.get_node(p.skeleton).get_node(p.get_bone_path(0)) as Bone2D
		var skeleton := p.get_node(p.skeleton) as Skeleton2D
		var rest := bone.rest
		var up := bone.get_parent()
		while up is Bone2D:
			rest = (up as Bone2D).rest * rest
			up = up.get_parent()
		var middle := Rect2(p.polygon[0], Vector2.ZERO)
		for v in p.polygon:
			middle = middle.expand(v)
		var to := skeleton.global_transform.affine_inverse() * bone.global_transform * rest.affine_inverse()
		var o := middle.get_center()
		var points := p.polygon
		for k in points.size():
			points[k] -= o
		p.skeleton = NodePath()
		p.clear_bones()
		p.polygon = points
		p.transform = to * Transform2D(0, o)
		var c := Chunk.new()
		c.speed = Vector2((randf() - .3) * 330, -120 - randf() * 300) / scale.x
		c.spin = deg_to_rad((randf() - .5) * 260)
		c.delay = i * .012
		_chunks[p] = c
		i += 1


func _crumble(h: float) -> void:
	_skin.modulate.a = 1 - smoothstep(1.0, GONE, dead)
	for p in _chunks:
		var c := _chunks[p]
		if dead < c.delay:
			continue
		var size := (p.polygon[2] - p.polygon[0]).abs()
		c.speed.y += 1500 / scale.x * h
		p.position += c.speed * h
		p.rotation += c.spin * h
		var low := -minf(size.x, size.y) * .3
		if p.position.y > low:
			p.position.y = low
			if c.speed.y * scale.x > 200:
				chunk_landed.emit(transform * p.position)
			c.speed *= Vector2(.5, -.18)
			c.spin *= .35
