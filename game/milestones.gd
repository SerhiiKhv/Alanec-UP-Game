class_name Milestones
## Що змінилося в герої від попереднього запису: рівні, навички, пробудження, комплекти.

var _seen := {}


static func _now() -> Dictionary:
	var w := Game.world.w
	var forms := {}
	for f: Dictionary in War.table().forms:
		forms[f.key] = Realm.form_stage(w, f.key)
	return {"level": Game.life.level, "combat": Game.fight.level, "learned": w.build.learned.duplicate(), "form": w.path, "forms": forms, "catalog": Game.armory.catalog.duplicate()}


## Після завантаження іншого прогресу порівнювати нема з чим.
func forget() -> void:
	_seen = {}


## Рядки [назва, пояснення, малюнок, колір].
func news() -> Array:
	var was := _seen
	_seen = _now()
	var out := []
	if was.is_empty():
		return out
	if _seen.level > was.level:
		out.append(["Новий рівень", "Розвиток героя: %d → %d" % [was.level, _seen.level], "fx_levelup", Tone.GOLD])
	if _seen.combat > was.combat:
		out.append(["Бойовий рівень", "%d → %d" % [was.combat, _seen.combat], "gem_swords", Tone.PEACH])
	for id: String in _seen.learned:
		var n: int = _seen.learned[id]
		if n > was.learned.get(id, 0):
			out.append(["Вивчено навичку" if n == 1 else "Навичку опановано" if n == 5 else "Навичку посилено", "%s: %d / 5" % [War.skill(id).name, n], Realm.skill_icon(id), Tone.LILAC])
	for f: Dictionary in War.table().forms:
		var stage: int = _seen.forms[f.key]
		var chosen: bool = _seen.form == f.key and was.form != f.key
		if stage > 0 and (chosen or stage > was.forms[f.key]):
			out.append(["Пробудження" if _seen.form == f.key else "Відкрито пробудження", "%s: %s" % [War.row("branches", f.branch).label, f.final if stage == 2 else f.title], "skill_awakening", Color(f.color)])
	if _seen.catalog != was.catalog:
		var before := Armory.new()
		before.catalog = was.catalog
		for l in Look.all():
			if l.order > 0 and Game.armory.collected(l) == 8 and before.collected(l) < 8:
				out.append(["Комплект зібрано", "«%s», 8 / 8. Образ можна закріпити в палаті." % l.title, l.portrait, Tone.GOLD])
	return out
