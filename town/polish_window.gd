class_name PolishWindow
extends LiveWindow
## Майстерне гартування: якість речі до 120%.

var _id := -1


func _init() -> void:
	super("Майстерне гартування")
	dress(Kind.SHEET)


func build() -> Control:
	var world := Game.world
	var items := Game.gear.items.duplicate()
	items.sort_custom(func(a: Item, b: Item) -> bool: return a.worn and not b.worn)
	var i := Game.gear.find(_id)
	if i == null and items:
		i = items[0]
		_id = i.id
	var grid := HFlowContainer.new()
	for x: Item in items:
		var t := GearTile.new(x, 92)
		t.chosen = x.id == _id
		t.pressed.connect(func() -> void:
			_id = x.id
			redraw())
		grid.add_child(t)
	var kids: Array = [Ui.text("Бран підвищує якість на 5 пунктів за раз, щонайбільше до 120%. Рівень покращення зберігається.", 19, Tone.LILAC)]
	if i:
		var m := Loot.for_slot(i.slot)
		var have: int = world.w.materials.get(m, 0)
		var better := i.copy()
		better.quality = mini(120, i.quality + 5)
		var tile := GearTile.new(i, 170)
		tile.mouse_filter = MOUSE_FILTER_IGNORE
		kids.append(Ui.row([tile, Ui.column([Ui.text(i.title(), 23, Tone.TIERS[i.tier]), Ui.text("%d%%: %s" % [i.quality, i.stat_text()], 19)])], 14))
		if i.quality >= 120:
			kids.append(Ui.text("Найвища якість", 21, Tone.GOLD))
		elif i.broken:
			kids.append(Ui.text("Спершу відремонтуй річ.", 21, Tone.PEACH))
		elif Game.life.level < Item.MIN_LEVEL[i.tier]:
			kids.append(Ui.text("Потрібен рівень %d" % Item.MIN_LEVEL[i.tier], 21, Tone.PEACH))
		else:
			var price := Realm.polish_price(i)
			kids.append(Ui.text("Стане %d%%: %s" % [better.quality, better.stat_text()], 20, Tone.MINT))
			kids.append(Ui.fact("mat_" + m.to_lower(), War.row("materials", m).title, "%d / %d" % [have, i.tier + 2], Tone.MINT if have >= i.tier + 2 else Tone.PEACH))
			kids.append(Ui.off(Ui.button("Загартувати за %d золота" % price, world.city.bind("POLISH", i.id), "gem_coin"), Game.gear.gold < price or have < i.tier + 2))
	return panes([Ui.panel(Ui.column(kids))], [grid], .9)
