class_name Motions
## Файли рухів: читання й запис так, щоб кожен ключ був окремим рядком і зміни було видно в Git.


static func read(path: String) -> Dictionary:
	return JSON.parse_string(FileAccess.get_file_as_string(path))


static func save(path: String, data: Dictionary) -> bool:
	var f := FileAccess.open(path, FileAccess.WRITE)
	return f != null and f.store_string(text(data))


static func text(data: Dictionary) -> String:
	var clips := PackedStringArray()
	for name: String in data:
		var parts := PackedStringArray()
		for k: String in data[name]:
			var v: Variant = data[name][k]
			if v is Array and v and v[0] is Array:
				var keys: Array = v.map(func(q: Array) -> String: return "\t\t\t" + _one(q))
				parts.append("\t\t\"%s\": [\n%s\n\t\t]" % [k, ",\n".join(keys)])
			else:
				parts.append("\t\t\"%s\": %s" % [k, _one(v)])
		clips.append("\t\"%s\": {\n%s\n\t}" % [name, ",\n".join(parts)])
	return "{\n%s\n}\n" % ",\n".join(clips)


static func _one(v: Variant) -> String:
	if v is Array:
		return "[%s]" % ", ".join(v.map(_one))
	if v is Dictionary:
		return "{%s}" % ", ".join(v.keys().map(func(k: String) -> String: return "\"%s\": %s" % [k, _one(v[k])]))
	if v is String:
		return JSON.stringify(v)
	return str(snappedf(v, .001)).trim_suffix(".0")
