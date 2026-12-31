@tool
class_name Foot
extends Marker2D
## Ступня: рухай і повертай цей вузол, а стегно й гомілка самі зігнуться. Працює і в редакторі, і в грі.

@export var thigh: Bone2D
@export var shin: Bone2D
@export var foot: Bone2D


func _process(_dt: float) -> void:
	if Engine.is_editor_hint():
		solve()


func solve() -> void:
	if thigh == null or shin == null or foot == null:
		return
	var space := (thigh.get_parent() as Node2D).global_transform.affine_inverse()
	var way := space * global_position - thigh.position
	var a := shin.position.length()
	var b := foot.position.length()
	var far := clampf(way.length(), absf(a - b) + 1, a + b - .1)
	var bend := acos(clampf((a * a + far * far - b * b) / (2 * a * far), -1, 1))
	var up := way.angle() - bend
	var knee := Vector2.from_angle(up) * a
	var low := (way.normalized() * far - knee).angle()
	_turn(thigh, up - shin.position.angle())
	_turn(shin, low - foot.position.angle() - thigh.rotation)
	_turn(foot, global_rotation - (thigh.get_parent() as Node2D).global_rotation - thigh.rotation - shin.rotation)


func _turn(b: Bone2D, to: float) -> void:
	if absf(angle_difference(b.rotation, to)) > .0001:
		b.rotation = wrapf(to, -PI, PI)
