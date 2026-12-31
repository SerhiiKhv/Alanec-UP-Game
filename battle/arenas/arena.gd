class_name Arena
extends Node2D
## Тло бою: картина (Picture) й ефекти (Effects). Відкривай сцену арени подвійним кліком і додавай ефекти з places/effects.

## Колір світла, яке картина кидає на бійців.
@export var light := Color.WHITE
## Відтінок самої картини.
@export var shade := Color(.84, .84, .84)

## Де лівий верхній кут картини на сцені бою; картина завжди трохи ширша за екран.
@export var corner := Vector2(-65, -78)

const WIDE := 1430.0

@onready var _picture: Sprite2D = $Picture
@onready var _effects: Node2D = $Effects


func _ready() -> void:
	scale = Vector2.ONE * WIDE / _picture.texture.get_width()
	position = corner


## dark: 1 = звичайне світло, менше = закляття притлумлює сцену.
func dim(dark: float, time: float) -> void:
	var m := _picture.material as ShaderMaterial
	m.set_shader_parameter(&"ambient", shade * dark)
	m.set_shader_parameter(&"glow", .08 + .04 * sin(time * 7.3))
	_effects.modulate = Color(dark, dark, dark)
