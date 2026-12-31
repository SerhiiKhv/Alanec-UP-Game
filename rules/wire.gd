class_name Wire
## JSON без втрат: великі цілі числа (зерна розломів) не стають дробовими.

static var _big := RegEx.create_from_string("([:\\[,])(-?\\d{15,})(?=[,}\\]])")


static func read(text: String) -> Variant:
	return _whole(JSON.parse_string(_big.sub(text, "$1\"@$2\"", true)))


static func write(value: Variant) -> String:
	return JSON.stringify(value, "", true, true)


static func _whole(v: Variant) -> Variant:
	if v is float and v == floorf(v) and absf(v) < 1e15:
		return int(v)
	if v is String and v.begins_with("@") and v.substr(1).is_valid_int():
		return v.substr(1).to_int()
	if v is Array:
		for i in v.size():
			v[i] = _whole(v[i])
	elif v is Dictionary:
		for k: String in v:
			v[k] = _whole(v[k])
	return v


static func table(name: String) -> Dictionary:
	return _whole(JSON.parse_string(FileAccess.get_file_as_string("res://data/%s.json" % name)))
