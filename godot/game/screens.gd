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
var _host := Control.new()
var _gain := {}
## Місця, з яких пішли в бій: після нього вони відкриються знову.
var _trail := []
var _moments := []
var _notes := []
var _pay := PanelContainer.new()
var _pay_tween: Tween
## Поки триває показ бою, нагороди чекають.
var hush := false:
	set(v):
		hush = v
		if not v:
			_deliver.call_deferred()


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
	_host.set_anchors_preset(Control.PRESET_FULL_RECT)
	_host.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_host.theme = preload("res://ui/amethyst.tres")
	add_child(_host)
	var low := CenterContainer.new()
	low.set_anchors_preset(Control.PRESET_BOTTOM_WIDE)
	low.offset_top = -86
	low.offset_bottom = -14
	low.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_pay.theme_type_variation = &"Raised"
	_pay.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_pay.modulate.a = 0
	low.add_child(_pay)
	add_child(low)
	add_child(line)
	add_child(_veil)
	Game.said.connect(say)
	Game.earned.connect(func(g: Dictionary) -> void:
		_gain = g
		_deliver.call_deferred())
	Game.noted.connect(func(title: String, text: String, item: Item) -> void:
		_notes.append([title, text, item])
		_deliver.call_deferred())
	Game.grew.connect(func(list: Array) -> void:
		_moments.append_array(list)
		_deliver.call_deferred())


## Коротке повідомлення вгорі екрана.
func say(text: String) -> void:
	_words.text = text
	if _toast_tween:
		_toast_tween.kill()
	_toast_tween = create_tween()
	_toast_tween.tween_property(_toast, "modulate:a", 1, .15)
	_toast_tween.tween_interval(2.2)
	_toast_tween.tween_property(_toast, "modulate:a", 0, .4)


## Вікно поверх будь-якого місця.
func open(w: GameWindow) -> void:
	_host.add_child(w)


## Усе, що сталося за одну дію, показується разом.
func _deliver() -> void:
	if hush or (_gain.is_empty() and _notes.is_empty() and _moments.is_empty()):
		return
	if _notes.is_empty() and _moments.is_empty():
		Ui.clear(_pay)
		var flow := RewardWindow.gains(_gain)
		var line := Ui.row([], 22)
		for k in flow.get_children():
			_move(k, line)
		flow.free()
		_pay.add_child(line)
		_pay.reset_size()
		if _pay_tween:
			_pay_tween.kill()
		_pay_tween = create_tween()
		_pay_tween.tween_property(_pay, "modulate:a", 1, .14)
		_pay_tween.tween_interval(1.5)
		_pay_tween.tween_property(_pay, "modulate:a", 0, .25)
	else:
		open(RewardWindow.new(_moments, _notes, _gain))
	_gain = {}
	_notes = []
	_moments = []


static func _move(k: Node, to: Node) -> void:
	k.get_parent().remove_child(k)
	to.add_child(k)


func go(place: String) -> void:
	if _going:
		return
	_going = true
	_veil.mouse_filter = Control.MOUSE_FILTER_STOP
	var path: String = PLACES[place]
	if place == "colosseum":
		_trail = windows.filter(func(w: GameWindow) -> bool: return w.again != null).map(func(w: GameWindow) -> Array: return [w.get_script(), w.again])
	ResourceLoader.load_threaded_request(path)
	Sound.play("door")
	await create_tween().tween_property(_veil, "color:a", 1, .28).finished
	while ResourceLoader.load_threaded_get_status(path) == ResourceLoader.THREAD_LOAD_IN_PROGRESS:
		await get_tree().process_frame
	for w in windows:
		w.queue_free()
	windows.clear()
	get_tree().change_scene_to_packed(ResourceLoader.load_threaded_get(path))
	await get_tree().process_frame
	await get_tree().process_frame
	if place == "terrace":
		for q: Array in _trail:
			open(q[0].new.callv(q[1]))
		_trail = []
	await create_tween().tween_property(_veil, "color:a", 0, .4).finished
	_veil.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_going = false


func back() -> void:
	if _going:
		return
	if not windows.is_empty():
		windows[-1].close()
	elif get_tree().current_scene.scene_file_path == PLACES.colosseum:
		(get_tree().get_first_node_in_group("battle_hud") as BattleHud)._ask_retreat()
	else:
		get_tree().quit()


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		back()


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed(&"ui_cancel"):
		get_viewport().set_input_as_handled()
		back()
