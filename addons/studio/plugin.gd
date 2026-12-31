@tool
extends EditorPlugin
## Кнопки «Анімації» й «Місця» вгорі редактора.

const ROOMS := [["Анімації", "Майстерня рухів героя й ворогів", "res://studio/studio.tscn"], ["Місця", "Локації, магазини, столиця й арени", "res://studio/places_studio.tscn"]]

var _doors: Array[Button] = []


func _enter_tree() -> void:
	for q: Array in ROOMS:
		var b := Button.new()
		b.text = q[0]
		b.tooltip_text = q[1]
		b.pressed.connect(func() -> void: EditorInterface.play_custom_scene(q[2]))
		add_control_to_container(CONTAINER_TOOLBAR, b)
		_doors.append(b)


func _exit_tree() -> void:
	for b in _doors:
		remove_control_from_container(CONTAINER_TOOLBAR, b)
		b.queue_free()
	_doors.clear()
