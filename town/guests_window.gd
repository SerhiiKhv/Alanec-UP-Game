class_name GuestsWindow
extends LiveWindow
## Щоденні зустрічі на площі.

var _guest := ""


func _init() -> void:
	super("Зустрічі на площі", 1160)
	dress(Kind.DIALOG, Ui.dp(704))
	high = Ui.dp(382)


func _go(key: String) -> void:
	_guest = key
	fresh()


func build() -> Control:
	var world := Game.world
	var q := world.people()
	var today := Game.today()
	if _guest:
		var g := Story.row("guests", _guest)
		var said: String = q.guests[g.slot]
		var words := TalkPanel.talk(g.talk[posmod(today, 2)], -1 if said == "-" else said.to_int(), func(i: int) -> void:
			Sound.play("paper")
			world.meet(_guest, i))
		words.append(Ui.button("До інших зустрічей", _go.bind(""), "gem_back", &"Tab"))
		return TalkPanel.frame(TalkPanel.PORTRAITS[_guest], g.title, g.role, [], words)
	var all: bool = q.LIA[0].length() == 5 and q.BRAN[0].length() == 5
	var list := [Ui.text("Обидві особисті історії завершено. На площі щодня можна почути нові розповіді." if all else "Кожна зустріч відкриває сьогодні ще одну розмову з Лією в гільдії та Браном у кузні.", 20, Tone.LILAC)]
	for g: Dictionary in Story.table().guests:
		var fresh_: bool = q.guests[g.slot] == "-"
		list.append(Ui.entry(FaceTile.portrait(TalkPanel.PORTRAITS[g.key], 110), "%s, %s" % [g.title, g.role.to_lower()], "%s. %s" % [g.talk[posmod(today, 2)].title, "Зустріти" if fresh_ else "Згадати розмову"], _go.bind(g.key),
			Tone.GOLD if fresh_ else Tone.DIM, &"Raised" if fresh_ else &"Tab"))
	return Ui.scroll(Ui.column(list))
