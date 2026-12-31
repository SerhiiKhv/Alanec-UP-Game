class_name Places
## Правки місць із data/places.json: де стоять таблички, який на них напис, яка картина й що на ній живе.
## Ключ = назва картини. Править їх майстерня «Місця».
## {"картина": {"art": інша картина, "spots": {табличка: {x, y, text}}, "live": [{kind, x, y, size, power, tone, when}]}}

const PATH := "res://data/places.json"

static var DATA: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(PATH))


static func of(art: String) -> Dictionary:
	return DATA.get(art, {})


static func art(name: String) -> String:
	return of(name).get("art", name)


static func spot(name: String, id: String) -> Dictionary:
	return of(name).get("spots", {}).get(id, {})


static func live(name: String) -> Array:
	return of(name).get("live", [])


## Порожні записи не зберігаються.
static func text() -> String:
	var out := {}
	for k: String in DATA:
		var q: Dictionary = DATA[k].duplicate(true)
		for part: String in q.keys():
			if not q[part]:
				q.erase(part)
		if q:
			out[k] = q
	var lines := PackedStringArray()
	for k: String in out:
		var parts := PackedStringArray()
		for p: String in out[k]:
			var v: Variant = out[k][p]
			if v is Array:
				parts.append("\t\t\"%s\": [\n%s\n\t\t]" % [p, ",\n".join(v.map(func(q: Dictionary) -> String: return "\t\t\t" + Motions.line(q)))])
			elif v is Dictionary:
				parts.append("\t\t\"%s\": {\n%s\n\t\t}" % [p, ",\n".join(v.keys().map(func(id: String) -> String: return "\t\t\t%s: %s" % [JSON.stringify(id), Motions.line(v[id])]))])
			else:
				parts.append("\t\t\"%s\": %s" % [p, JSON.stringify(v)])
		lines.append("\t\"%s\": {\n%s\n\t}" % [k, ",\n".join(parts)])
	return "{\n%s\n}\n" % ",\n".join(lines)
