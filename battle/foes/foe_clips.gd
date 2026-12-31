class_name FoeClips
## Рухи ворогів із clips.json, правити в майстерні «Анімації». Ключ = [час, значення, форма]: s = плавно, i = розгін, o = гальмування.

const RIG := {
	"golem": {
		"root": [324.0, 575.0],
		"order": ["shinL", "shinR", "thighL", "thighR", "torso", "pelvis", "tab", "armUR", "armFR", "armUL", "armFL"],
		"bones": {"pelvis": [null, 320.0, 280.0], "torso": ["pelvis", 320.0, 246.0], "tab": ["pelvis", 320.0, 268.0], "armUL": ["torso", 152.0, 112.0], "armFL": ["armUL", 128.0, 238.0], "armUR": ["torso", 442.0, 112.0], "armFR": ["armUR", 512.0, 212.0]},
	},
	"shade": {
		"root": [215.0, 585.0],
		"chest": [185.0, 130.0],
		"neck": [190.0, 108.0],
		"shoulder": [166.0, 138.0],
		"elbow": [126.0, 194.0],
	},
}

const PATH := "res://battle/foes/clips.json"

## Кліпи strike, cast, mend, brace, hurt, dodge спільні для ворогів із шести поз:
## 0 спокій, 1 стійка, 2 замах, 3 випад, 4 удар прийнято, 5 чари.
static var DATA := Motions.read(PATH)
