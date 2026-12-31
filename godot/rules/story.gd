class_name Story
## «Два береги» та розмови з містянами. Тексти в data/stories.json.
## Хроніка в збереженні: «сцена|рядок|перший свідок|вузол|повтор».

static var _table := {}


static func table() -> Dictionary:
	if _table.is_empty():
		_table = Wire.table("stories")
	return _table


static func row(group: String, key: String) -> Dictionary:
	for q: Dictionary in table()[group]:
		if q.key == key:
			return q
	return {}


static func chronicle(text: String) -> Dictionary:
	var p := (text if text else "0|0|-|-|0").split("|")
	return {"scene": p[0].to_int(), "line": p[1].to_int(), "first": "" if p[2] == "-" else p[2], "knot": "" if p[3] == "-" else p[3], "retry": p[4] == "1"}


static func encode(c: Dictionary) -> String:
	return "%d|%d|%s|%s|%d" % [c.scene, c.line, c.first if c.first else "-", c.knot if c.knot else "-", int(c.retry)]


static func episodes(c: Dictionary) -> Array:
	var e: Dictionary = table().episodes
	var out := [e.library, e[c.first] if c.first else e.bridge, e.ghost, e.choice]
	return out + [e[c.knot]] if c.knot else out


static func beat(c: Dictionary) -> Dictionary:
	var all := episodes(c)
	return all[c.scene].beats[c.line] if c.scene < all.size() else {}


static func finished(c: Dictionary) -> bool:
	return c.scene == 5


static func advance(c: Dictionary) -> bool:
	if beat(c).get("ask") != "NEXT":
		return false
	if c.line == episodes(c)[c.scene].beats.size() - 1:
		c.scene += 1
		c.line = 0
	else:
		c.line += 1
	return true


static func ask(c: Dictionary, who: String) -> bool:
	if beat(c).get("ask") != "QUESTION" or c.first:
		return false
	c.first = who
	c.line += 1
	return true


static func tie(c: Dictionary, knot: String) -> bool:
	if beat(c).get("ask") != "KNOT" or c.knot:
		return false
	c.knot = knot
	c.scene = 4
	c.line = 0
	return true


# ---------------------------------------------------------------- містяни
# «день|відповіді Лії|сьогодні|відповіді Брана|сьогодні|гості|новини|перемога»

static func people(text: String, today: int) -> Dictionary:
	var p := (text if text else "-9223372036854775808||0||0|---|0|").split("|")
	var q := {"day": p[0].to_int(), "LIA": [p[1], p[2].to_int()], "BRAN": [p[3], p[4].to_int()], "guests": p[5], "news": p[6].to_int(), "victory": p[7]}
	if today > q.day:
		q.day = today
		q.LIA[1] = 0
		q.BRAN[1] = 0
		q.guests = "---"
		q.news = 0
	return q


static func encode_people(q: Dictionary) -> String:
	return "|".join(PackedStringArray([str(q.day), q.LIA[0], str(q.LIA[1]), q.BRAN[0], str(q.BRAN[1]), q.guests, str(q.news), q.victory]))


static func trust(q: Dictionary, who: String) -> int:
	return mini(4, q[who][0].length())


static func can_talk(q: Dictionary, who: String) -> bool:
	return q[who][0].length() < 5 and q[who][1] < mini(5, 1 + q.news + 3 - q.guests.count("-"))


static func fresh_news(w: Dictionary, today: int, victory := "") -> void:
	var q := people(w.peopleV1, today)
	q.news = mini(4, q.news + 1)
	if victory:
		q.victory = victory
	w.peopleV1 = encode_people(q)


static func hear_victory(w: Dictionary, r: Dictionary, today: int) -> void:
	if not w.result or not w.result.won or w.fight:
		return
	var n := War.cup(r)
	if r.type == "TRAINING" and (n == 0 or w.district.arenaDay != today or w.district.wins != n):
		return
	fresh_news(w, today, "Колізей · раунд %d із 3" % n if n else "Патруль · " + War.incident(r).title if r.danger >= 0 else War.trial_title(r.trail, r.step) if r.trail
		else "Сховище відлунь" if War.is_vault(r) else "%s · %s" % [War.row("rifts", r.type).label, War.region(r).short])


## Глава розмови з урахуванням попередньої відповіді.
static func chapter(who: String, index: int, answers: String) -> Dictionary:
	return row("residents", who).chapters[index][answers[index - 1].to_int() if index > 0 else 0]


static func greeting(who: String, level: int, sun: int) -> String:
	return row("residents", who).greet[level][0 if sun <= 1 else 2 if sun >= 4 else 1]


static func news(w: Dictionary, q: Dictionary, who: String) -> Array:
	var t: Dictionary = row("residents", who).news
	var out := []
	var knot: String = chronicle(w.twoShoresV1).knot
	if knot:
		out.append(t.knot[knot])
	if q.victory:
		var pick: Dictionary = t.victory[4][1]
		for k: Array in t.victory:
			if q.victory.begins_with(k[0]):
				pick = k[1]
				break
		out.append({"text": "«%s». %s" % [q.victory, pick.text.get_slice("». ", 1)], "mood": pick.mood})
	elif w.records.wins > 0:
		out.append({"text": t.wins.text.replace("777", str(w.records.wins)), "mood": t.wins.mood})
	var guest := row("guests", "COURIER" if who == "LIA" else "PARTY")
	var said: String = q.guests[guest.slot]
	if said != "-":
		out.append({"text": t.told.text.replace(t.advice, guest.talk[posmod(q.day, 2)].a[said.to_int()].text), "mood": t.told.mood})
	elif q.guests != "---":
		out.append(t.heard)
	return out
