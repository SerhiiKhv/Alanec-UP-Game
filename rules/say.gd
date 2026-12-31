class_name Say
## Числа словами та округлення, однакові зі старою версією гри.

## Половина завжди вгору, як у старій версії.
static func round_up(v: float) -> int:
	return floori(v + .5)


static func tenth(v: float) -> String:
	return "%.1f" % (round_up(v * 10) / 10.0)


static func percent(v: float) -> String:
	var x := round_up(v * 1000)
	return "%d%%" % (x / 10) if x % 10 == 0 else "%.1f%%" % (x / 10.0)
