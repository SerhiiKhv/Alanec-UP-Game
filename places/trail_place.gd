class_name TrailPlace
extends Scenery
## Випробування: наступний поверх чи етап, склад ворогів, спроби.

const PETS := {"ICE": "FOX", "FIRE": "DRAKE"}

var _key := ""


func _init(key: String) -> void:
	var t := War.row("trails", key)
	super(t.title, "trail_" + key.to_lower())
	_key = key
	again = [key]


func place() -> void:
	var w := Game.world.w
	var cleared: Dictionary = w.estate.cleared
	var floor_: int = cleared.get("TOWER", 0)
	var kids := []
	var t := War.row("trails", _key)
	if not Realm.trail_open(w, _key):
		kids = [Ui.heading("gem_warning", "Шлях закрито"), Ui.text("Здолай поверх %d у Вежі випробувань. Пройдено: %d." % [t.gate, floor_], 21)]
	else:
		var step: int = cleared.get(_key, 0) + 1
		var left := Realm.trials_left(w, Game.today())
		var r := War.trial_rift(_key, step, Game.now_ms(), left)
		var boss: bool = step % 5 == 0
		kids = [Ui.heading("gem_swords", ("Поверх %d" if _key == "TOWER" else "Етап %d") % step, "Бос" if boss else "Рівень %d" % War.trial_level(_key, step)), RegionPlace.faces(War.trial_lineup(_key, step)),
			RegionPlace.ready_note(r), Ui.text("Нагорода: артефакт, матеріали й 3 уламки" if boss else "Нагорода: матеріали й 1 уламок", 20, Tone.GOLD),
			Ui.off(Ui.button("Почати бій" if left else "Нові спроби опівночі", RegionPlace.fight.bind("trial:" + _key), "gem_swords"), left == 0),
			Ui.text("Спільні спроби на сьогодні: %d із 3" % left, 18, Tone.DIM)]
	if _key == "TOWER":
		kids.append(Ui.text("Кожен п'ятий поверх охороняє бос. Після поразки лишаєшся на тому ж поверсі.", 19))
		if floor_ < 3:
			kids.append(Ui.text("Перша перемога відкриє Крижаний перевал." if floor_ == 0 else "Третій поверх відкриє Попелясту кузню.", 19, Tone.GOLD))
		var stairs := Ui.column([], 5)
		for n in range(floor_ + 5, maxi(0, floor_ - 3), -1):
			var state := "пройдено" if n <= floor_ else "ти тут" if n == floor_ + 1 else "закрито"
			stairs.add_child(Ui.panel(Ui.row([Ui.icon("face_hero" if n == floor_ + 1 else "face_boss" if n % 5 == 0 else "gem_castle", 34), Ui.fact("", "Поверх %d%s" % [n, ", бос" if n % 5 == 0 else ""], state,
				Tone.MINT if n <= floor_ else Tone.GOLD if n == floor_ + 1 else Tone.DIM)]), &"Raised" if n == floor_ + 1 else &""))
		kids.append(Ui.heading("gem_castle", "Сходи вежі"))
		kids.append(stairs)
	else:
		var p := War.row("pets", PETS[_key])
		kids.append(Ui.row([Ui.icon("pet_%d" % War.order("pets", PETS[_key]), 84), Ui.text("%s: %s" % [p.title, "у маєтку" if Realm.owns_pet(w, p.key) else "приєднається після першої перемоги тут"], 20, Tone.GOLD)]))
	sheet(kids.filter(func(k: Variant) -> bool: return k != null))
