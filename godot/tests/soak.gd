extends SceneTree
## godot --headless --path godot --script res://tests/soak.gd [-- збереження]
## Справжні бої поспіль за різної частоти кадрів: показ не зависає, числа скінченні,
## сума показаної шкоди збігається з правилами, усі дії мають свій показ.

const BEATS := [1.0 / 60, 1.0 / 60, 1.0 / 30, 1.0 / 120, 0.05]
const FIGHTS := ["training", "trial:TOWER", "trial:ICE", "training", "trial:FIRE", "training"]
const ROLES := ["TANK", "GRUNT", "ASSASSIN", "BERSERK", "BOSS", "EMBER", "FROST", "HEALER", "MAGE"]

var bad := 0
var shown := {}


# Класи бою тут без типів: сценарій читається раніше за автозавантаження.
func _init() -> void:
	await process_frame
	var game: Node = root.get_node("Game")
	game.folder = "user://check/"
	DirAccess.make_dir_recursive_absolute("user://check/history")
	var a := OS.get_cmdline_user_args()
	if a:
		game.import_text(FileAccess.get_file_as_string(a[0]))
	game.newborn = false
	seed(11)
	var acts: Array = War.table().skills.filter(func(s: Dictionary) -> bool: return s.kind != "PASSIVE").map(func(s: Dictionary) -> String: return s.id)
	var next := 0
	var turns := 0
	var frames := 0
	var us := 0
	var worst := 0
	for round_ in 18:
		game.world.w.fight = null
		game.world.w.result = null
		game.world.w.estate.attempts = 0
		if not game.world.start(FIGHTS[round_ % FIGHTS.size()]):
			game.world.start("training")
		var f: Dictionary = game.world.w.fight
		_cast(f, round_)
		var b: Variant = load("res://battle/colosseum.tscn").instantiate()
		root.add_child(b)
		current_scene = b
		await process_frame
		b.set_process(false)
		b.get_node("HudLayer/Hud").set_process(false)
		var lost := {}
		b.hurt.connect(func(who: Figure, n: int, _at: Vector2, _c: Color, _s: String) -> void:
			var id: String = "hero" if who == b.hero else who.id
			lost[id] = lost.get(id, 0) + n)
		for step in 60:
			var now: Variant = game.world.w.fight
			if not now or now.status != "ACTIVE" or Duel.in_chamber(now):
				break
			var turn := {}
			if Duel.hero_turn(now):
				var h := Duel.hero(now)
				h.mp = h.maxMp
				h.hp = maxi(h.hp, h.maxHp / 2)
				now.cd = {}
				now.energy = 100
				now.pots = 2
				now.manaPots = 1
				var id: String = acts[next % acts.size()]
				if step % 6 == 5:
					id = ["attack", "defend", "potion", "mana", "attack"][step / 6 % 5]
				else:
					next += 1
				var s := War.skill(id)
				if s.get("kind") == "ULTIMATE":
					for k: String in now.skills.keys():
						if War.skill(k).kind == "ULTIMATE":
							now.skills.erase(k)
				if s:
					now.skills[id] = 5
				b.fight = now
				b.sync()
				turn = game.world.act("ultimate" if s.get("kind") == "ULTIMATE" else id, "")
			else:
				turn = game.world.enemy_turn()
			if turn.is_empty():
				if not Duel.hero_turn(now):
					_fail("ворог не зробив ходу")
					break
				continue
			lost.clear()
			b.show_turn(turn)
			shown[b.act] = shown.get(b.act, 0) + 1
			turns += 1
			var n := 0
			while b.busy() and n < 1500:
				var t0 := Time.get_ticks_usec()
				b.step(BEATS[(round_ + n) % 5])
				b.show_frame()
				var spent := Time.get_ticks_usec() - t0
				us += spent
				worst = maxi(worst, spent)
				frames += 1
				n += 1
				if not (b.hero.pose.tip.is_finite() and b.camera.position.is_finite() and b.foes.all(func(m: Figure) -> bool: return m.at.is_finite())):
					_fail("нескінченне число: " + b.act)
			if n >= 1500:
				_fail("завис показ: %s" % turn.action)
			var after: Dictionary = turn.after
			for u: Dictionary in turn.before.units:
				var v := Duel.unit(after, u.id)
				if v and turn.hits.has(u.id) and v.hp < u.hp and lost.get(u.id, 0) != u.hp - v.hp:
					_fail("%s %s: показано %d, у правилах %d" % [turn.action, u.id, lost.get(u.id, 0), u.hp - v.hp])
				if v and b.vital[u.id].hp != v.hp:
					_fail("%s: видиме здоров'я відстає" % turn.action)
		b.free()
	print("%d ходів, %d кадрів, у середньому %.2f мс, найдовший %.1f мс" % [turns, frames, us / 1000.0 / frames, worst / 1000.0])
	print("Показано: ", shown)
	print("Прогін пройдено" if bad == 0 else "Помилок: %d" % bad)
	quit(1 if bad else 0)


func _fail(words: String) -> void:
	bad += 1
	if bad < 15:
		printerr("ПОМИЛКА: ", words)


## Щоб у прогоні побували всі ролі й гурти від одного до п'яти ворогів.
static func _cast(f: Dictionary, k: int) -> void:
	var like: Dictionary = Duel.foes(f)[0]
	f.units = [Duel.hero(f)]
	for i in 1 + k % 5:
		var u: Dictionary = like.duplicate(true)
		u.role = ROLES[(k * 2 + i) % ROLES.size()]
		u.id = "e%d" % (i + 1)
		u.maxHp *= 3
		u.hp = u.maxHp
		f.units.append(u)
	f.current = "hero"
