class_name FaceTile
## Обличчя містян зі спільного аркуша 3 × 3.


static func portrait(frame: int, side: float, round_ := false) -> Control:
	var sheet := Ui.tex("kingdom_people")
	var cell := sheet.get_width() / 3
	var t := AtlasTexture.new()
	t.atlas = sheet
	t.region = Rect2(frame % 3 * cell + 5, frame / 3 * cell + 5, cell - 10, cell - 10)
	t.filter_clip = true
	var f := FacePlate.new()
	f.picture = t
	f.round_frame = round_
	f.custom_minimum_size = Vector2(side, side)
	f.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	return f
