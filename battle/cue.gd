class_name Cue
## Перетворює один хід правил на опис показу: хто, чим, кого, скільки шкоди, назва й колір.

const MIGHT := {"PHYSICAL": Magic.GOLD, "FIRE": Magic.HOT, "WATER": Magic.COLD, "LIGHTNING": Magic.VOLT, "LIGHT": Color(1, .84, .4, 0), "DARK": Color(.68, .32, 1, 0), "POISON": Color(.55, .95, .2, 0), "ARCANE": Color(.85, .5, 1, 0)}
const RAMPS := {"FIRE": "fire", "WATER": "ice", "LIGHTNING": "ice", "LIGHT": "sun", "DARK": "dark", "POISON": "venom", "ARCANE": "arcane", "PHYSICAL": "sun"}
const HEAL := Color(.4, 1, .7, 0)
const WARD := Color(.4, .78, 1, 0)


## {source, show, title, tint, ramp, targets, loss{id: {hp, shield, miss, notes}}, heavy, crit}
static func of(turn: Dictionary) -> Dictionary:
	var f: Dictionary = turn.before
	var after: Dictionary = turn.after
	var hits: Dictionary = turn.hits
	var mine: bool = not turn.get("enemy", false)
	var c := {"source": "hero" if mine else f.current, "loss": {}, "targets": [], "heavy": false, "all": false}
	if mine:
		_hero(c, f, turn)
	else:
		_foe(c, f, turn.action)
	c.gain = Duel.hero(after).shield - Duel.hero(f).shield
	for u: Dictionary in f.units:
		var n := Duel.unit(after, u.id)
		var hp: int = n.hp if n else 0 if u.id != "hero" and after.wave != f.wave else u.hp
		var shield: int = n.shield if n else 0
		var hit: Dictionary = hits.get(u.id, {})
		var notes := []
		if hit:
			if hit.critical:
				notes.append("Крит")
			if hit.weak:
				notes.append("Слабке місце")
			if hit.shattered:
				notes.append("Розкол льоду")
			if hit.reaction:
				notes.append(hit.reaction)
		if n and u.shield > 0 and Duel.has(n, "BREACH") and n.shield < u.shield:
			notes.append("Щит зламано")
		elif n and mine and Duel.charging(u) and not Duel.charging(n) and n.hp > 0:
			notes.append("Удар зірвано")
		c.loss[u.id] = {"hp": u.hp - hp, "shield": maxi(0, u.shield - shield) if hit else 0, "miss": c.strikes and u.id in c.targets and not hit, "notes": notes, "crit": hit.get("critical", false)}
	return c


static func _hero(c: Dictionary, f: Dictionary, turn: Dictionary) -> void:
	var action: String = turn.action
	var ult := Duel.ultimate(f)
	var s: Dictionary = ult if action == "ultimate" else War.skill(action)
	var type: String = s.type if s else "ARCANE" if action == "ultimate" else Duel.basic_type(f)
	var target := Duel.unit(f, turn.get("target", ""))
	if target.is_empty() or target.hp <= 0:
		for u: Dictionary in Duel.foes(f):
			if u.hp > 0:
				target = u
				break
	c.tint = MIGHT[type]
	c.ramp = RAMPS[type]
	c.strikes = true
	c.targets = [target.id]
	c.title = s.get("name", "")
	match action:
		"attack":
			c.show = "slash"
			c.heavy = Duel.finishable(target)
			c.title = "Завершальний удар" if c.heavy else "Удар клинком"
			return
		"sunder":
			c.show = "slash"
			c.title = "Пробиття щита"
			c.tint = WARD
			c.heavy = true
			return
		"defend", "potion", "mana":
			c.show = "ward" if action == "defend" else "blessing"
			c.title = {"defend": "Захист", "potion": "Зілля здоров'я", "mana": "Зілля мани"}[action]
			c.tint = WARD if action != "potion" else HEAL
			c.strikes = false
			c.targets = ["hero"]
			return
	if action == "ultimate" and s.is_empty():
		c.title = "Пробудження"
	c.strikes = s.is_empty() or s.mult > 0
	c.all = s.get("all", false)
	if c.all:
		c.targets = Duel.foes(f).filter(func(u: Dictionary) -> bool: return u.hp > 0).map(func(u: Dictionary) -> String: return u.id)
	if not c.strikes:
		var kind: bool = s.heal > 0 or s.shield > 0 or s.effect in ["POWER", "REGEN", "HASTE", "GUARD"]
		c.show = "blessing" if kind else "orbs"
		if kind:
			c.targets = ["hero"]
			c.tint = HEAL if s.heal > 0 else WARD if s.shield > 0 else c.tint
		return
	var magic: bool = s.get("magical", true)
	c.heavy = action == "ultimate"
	if not magic and type == "PHYSICAL":
		c.show = "slash"
	elif type == "FIRE":
		c.show = "meteor" if c.all or action == "ultimate" else "spear"
	elif type == "WATER":
		c.show = "shards"
	elif type == "LIGHTNING":
		c.show = "spark"
	elif c.all or action == "ultimate":
		c.show = "nova"
	else:
		c.show = "orbs" if magic else "slash"


static func _foe(c: Dictionary, f: Dictionary, action: String) -> void:
	var u := Duel.unit(f, f.current)
	c.title = action
	c.targets = ["hero"]
	c.strikes = true
	c.tint = MIGHT.PHYSICAL
	c.ramp = "fire"
	c.show = "strike"
	match action:
		"Підготовка":
			c.show = "charge"
			c.title = Duel.cast_title(u)
			c.tint = MIGHT[Duel.weak_point(u)] if u.role == "MAGE" else Color(1, .3, .5, 0)
			c.strikes = false
			c.targets = [u.id]
		"Лікування":
			c.show = "mend"
			c.tint = HEAL
			c.strikes = false
			c.targets = [u.id]
		"Щит":
			c.show = "brace"
			c.tint = WARD
			c.strikes = false
			c.targets = [u.id]
		"Магічна атака":
			c.show = "bolt"
			c.tint = MIGHT.ARCANE
			c.ramp = "arcane"
		"Вогняний вибух":
			c.show = "bolt"
			c.tint = MIGHT.FIRE
			c.heavy = true
		"Крижана голка":
			c.show = "bolt"
			c.tint = MIGHT.WATER
			c.ramp = "ice"
		"Потужний удар!":
			c.heavy = true
			c.tint = Color(1, .3, .5, 0)
		"Палаюча сокира":
			c.tint = MIGHT.FIRE
		_:
			if u.role == "HEALER":
				c.show = "bolt"
				c.tint = HEAL
				c.ramp = "venom"
