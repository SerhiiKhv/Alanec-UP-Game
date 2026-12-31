@tool
class_name PoseSprite
extends Sprite2D
## Аркуш із шести поз 3 × 2. Кожну позу сам ставить підошвами в нуль, тож міняти треба лише Frame.
## 0 спокій, 1 стійка, 2 замах, 3 випад, 4 удар прийнято, 5 чари.

## Де на клітинці стоять ноги й який зріст: x, y, висота.
@export var feet: PackedVector3Array
## Пози намальовано з різним наближенням.
@export var zoom: PackedFloat32Array


func _init() -> void:
	frame_changed.connect(_stand)


func _ready() -> void:
	_stand()


func foot() -> Vector3:
	return feet[frame]


func _stand() -> void:
	if frame < feet.size():
		centered = false
		offset = -Vector2(feet[frame].x, feet[frame].y)
		scale = Vector2.ONE * zoom[frame]
