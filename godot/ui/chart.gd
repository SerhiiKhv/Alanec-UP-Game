class_name Chart
extends Control
## Ламана з кількох записів: [підпис, число].

var _rows := []


static func of(rows: Array) -> Control:
	if rows.size() < 2:
		return Ui.text("Для графіка потрібно щонайменше 2 записи цього показника.", 18, Tone.DIM)
	var c := Chart.new()
	c._rows = rows
	c.custom_minimum_size.y = 190
	c.size_flags_horizontal = SIZE_EXPAND_FILL
	c.mouse_filter = MOUSE_FILTER_IGNORE
	var change: float = rows[-1][1] - rows[0][1]
	return Ui.column([c, Ui.label("%s: %s  →  %s: %s   (%s%s)" % [rows[0][0], Say.tenth(rows[0][1]), rows[-1][0], Say.tenth(rows[-1][1]), "+" if change >= 0 else "", Say.tenth(change)], 18, Tone.LILAC),
		Ui.label("Найменше %s, найбільше %s" % [Say.tenth(c._edge(false)), Say.tenth(c._edge(true))], 18, Tone.DIM)], 4)


func _edge(top: bool) -> float:
	var all := _rows.map(func(r: Array) -> float: return r[1])
	return all.max() if top else all.min()


func _draw() -> void:
	var low := _edge(false)
	var span := _edge(true) - low
	if span < .1:
		span = 1
	var line := PackedVector2Array()
	for i in _rows.size():
		line.append(Vector2(14 + (size.x - 28) * i / (_rows.size() - 1), size.y - 16 - (size.y - 32) * (_rows[i][1] - low) / span))
	for k in 4:
		var y := 16 + (size.y - 32) * k / 3
		draw_line(Vector2(8, y), Vector2(size.x - 8, y), Color(Tone.STONE, .6), 1)
	draw_polyline(line, Tone.VIOLET, 4, true)
	for p in line:
		draw_circle(p, 6, Tone.GOLD, true, -1, true)
