class_name TerracePreview
extends PanelContainer
## Огляд образів, часу доби, погоди та явищ на терасі.

const SKIES := [Climate.Weather.CLEAR, Climate.Weather.CLOUDS, Climate.Weather.RAIN, Climate.Weather.THUNDER, Climate.Weather.SNOW]
const WONDERS := ["Без події", "Зорепад", "Веселка", "Дракон"]

var _terrace: Terrace
var _look := 0
var _air := Climate.new()
var _list := Ui.column([], 0)


func _init(terrace: Terrace) -> void:
	_terrace = terrace
	theme_type_variation = &"Gilt"
	add_to_group("terrace_preview")
	custom_minimum_size.x = Ui.dp(236)
	var now := Game.air
	_air.season = now.season
	_air.set_hour(Climate.SUN_HOURS[now.sun])
	_set_sky(now.sky if now.sky in SKIES else Climate.Weather.CLEAR)
	_look = maxi(0, Look.all().find(Game.look))
	add_child(_list)
	_show()


func _set_sky(sky: Climate.Weather) -> void:
	_air.sky = sky
	_air.previous = sky


func _show() -> void:
	Ui.clear(_list)
	var all := Look.all()
	var head := Ui.say("Огляд  ·  %d / %d" % [_look + 1, all.size()], 14, Tone.GOLD)
	var note := Ui.say("Без зміни спорядження", 11)
	for l: Label in [head, note]:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_list.add_child(l)
	_pick(all[_look].title, func(d: int) -> void: _look = posmod(_look + d, all.size()))
	_pick(Climate.SUN_NAMES[_air.sun], func(d: int) -> void: _air.set_hour(Climate.SUN_HOURS[posmod(_air.sun + d, 6)]))
	_pick(Climate.SKY_NAMES[_air.sky], func(d: int) -> void: _set_sky(SKIES[posmod(SKIES.find(_air.sky) + d, SKIES.size())]))
	_pick(WONDERS[_air.wonder], func(d: int) -> void:
		_air.wonder = posmod(_air.wonder + d, 4) as Climate.Wonder
		if _air.wonder == Climate.Wonder.METEORS:
			_air.set_hour(Climate.SUN_HOURS[Climate.Sun.NIGHT])
		elif _air.wonder == Climate.Wonder.RAINBOW:
			_air.set_hour(Climate.SUN_HOURS[Climate.Sun.MORNING])
		_set_sky(Climate.Weather.RAIN if _air.wonder == Climate.Wonder.RAINBOW else Climate.Weather.CLEAR))
	_list.add_child(Ui.button("Завершити огляд", queue_free, "", &"Quiet"))
	_terrace.valley.hero.key = all[_look].key
	_terrace.valley.relight(_air)
	Sound.terrace(_air)


func _pick(words: String, step: Callable) -> void:
	var l := Ui.say(words, 13)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.size_flags_vertical = SIZE_SHRINK_CENTER
	var kids: Array = [l]
	for d: int in [-1, 1]:
		var b := Ui.button("‹" if d < 0 else "›", func() -> void:
			step.call(d)
			_show(), "", &"Quiet")
		b.custom_minimum_size = Vector2(Ui.dp(44), Ui.dp(40))
		b.add_theme_font_size_override("font_size", Ui.sp(24))
		if d < 0:
			kids.push_front(b)
		else:
			kids.append(b)
	_list.add_child(Ui.row(kids, 2))
