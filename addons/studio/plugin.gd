@tool
extends EditorPlugin
## Кнопка «Анімації» вгорі редактора.

var _open: Button


func _enter_tree() -> void:
	_open = Button.new()
	_open.text = "Анімації"
	_open.tooltip_text = "Майстерня рухів героя й ворогів"
	_open.pressed.connect(func() -> void: EditorInterface.play_custom_scene("res://studio/studio.tscn"))
	add_control_to_container(CONTAINER_TOOLBAR, _open)


func _exit_tree() -> void:
	remove_control_from_container(CONTAINER_TOOLBAR, _open)
	_open.queue_free()
