class_name Figure
extends Node2D
## Спільне для бійців: одна сітка на кадр, матеріал зі світлом і силует для тіні.

var sheet: Sheet
var mesh := FigureMesh.new()
var ground := 532.0

@export var paint: Texture2D


func build(_out: FigureMesh) -> void:
	pass


func refresh() -> void:
	mesh.clear()
	build(mesh)
	queue_redraw()


func _draw() -> void:
	draw_on(get_canvas_item())


func draw_on(item: RID) -> void:
	if mesh.indices.is_empty():
		return
	RenderingServer.canvas_item_add_triangle_array(item, mesh.indices, mesh.points, mesh.colors, mesh.uvs, PackedInt32Array(), PackedFloat32Array(), paint.get_rid())


func look(name: StringName, value: Variant) -> void:
	(material as ShaderMaterial).set_shader_parameter(name, value)
