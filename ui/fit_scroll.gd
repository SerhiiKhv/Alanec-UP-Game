class_name FitScroll
extends ScrollContainer
## Прокрутка, висока рівно на свій вміст, але не вища за limit.

var _limit := 400.0
var _inside: Control


func _init(inside: Control, limit := 400.0) -> void:
	_limit = limit
	_inside = inside
	horizontal_scroll_mode = SCROLL_MODE_DISABLED
	size_flags_horizontal = SIZE_EXPAND_FILL
	inside.size_flags_horizontal = SIZE_EXPAND_FILL
	inside.minimum_size_changed.connect(_fit)
	add_child(inside)
	_fit()


func _fit() -> void:
	custom_minimum_size.y = minf(_inside.get_combined_minimum_size().y, _limit)
