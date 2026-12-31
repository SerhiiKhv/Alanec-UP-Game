extends RefCounted
## Що майстерня знає про персонажа: його рухи, доріжки, точки для мишки та як їх міняти.
## Точка = {id, title, at, pivot (для повороту), kind: "turn" або "move"}.

const NEAR := .012

var battle: Battle
var figure: Figure
var file: String
var data: Dictionary
var clip := ""


func names() -> Array:
	return data.keys()


func title(name: String) -> String:
	return name


func now() -> Dictionary:
	return data[clip]


## Доріжки: [ключ у файлі, назва].
func rows() -> Array:
	return []


## Доріжки, яких ще немає в русі.
func spare() -> Array:
	return []


func show_at(_t: float) -> void:
	pass


func advance(_dt: float) -> void:
	pass


func handles() -> Array:
	return []


func drag(_h: Dictionary, _from: Vector2, _to: Vector2, _t: float) -> void:
	pass


func add_key(_row: String, _t: float) -> int:
	return -1


## Поля ключа: [назва, шлях, від, до, крок] або [назва, шлях, [[значення, підпис]...]].
func fields(_row: String, _i: int) -> Array:
	return []


func read(row: String, i: int, path: Array) -> Variant:
	var k: Array = now()[row][i]
	return k[path[0]]


func write(row: String, i: int, path: Array, v: Variant) -> void:
	now()[row][i][path[0]] = v
	changed()


func changed() -> void:
	pass


## Порожньо, якщо рух можна зберігати.
func trouble() -> String:
	for q: Array in rows():
		var last := -1.0
		for k: Array in now()[q[0]]:
			if time_of(q[0], k) <= last and q[0] != "steps":
				return "%s: два ключі стоять в один час" % q[1]
			last = time_of(q[0], k)
	return ""


func time_of(row: String, k: Array) -> float:
	return k[1] if row == "steps" else k[0]


func set_time(row: String, i: int, t: float) -> void:
	var k: Array = now()[row][i]
	var len_: float = now().len
	if row == "steps":
		var long: float = k[2] - k[1]
		k[1] = snappedf(clampf(t, 0, len_ - long), .005)
		k[2] = snappedf(k[1] + long, .005)
	else:
		var low: float = now()[row][i - 1][0] + .01 if i > 0 else 0.0
		var high: float = now()[row][i + 1][0] - .01 if i < now()[row].size() - 1 else len_
		k[0] = snappedf(clampf(t, low, maxf(low, high)), .005)
	changed()


func remove(row: String, i: int) -> void:
	now()[row].remove_at(i)
	changed()


## Місце нового ключа; якщо поруч уже є ключ, повертає його.
func _slot(row: String, t: float) -> Array:
	var keys: Array = now()[row]
	for i in keys.size():
		if absf(keys[i][0] - t) < NEAR:
			return [i, true]
		if keys[i][0] > t:
			return [i, false]
	return [keys.size(), false]


static func swing(pivot: Vector2, from: Vector2, to: Vector2) -> float:
	return Calc.wrap_deg(Calc.heading(pivot, to) - Calc.heading(pivot, from))
