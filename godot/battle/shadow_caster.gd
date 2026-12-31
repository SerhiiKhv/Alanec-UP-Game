class_name ShadowCaster
extends Node2D
## Кладе силуети бійців на підлогу. Малює в зменшений SubViewport.

const LEAN := 0.34
const FLAT := 0.155

@export var fighters: Array[Figure] = []


func _draw() -> void:
	var item := get_canvas_item()
	for f in fighters:
		var g := f.ground
		var lay := Transform2D(Vector2(1, 0), Vector2(-LEAN, -FLAT), Vector2(g * LEAN, g + g * FLAT))
		RenderingServer.canvas_item_add_set_transform(item, lay)
		f.draw_on(item)
