class_name Dates
## Дні рахуються від 1 січня 1970 року, як у старій версії.

static func day(text: String) -> int:
	return int(Time.get_unix_time_from_datetime_string(text + "T00:00:00")) / 86400


static func text(day_: int) -> String:
	return Time.get_date_string_from_unix_time(day_ * 86400)


## 1 понеділок … 7 неділя.
static func weekday(day_: int) -> int:
	return posmod(day_ + 3, 7) + 1


static func monday(day_: int) -> int:
	return day_ - weekday(day_) + 1


## Рік і номер тижня за ISO: належність визначає четвер.
static func week(day_: int) -> Vector2i:
	var thursday := monday(day_) + 3
	var year: int = Time.get_date_dict_from_unix_time(thursday * 86400).year
	var first := day("%d-01-01" % year)
	return Vector2i(year, (thursday - first) / 7 + 1)


## Коротка дата для очей: 31.12.2026.
static func shown(day_: int) -> String:
	var d := Time.get_date_dict_from_unix_time(day_ * 86400)
	return "%02d.%02d.%d" % [d.day, d.month, d.year]


## Скільки лишилося: «2 дн. 5 год», «3 год 12 хв», «8 хв».
static func left(ms: int) -> String:
	var m := maxi(0, ceili(ms / 60000.0))
	if m >= 1440:
		return "%d дн. %d год" % [m / 1440, m % 1440 / 60]
	return "%d год %d хв" % [m / 60, m % 60] if m >= 60 else "%d хв" % m


## 1:05:09 або 5:09.
static func clock(seconds: int) -> String:
	return "%d:%02d:%02d" % [seconds / 3600, seconds / 60 % 60, seconds % 60] if seconds >= 3600 else "%d:%02d" % [seconds / 60, seconds % 60]
