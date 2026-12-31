extends Node
## godot --headless --path godot --audio-driver Dummy res://tests/replay.tscn [-- файл]
## Сотні випадкових дій, які зробила стара версія гри: після кожної стан має збігтися до останнього поля.

const LISTS := ["reserved", "paid", "masters", "species", "revealed", "branches", "hints", "relics", "sport", "english", "reviews"]

var errors := 0
var steps := 0


func _ready() -> void:
	var a := OS.get_cmdline_user_args()
	Game.folder = "user://check/"
	Game.dice = 77
	for path: String in a if a else PackedStringArray(["res://tests/play.json"]):
		_replay(path)
	print("Повтор старої гри: %d дій, розбіжностей %d" % [steps, errors])
	get_tree().quit(1 if errors else 0)


func _replay(path: String) -> void:
	var log_: Array = JSON.parse_string(FileAccess.get_file_as_string(path))
	for i in log_.size():
		var q: Dictionary = log_[i]
		Game.fixed_ms = int(q.now)
		Game.sense()
		if q["do"] == "start":
			Game._apply(_fields(q.state))
			Game.forget_bonuses()
		else:
			_do(q["do"])
			steps += 1
		if q.has("state"):
			var bad := _compare(q.state)
			if bad:
				errors += 1
				printerr("%s, дія %d «%s»: %s" % [path.get_file(), i, q["do"], bad])
				return


static func _fields(s: Dictionary) -> Dictionary:
	var out := {}
	var types := ProgressFile._types()
	for k: String in s:
		var v := str(s[k])
		out[k] = v.to_int() if types[k] == "i" else v == "true" if types[k] == "b" else ProgressFile._unpack(v)
	return out


func _do(text: String) -> void:
	var p := text.split(" ")
	var d := Game.days
	var w := Game.world
	match p[0]:
		"dismiss":
			w.dismiss()
		"explore":
			w.explore({"enter": p[2]} if p[1] == "enter" else {"pick": p[2].to_int()} if p[1] == "pick" else {p[1]: true})
		"enemy":
			w.enemy_turn()
		"act":
			w.act(p[1], p[2])
		"complete":
			d.complete(p[1])
		"undo":
			d.undo(p[1])
		"boss":
			d.complete_boss(p[1])
		"unboss":
			d.undo_boss(p[1])
		"roll":
			d.roll()
		"set":
			Training.add_set(d.life, d.epoch, p[1], p[2].to_int(), p[3].to_int(), Game.now_ms())
			Game.keep()
		"rate":
			Training.rate(d.life, p[1], d.epoch, p[2].to_int())
			Game.keep()
		"train":
			d.start_training([])
		"finish":
			d.end_training()
		"rest":
			d.toggle_rest()
		"learn":
			w.learn(p[1])
		"equipSkill":
			w.equip_skill(p[1])
		"fight":
			w.start(p[1], p[2] if p.size() > 2 else "")
		"buy":
			for o in w.offers():
				if o.key == p[1]:
					w.buy(o)
					break
		"equip":
			Game.equip(p[1].to_int())
		"unequip":
			Game.unequip(p[1].to_int())
		"repair":
			Game.repair(p[1].to_int())
		"brew":
			w.brew(p[1])
		"formula":
			w.toggle_formula(p[1])
		"form":
			w.choose_form(p[1])
		"forge":
			w.forge(w.recipe(p[1].to_int(), p[2].to_int(), p[3].to_int(), p[4].to_int()))
		"temper":
			w.forge(w.temper(Game.gear.find(p[1].to_int())))
		"dispatch":
			w.dispatch(p[1], p[2])
		"trip":
			w.collect_trip()
		"pet":
			w.choose_pet(p[1])
		"claim":
			w.claim(p[1])
		"will":
			w.will(p[1], p[2] if p.size() > 2 else "")
		"city":
			w.city(p[1], p[2].to_int(), p[3].to_int())
		"exam":
			d.start_exam()
		"examTask":
			d.toggle_exam(p[1])
		"difficulty":
			d.set_difficulty(p[1].to_int())
		"custom":
			var q := text.trim_prefix("custom ").split("|")
			if not d.customs.any(func(c: Array) -> bool: return c[4] == q[0]):
				d.add_custom(q[0], "INT", q[1].to_int())
		"toggleCustom":
			d.toggle_custom(p[1])
		"swap":
			d.swap(p[1], p[2])
		"exercise":
			d.toggle_exercises([p[1]], p[2] == "true")
		"answer":
			w.answer(p[1], p[2].to_int())
		"meet":
			w.meet(p[1], p[2].to_int())
		"page":
			w.turn_page(p[1])
		"ghost":
			w.ghost()
		_:
			printerr("Невідома дія ", text)


func _compare(want: Dictionary) -> String:
	for k: String in _fields(want):
		var a: Variant = Game.fields[k]
		var b: Variant = _fields(want)[k]
		if k == "lifeV1" or k == "battleWorldV1":
			var d := _differs(Wire.read(a), Wire.read(b), k)
			if d:
				return d
		elif a != b:
			return "%s: є «%s», має бути «%s»" % [k, a, b]
	return ""


func _differs(a: Variant, b: Variant, where: String) -> String:
	if a is Dictionary and b is Dictionary:
		for k: String in a.merged(b):
			var d := _differs(a.get(k), b.get(k), where + "." + k)
			if d:
				return d
		return ""
	if a is Array and b is Array and a.size() == b.size():
		if where.get_slice(".", where.get_slice_count(".") - 1) in LISTS:
			a = a.duplicate()
			b = b.duplicate()
			a.sort()
			b.sort()
		for i in a.size():
			var d := _differs(a[i], b[i], "%s[%d]" % [where, i])
			if d:
				return d
		return ""
	var number := (a is int or a is float) and (b is int or b is float)
	if (number and absf(a - b) <= 1e-7 * maxf(1, absf(b))) or (not number and a == b):
		return ""
	return "%s: є %s, має бути %s" % [where, JSON.stringify(a).left(300), JSON.stringify(b).left(300)]
