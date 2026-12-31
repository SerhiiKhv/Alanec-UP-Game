class_name PlaceEffect
extends Node2D
## Живий ефект місця. Став його на картину, розмір міняй через Scale, колір і силу — через Modulate.

@export_enum("Завжди", "Удень", "Уночі") var when := 0

var _own := 1.0


func _ready() -> void:
	_own = modulate.a
	set_process(when > 0)
	if when:
		_process(0)


func _process(_dt: float) -> void:
	modulate.a = _own * (Game.air.light if when == 1 else 1 - Game.air.light)
	visible = modulate.a > .02
