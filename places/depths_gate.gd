class_name DepthsGate
extends Scenery
## Вхід у підземелля: вибір одного з трьох шляхів.

## Малюнки на картках вибору.
const PICTURES := {"TIDE": "atlas_cave", "FORGE": "trail_fire", "VEIL": "rift_crypt"}
const TONES := {"TIDE": Tone.FROST, "FORGE": Tone.PEACH, "VEIL": Tone.LILAC}
const TASKS := {"TIDE": "порядок рун", "FORGE": "терези", "VEIL": "логіка"}
const STEPS := ["Варта", "Загадка", "Вибір", "Фінал"]

var _id := ""
var _path := "TIDE"


func _init(id: String) -> void:
	super("Глибини підземель", "depths_tide")
	_id = id


static func steps(now: int) -> Control:
	var line := Ui.row([], 6)
	for i in 4:
		var tone := Tone.GOLD if i + 1 == now else Tone.MINT if i + 1 < now else Tone.DIM
		var l := Ui.label(STEPS[i], 18, tone)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		line.add_child(Ui.column([Pips.new(1, 1, tone), l], 2))
	return line


func lead() -> Array:
	return []


func place() -> void:
	var r := {}
	for e: Dictionary in Atlas.events():
		if e.id == _id:
			r = e
	if r.is_empty():
		close()
		return
	show_scene("depths_" + _path.to_lower())
	var d := War.row("descents", _path)
	var info: Array = [Ui.say("Глибини підземель", 25, Color.WHITE, true), Ui.text(RegionPlace.tries(r), 21, Tone.GOLD), steps(1), Ui.text("Після першого бою відкриються зала загадок і три бічні кімнати. Здоров'я, мана й ходи спільні для обох боїв. Відступ або поразка забирає спробу.", 19),
		Ui.text("%s: %s" % [d.gate, RegionPlace.roles(d.keepers).to_lower()], 19, TONES[_path]), Ui.fight("Почати · " + d.title, RegionPlace.fight.bind(_id, _path))]
	var exit := Ui.marker("‹  Руїни світанку", close)
	exit.size_flags_horizontal = SIZE_SHRINK_BEGIN
	var left := [exit, Ui.panel(Ui.column(info, 11), &"Purse")]
	var right := []
	for x: Dictionary in War.table().descents:
		var pic := Ui.picture(PICTURES[x.key], 118)
		pic.size_flags_stretch_ratio = .5
		var b := Button.new()
		b.theme_type_variation = &"Raised" if x.key == _path else &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void:
			_path = x.key
			redraw())
		right.append(Ui.fit(b, Ui.row([pic, Ui.column([Ui.text(x.title, 24, TONES[x.key]), Ui.text("%s, %s" % [RegionPlace.roles(x.guard), TASKS[x.key]], 19), Ui.text("За перемогу %s +2" % War.row("materials", x.material).title.to_lower(), 18, Tone.GOLD)], 3)], 14)))
	panes(left, right, .4)
