@tool
class_name GuildBill
extends TextureButton
## Аркуш із замовленням на дошці гільдії.

## Котрий малюнок з аркуша 3 × 3.
@export_range(0, 8) var bill := 0:
	set(v):
		bill = v
		var t := AtlasTexture.new()
		t.atlas = preload("res://art/guild/guild_bills.webp")
		t.region = Rect2(v % 3 * 300, v / 3 * 300, 300, 300)
		texture_normal = t


func mark(words: String, color: Color, closed: bool) -> void:
	modulate = Color(.62, .55, .66) if closed else Color.WHITE
	$Mark.text = words
	$Mark.add_theme_color_override(&"font_color", color)
