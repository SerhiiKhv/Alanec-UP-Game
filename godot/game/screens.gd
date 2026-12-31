extends CanvasLayer
## Переходи між місцями: темрява, завантаження у фоні, світло. Кнопка «Назад» телефону.

const PLACES := {"terrace": "res://home/terrace.tscn", "colosseum": "res://battle/colosseum.tscn"}

## Відкриті вікна; «Назад» закриває останнє.
var windows: Array[Control] = []

var _toast := PanelContainer.new()
var _words := Label.new()
var _toast_tween: Tween
var _veil := ColorRect.new()
var _going := false


func _ready() -> void:
	layer = 100
	_veil.color = Color(.043, .016, .067, 0)
	_veil.set_anchors_preset(Control.PRESET_FULL_RECT)
	_veil.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var line := CenterContainer.new()
	line.set_anchors_preset(Control.PRESET_TOP_WIDE)
	line.offset_top = 16
	line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_toast.theme_type_variation = &"Raised"
	_toast.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_toast.modulate.a = 0
	_words.add_theme_font_size_override("font_size", 23)
	_toast.add_child(_words)
	line.add_child(_toast)
	add_child(line)
	add_child(_veil)
	Game.said.connect(say)


## Коротке повідомлення вгорі екрана.
func say(text: String) -> void:
	_words.text = text
	if _toast_tween:
		_toast_tween.kill()
	_toast_tween = create_tween()
	_toast_tween.tween_property(_toast, "modulate:a", 1, .15)
	_toast_tween.tween_interval(2.2)
	_toast_tween.tween_property(_toast, "modulate:a", 0, .4)


func go(place: String) -> void:
	if _going:
		return
	_going = true
	_veil.mouse_filter = Control.MOUSE_FILTER_STOP
	var path: String = PLACES[place]
	ResourceLoader.load_threaded_request(path)
	Sound.play("door")
	await create_tween().tween_property(_veil, "color:a", 1, .28).finished
	while ResourceLoader.load_threaded_get_status(path) == ResourceLoader.THREAD_LOAD_IN_PROGRESS:
		await get_tree().process_frame
	windows.clear()
	get_tree().change_scene_to_packed(ResourceLoader.load_threaded_get(path))
	await get_tree().process_frame
	await get_tree().process_frame
	await create_tween().tween_property(_veil, "color:a", 0, .4).finished
	_veil.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_going = false


func back() -> void:
	if _going:
		return
	if not windows.is_empty():
		windows[-1].close()
	elif get_tree().current_scene.scene_file_path != PLACES.terrace:
		go("terrace")
	else:
		get_tree().quit()


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		back()


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed(&"ui_cancel"):
		get_viewport().set_input_as_handled()
		back()
