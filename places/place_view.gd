class_name PlaceView
extends Node2D
## Сцена місця: картина (Picture), ефекти (Effects) і таблички (Signs). Відкривай у редакторі подвійним кліком.
## Гра знаходить табличку за назвою вузла, тож назви не змінюй. Рухати, перейменовувати напис і додавати ефекти можна вільно.

@onready var picture: Sprite2D = $Picture
@onready var effects: Node2D = $Effects
@onready var _signs: Control = $Signs


func area() -> Vector2:
	return picture.texture.get_size()


## Картина закриває весь екран, зайве виходить за край.
func fit(screen: Vector2) -> void:
	var art := area()
	var k := maxf(screen.x / art.x, screen.y / art.y)
	scale = Vector2(k, k)
	position = (screen - art * k) / 2


## Точка картини у точку екрана.
func on_screen(p: Vector2) -> Vector2:
	return transform * p


func signs() -> Array[PlaceSign]:
	var out: Array[PlaceSign] = []
	for n in _signs.get_children():
		if n is PlaceSign:
			out.append(n)
	return out


func sign_of(id: String) -> PlaceSign:
	return _signs.get_node(id) as PlaceSign


## Ховає таблички, яким гра ще не дала справи. Розповіді лишаються видимими завжди.
func clear() -> void:
	for s in signs():
		s.reset()


## Таблички не виходять за край екрана.
func tuck(screen: Vector2) -> void:
	for s in signs():
		s.tuck(Rect2(-position / scale + Vector2(8, 60) / scale, (screen - Vector2(16, 68)) / scale))
