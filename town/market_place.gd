class_name MarketPlace
extends Scenery
## Ринкова площа: чотири крамниці й караван.


func _init() -> void:
	super("Ринкова площа", "wide_capital", true)
	picture.modulate = picture.modulate.darkened(.45)
	living.visible = false
	again = []


func extras() -> Array:
	return [Ui.button("Майстерня", func() -> void: open(WorkshopWindow.new()), "gem_gear", &"Tab"), wallet()]


func place() -> void:
	var cards := []
	var offers := Game.world.offers()
	for i in Shop.STALLS.size():
		var m: Array = Shop.STALLS[i]
		var stock := offers.filter(func(o: Dictionary) -> bool: return o.vendor == i)
		if i == 4 and stock.is_empty():
			continue
		var left := stock.filter(func(o: Dictionary) -> bool: return not Game.gear.bought.has(o.key)).size()
		var b := Button.new()
		b.theme_type_variation = &"Tab"
		b.mouse_filter = MOUSE_FILTER_PASS
		b.pressed.connect(func() -> void: open(Shop.new(i)))
		var pic := Ui.picture(m[2], 158)
		var art := AtlasTexture.new()
		art.atlas = pic.texture
		art.region = Rect2(0, 0, 1254, 400)
		pic.texture = art
		cards.append(Ui.fit(b, Ui.column([pic, Ui.fact("", m[0], "%d із %d" % [left, stock.size()], Tone.MINT if left else Tone.DIM), Ui.label(m[1], 18, Tone.DIM)], 3), Vector2(10, 10)))
	var grid := Ui.grid(3 if cards.size() > 4 else 2, cards, 14)
	for m: Array in [["left", 14], ["right", 14], ["top", 74], ["bottom", 10]]:
		_sheet.add_theme_constant_override("margin_" + m[0], m[1])
	_sheet.add_child(Ui.scroll(grid))
