class_name GameWindow
extends Control
## Вікно поверх сцени: назва, кнопка «Закрити», власний вміст. «Назад» закриває його.

signal closed

var body := MarginContainer.new()

var _card := PanelContainer.new()
var _title: Label
var _closing := false


func _init(title: String, width := 1140.0, height := 0.0) -> void:
	set_anchors_preset(PRESET_FULL_RECT)
	texture_filter = TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	var veil := ColorRect.new()
	veil.color = Color(Tone.NIGHT, .66)
	veil.set_anchors_preset(PRESET_FULL_RECT)
	add_child(veil)
	var center := CenterContainer.new()
	center.set_anchors_preset(PRESET_FULL_RECT)
	center.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(center)
	_card.theme_type_variation = &"Board"
	_card.custom_minimum_size = Vector2(width, height if height > 0 else 576.0)
	center.add_child(_card)
	_title = Ui.label(title, 27, Tone.GOLD, false)
	var line := TextureRect.new()
	line.texture = Ui.fade(Tone.OLD_GOLD, Color(Tone.OLD_GOLD, 0))
	line.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	line.custom_minimum_size.y = 1.5
	body.size_flags_vertical = SIZE_EXPAND_FILL
	body.size_flags_horizontal = SIZE_EXPAND_FILL
	var shut := Ui.button("Закрити", close, "", &"Quiet")
	shut.custom_minimum_size.y = 48
	_card.add_child(Ui.column([Ui.row([_title, shut]), line, body], 8))


func _ready() -> void:
	Screens.windows.append(self)
	_card.modulate.a = 0
	await get_tree().process_frame
	_card.pivot_offset = _card.size / 2
	_card.scale = Vector2.ONE * .965
	var t := create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(_card, "modulate:a", 1, .16)
	t.tween_property(_card, "scale", Vector2.ONE, .24)


func rename(title: String) -> void:
	_title.text = title


func close() -> void:
	if _closing:
		return
	_closing = true
	Screens.windows.erase(self)
	closed.emit()
	var t := create_tween()
	t.tween_property(self, "modulate:a", 0, .13)
	t.tween_callback(queue_free)


func _exit_tree() -> void:
	Screens.windows.erase(self)


## Коротке запитання з двома відповідями.
static func ask(host: Node, title: String, words: String, yes: String, action: Callable) -> void:
	var w := GameWindow.new(title, 620, 260)
	var go := Ui.button(yes, func() -> void:
		w.close()
		action.call())
	go.size_flags_horizontal = SIZE_EXPAND_FILL
	var no := Ui.button("Скасувати", w.close, "", &"Tab")
	no.size_flags_horizontal = SIZE_EXPAND_FILL
	var t := Ui.text(words, 21)
	t.size_flags_vertical = SIZE_EXPAND_FILL
	w.body.add_child(Ui.column([t, Ui.row([no, go])]))
	host.add_child(w)
