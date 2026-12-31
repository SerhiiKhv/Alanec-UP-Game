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
			Ui.off(Ui.fight("Почати бій" if left else "Нові спроби опівночі", RegionPlace.fight.bind("trial:" + _key)), left == 0),
			Ui.text("Спільні спроби на сьогодні · %d/3" % left, 18, Tone.DIM)]
	if _key == "TOWER":
		kids.append(Ui.text("Кожен п'ятий поверх охороняє бос. Після поразки лишаєшся на тому ж поверсі.", 19))
		if floor_ < 3:
			kids.append(Ui.text("Перша перемога відкриє Крижаний перевал." if floor_ == 0 else "Третій поверх відкриє Попелясту кузню.", 19, Tone.GOLD))
		_stairs(floor_ + 1)
	else:
		var p := War.row("pets", PETS[_key])
		kids.append(Ui.row([Ui.icon("pet_%d" % War.order("pets", PETS[_key]), 84), Ui.text("%s: %s" % [p.title, "у маєтку" if Realm.owns_pet(w, p.key) else "приєднається після першої перемоги тут"], 20, Tone.GOLD)]))
	side(kids.filter(func(k: Variant) -> bool: return k != null))


## Сходи вежі ліворуч: пройдені поверхи, теперішній і кілька наступних.
func _stairs(now: int) -> void:
	var steps := TowerSteps.new(now, func(n: int) -> void:
		var list := [Ui.glow("Пройдено" if n < now else "Спершу здолай поверх %d" % (n - 1), 17), RegionPlace.faces(War.trial_lineup("TOWER", n)), Ui.say("Рівень %d" % War.trial_level("TOWER", n), 14, Tone.GOLD)]
		var w := GameWindow.new("Поверх %d" % n)
		w.dress(Kind.SHEET)
		w.body.add_child(Ui.column(list, 14))
		open(w))
	steps.position = Vector2(Ui.dp(8), Ui.dp(51))
	steps.size = Vector2(size.x * .52, size.y - Ui.dp(58))
	_over.add_child(steps)
