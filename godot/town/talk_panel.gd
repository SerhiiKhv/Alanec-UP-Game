class_name TalkPanel
## Спільний вигляд розмови: портрет ліворуч, слова й відповіді праворуч.

const PORTRAITS := {"LIA": 0, "BRAN": 3, "MERCHANT": 6, "COURIER": 7, "PARTY": 8}


static func frame(frame_: int, name_: String, role: String, extra: Array, words: Array) -> Control:
	var left := Ui.column([FaceTile.portrait(frame_, 260), _mid(name_, 26, Tone.GOLD), _mid(role, 18, Tone.DIM)] + extra, 6)
	left.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	left.custom_minimum_size.x = 270
	(left.get_child(0) as Control).size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	return Ui.row([left, Ui.scroll(Ui.column(words, 12))], 20)


static func _mid(words: String, n: int, tone: Color) -> Label:
	var l := Ui.text(words, n, tone)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	return l


## Розмова: питання з двома відповідями або обрана відповідь із реакцією.
static func talk(scene: Dictionary, choice: int, pick: Callable) -> Array:
	var out := [Ui.text(scene.title, 25, Tone.GOLD), Ui.text(scene.open.text, 23 if choice < 0 else 19, Tone.IVORY if choice < 0 else Tone.DIM)]
	if choice < 0:
		for i in 2:
			out.append(Ui.entry(null, scene.a[i].text, "", pick.bind(i), Tone.GOLD, &"Raised"))
	else:
		out.append(Ui.text("Твоя відповідь: " + scene.a[choice].text, 19, Tone.LILAC))
		out.append(Ui.text(scene.a[choice].react.text, 23))
	return out
