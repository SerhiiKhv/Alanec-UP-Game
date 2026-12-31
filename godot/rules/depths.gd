class_name Depths
## Загадки підземель. Одна й та сама спроба завжди дає ту саму загадку.

static func accepts(p: Dictionary, input: Array) -> bool:
	if not p.unordered:
		return input == p.answer
	var a := input.duplicate()
	var b: Array = p.answer.duplicate()
	a.sort()
	b.sort()
	return a == b


static func puzzle(path: String, r: Dictionary) -> Dictionary:
	var rng := JavaRandom.new(r.seed ^ (r.tries * 7919) ^ (War.order("descents", path) * 31337))
	var o := rng.shuffle([0, 1, 2, 3])
	if path == "TIDE":
		var runes := ["Місяць", "Хвиля", "Якір", "Зірка"]
		return {"task": "Торкнися чотирьох рун у правильному порядку.", "clues": ["«%s» звучить одразу після «%s»." % [runes[o[2]], runes[o[1]]],
			"«%s» лунає останньою." % runes[o[3]], "«%s» звучить раніше за «%s»." % [runes[o[0]], runes[o[1]]]],
			"options": runes, "answer": o, "hint": "Почни з руни «%s». Далі шукай пару, яка звучить поспіль." % runes[o[0]], "unordered": false}
	if path == "FORGE":
		var offset := rng.next_int(6)
		var w := rng.shuffle([2 + offset, 3 + offset, 5 + offset, 9 + offset])
		var total: int = w[o[0]] + w[o[1]]
		var counter := 2 + rng.next_int(5)
		return {"task": "Поклади дві гирі на праву шальку, щоб урівноважити терези.", "clues": ["На лівій шальці лежить злиток вагою %d кг." % (total + counter),
			"На правій уже є молот вагою %d кг." % counter], "options": w.map(func(x: int) -> String: return "%d кг" % x), "answer": [o[0], o[1]],
			"hint": "Бракує %d кг. Порядок гир не має значення." % total, "unordered": true}
	var doors := ["Мідь", "Срібло", "Золото"]
	var d := o.filter(func(x: int) -> bool: return x < 3)
	return {"task": "Лише один свідок каже правду. За якими дверима печатка?", "clues": rng.shuffle(["Вартовий каже «За дверима з написом “%s”»." % doors[d[1]],
		"Жрець каже «Точно не за дверима “%s”»." % doors[d[0]], "Коваль каже «Не за дверима “%s”»." % doors[d[2]]]),
		"options": doors, "answer": [d[0]], "hint": "Підстав кожні двері в усі три свідчення. Правдивим має лишитися одне.", "unordered": false}
