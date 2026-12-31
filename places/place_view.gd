class_name PlaceView
extends Node2D
## Сцена місця: картина (Picture), ефекти (Effects) і таблички (Signs). Відкривай у редакторі подвійним кліком.
## Гра знаходить табличку за назвою вузла, тож назви не змінюй. Рухати, перейменовувати напис і додавати ефекти можна вільно.

## Показувати всю картину, а не обрізати її під екран.
@export var whole := false

@onready var picture: Sprite2D = $Picture
@onready var effects: Node2D = $Effects
@onready var _signs: Control = $Signs


func area() -> Vector2:
	return picture.texture.get_size()


## Картина закриває весь екран, зайве виходить за край. Таблички на екрані завжди одного розміру.
func fit(screen: Vector2) -> void:
	var art := area()
	var k := Vector2(screen.x / art.x, screen.y / art.y)
	set_lens(minf(k.x, k.y) if whole else maxf(k.x, k.y), screen / 2)


## Масштаб картини й точка екрана, де її середина.
func set_lens(k: float, middle: Vector2) -> void:
	scale = Vector2(k, k)
	position = middle - area() * k / 2
	for s in signs():
		if s.look != 6:
			s.scale = Vector2.ONE / k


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
		s.tuck(Rect2((Vector2(14, 6) - position) / scale, (screen - Vector2(28, 14)) / scale))


## Прозорість усіх табличок разом і чи можна їх натискати.
func veil(alpha: float) -> void:
	_signs.modulate.a = alpha
	_signs.visible = alpha > .01
