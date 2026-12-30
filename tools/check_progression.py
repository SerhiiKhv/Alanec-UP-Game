#!/usr/bin/env python3
"""Dependency-free source-level checks; these do not replace Kotlin/Android tests."""
from pathlib import Path
import re
import sys
import zipfile
from art import drawables, resource_path

images = drawables()

root = Path(__file__).resolve().parent.parent
src = root / "app/src/main/java/com/example/sololeveling"
game = (src / "Game.kt").read_text(encoding="utf-8")
real = (src / "RealLifeProgress.kt").read_text(encoding="utf-8")
battle = (src / "CombatProgress.kt").read_text(encoding="utf-8")
gear = (src / "Gear.kt").read_text(encoding="utf-8")

def method(name, source=game):
    match = re.search(r"^    (?:private |internal )?fun " + name + r"\(", source, re.M)
    assert match, name
    rest = source[match.end():]
    end = re.search(r"^    (?:private |internal )?(?:fun |val |var |// ----)", rest, re.M)
    return rest[:end.start()] if end else rest

# Canonical active real task lookup, and no equipment XP in each award path.
for name, source, formula in [
    ("complete", "quests().firstOrNull", "xpForActivity(q.xp, dayDiff)"),
    ("completeBoss", "bossTasks().firstOrNull", "xpForActivity(q.xp, weekDiff)"),
    ("completeCustom", "customs.firstOrNull", "xpForActivity(c.xp, dayDiff)")
]:
    m = method(name)
    assert source in m and formula in m, name
    assert "requested.id" in m and "currentDay()" in m, name
    assert "combatXpBonus" not in m and "xpBonus(" not in m, name
    assert "earnReal(" in m, name

assert "xpForActivity" in method("previewXp")
assert "xpForActivity" in method("previewCustomXp")
assert "bonuses()" not in method("previewXp")
assert "bonuses()" not in method("previewCustomXp")
assert "realActionConfirmed" in method("addCustom")
assert "examTasks().all" in method("passExam")
assert "realLife.passRankExam()" in method("passExam")
assert "bwin_real_v2" in real and '"bwin"' in real
assert "RealChallengeGrant.fromSaved" in method("undoBoss")
assert "RealChallengeGrant.newGrant" in method("completeBoss")

# Equipment and battle paths cannot write the main progression.
for name in ["buy", "sell", "dismantle", "equip", "unequip", "repair",
             "upgrade", "grantLoot", "acceptFight", "startBattle", "combatAction", "playTurn", "finishPlayback", "applyRes", "useRecipe", "makeFormula", "toggleFormula", "chooseForm",
             "upgradeHome", "changeHome", "selectPet", "exhibit", "dispatch", "collectTrip"]:
    body = method(name)
    assert not re.search(r"earnReal\(|reverseReal\(|realLife\s*=|passRankExam\(", body), name

assert "acceptFight(result)" in method("playTurn")
assert "acceptFight(" not in method("finishPlayback")
assert "combatProgress.earnBattleXp" in method("acceptFight")
assert "private var realLife by mutableStateOf" in game
assert "private var combatProgress by mutableStateOf" in game
for field in ["xp", "cStr", "cEnd", "cInt", "cDisc", "examIdx", "combatXp"]:
    assert re.search(r"\bval " + field + r": Int get\(\)", game), field
    assert '.putInt("' + field + '",' in game, field
    assert 'sp.getInt("' + field + '",' in game, field

assert not re.search(r"\b(xp|cStr|cEnd|cInt|cDisc|examIdx)\s*(?:\+=|-=)", game)
assert "fun combatXpBonus" in gear and "fun xpBonus(" not in gear
assert "bonuses.combatXpBonus" in battle
assert not re.search(r"\b(?:Bonuses|GearData|CombatProgress)\b", re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", real))
assert not re.search(r"\bRealLifeProgress\b", re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", battle))
assert not re.search(r'"(?:STR|END|INT|DISC)"', gear)

# Only the human protagonist's existing assets are intentionally replaceable in this release.
def human_art(entry):
    folder="app/src/main/res/drawable-nodpi/"
    if not entry.startswith(folder):
        return False
    return bool(re.fullmatch(r"hero_avatar[.]png|(?:hero_balcony(?:_day)?|face_hero|actor_hero|(?:actor_rise|rise(?:_face|_day)?)_[0-5])[.]webp", entry[len(folder):]))

def check_human_art(entry):
    data=resource_path(entry, images).read_bytes()
    if entry.endswith(".png"):
        assert data.startswith(bytes.fromhex("89504e470d0a1a0a")), entry
        width,height=(int.from_bytes(data[i:i+4],"big") for i in (16,20))
    else:
        assert data[0:4]==b"RIFF" and data[8:12]==b"WEBP",entry
        if data[12:16]==b"VP8X":
            width,height=(int.from_bytes(data[i:i+3],"little")+1 for i in (24,27))
        else:
            assert data[12:16]==b"VP8 " and data[23:26]==bytes.fromhex("9d012a"),entry
            width,height=(int.from_bytes(data[i:i+2],"little")&0x3fff for i in (26,28))
    if entry.endswith("/alanec_combat.webp"):
        assert (width,height)==(1536,1024) and b"ALPH" in data,entry
    elif "/actor_" in entry:
        assert (width,height)==(1068,712) and b"ALPH" in data,entry
    elif "/dress_" in entry:
        assert 200 <= width <= 480 and 800 <= height <= 1024 and b"ALPH" in data,entry
    elif "face" in entry or "avatar" in entry or "/portrait_" in entry:
        assert width==height and width>=120,entry
    else:
        assert width>=400 and 1.45 < height/width < 1.55,entry

# Android resource references and tests exist.
res = root / "app/src/main/res"
names = set(images)
used = set()
for p in [*src.glob("*.kt"), *src.glob("*.java")]:
    used.update(re.findall(r"\bR\.drawable\.([a-z0-9_]+)", p.read_text(encoding="utf-8")))
assert not (used - names), used - names
test = root / "app/src/test/java/com/example/sololeveling/ProgressionTest.kt"
assert test.read_text(encoding="utf-8").count("@Test") == 7

# Optional check against previous release: save-key and graphic compatibility.
if len(sys.argv) > 1:
    with zipfile.ZipFile(sys.argv[1]) as z:
        old_game = z.read("app/src/main/java/com/example/sololeveling/Game.kt").decode("utf-8")
        old_keys = set(re.findall(r'\.put(?:Int|String|Boolean)\("([^"]+)"', old_game))
        new_keys = set(re.findall(r'\.put(?:Int|String|Boolean)\("([^"]+)"', game))
        assert new_keys == old_keys | {"armoryV1","lifeV1"}
        assert 'dailyQuest(it)' in method("quests") and 'resting' in method("quests")
        assert 'if (!resting && quests().all' in method("complete")
        assert 'LifeCodec.read' in game and 'life.encoded' in game
        # Direct loot replaces chest grants. Keep XP calculation, rollback and rank rules exact.
        for name in ("earnReal","reverseReal","undo","undoBoss","undoCustom","passExam",
                     "previewXp","previewGold","previewCustomXp","completeCustom","bossTasks"):
            assert method(name)==method(name,old_game), name
        for condition in ("g2.dailyDay != day","g2.bossChestWeek != week","g2.qMark + 25",
                          "g2.perfWeekChest != week","t > g2.rankMark"):
            assert condition in game, condition
        assert "openChest" not in game and "buyChest" not in game
        assert "gear.convertLegacy()" in method("roll")
        assert "grantLoot(" in method("complete") and "grantLoot(" in method("completeBoss")
        assert "f.victoryLoot(gear,level," in method("acceptFight")
        previous = re.findall(r'^    Ex\("[SE].*', old_game, re.M)
        catalog = re.sub(r', ExerciseEquipment\.[A-Z]+\)', ')', game)
        # Older baselines lack equipment metadata. Newer ones must retain it verbatim.
        assert all(row.rstrip(",") in game or row.rstrip(",") in catalog for row in previous)
        old_gear = z.read("app/src/main/java/com/example/sololeveling/Gear.kt").decode("utf-8")
        # Item and gear save fields and their positional encodings must remain compatible.
        def equipment_format(text):
            return text[text.index("data class Item("):text.index("data class Bonuses(")]
        assert equipment_format(gear)==equipment_format(old_gear).replace('GearCatalog.INDEPENDENT) "Без комплекту"','GearCatalog.UNIVERSAL) "Універсальний комплект «${GearCatalog.universalName(variant)}»"').replace('2 -> "−${pct(v)} втрати міцності"', '2,7 -> "−${pct(v)} втрати міцності"')
        for key in ("mainVal","secVal","minLevel","price","shardVal"):
            baseline = next(line for line in old_gear.splitlines() if line.startswith("    val "+key+" ="))
            assert baseline in gear
        for name in ("equipItem","upgradeItem","dismantleItem","sellItem","repairItem"):
            def gear_method(source):
                return source.split("fun "+name+"(",1)[1].split("\n}",1)[0]
            assert gear_method(gear)==gear_method(old_gear), name
        # The armory now rotates five slot types. Vendor ids and purchased-lot keys must stay stable.
        def lot_keys(text):
            return [line.strip() for line in text.splitlines() if 'result.add(pick(' in line or 'key.startsWith(' in line or 'int FORGE=' in line]
        assert lot_keys((src / "MarketStock.java").read_text()) == lot_keys(z.read("app/src/main/java/com/example/sololeveling/MarketStock.java").decode())
        assert not old_keys - new_keys, old_keys - new_keys
        # Only the superseded per-slot renderer and its offline overlays can disappear.
        for entry in z.namelist():
            if entry == "app/debug.keystore" or entry.startswith(("art/", ".github/")):
                continue
            if entry in ("app/src/main/java/com/example/sololeveling/FitSheets.kt",
                         "tools/wardrobe/Tailor.java","tools/wardrobe/rebuild.sh") or re.fullmatch(
                    r"app/src/main/res/drawable-nodpi/(?:fit_(?:legs|boots|ring|chain|chest)_[0-9]+|wear_(?:(?:head|body|limb)_[0-9]+|(?:basic|art|myth)_(?:claw|dagger|shield)))[.]webp",entry):
                assert "enum class SetLook" in (src/"WearPlan.kt").read_text()
                continue
            if not entry.endswith("/"):
                # The former zoomable Java view was replaced by the Compose tree.
                if entry == "app/src/main/java/com/example/sololeveling/SkillAtlasView.java":
                    assert "internal fun SkillTree(" in (src / "SkillTree.kt").read_text(encoding="utf-8")
                    assert "SkillTree(graph,selectedSkill" in (src / "BattleUi.kt").read_text(encoding="utf-8")
                else:
                    assert resource_path(entry, images).is_file(), entry
            if entry.startswith("app/src/main/res/") and not entry.endswith("/"):
                if human_art(entry):
                    check_human_art(entry)
                elif entry in ("app/src/main/res/drawable-nodpi/market_square.webp",
                             "app/src/main/res/drawable-nodpi/atlas_world.webp"):
                    # These two maps share a coordinate space. Check their WebP VP8 frame size.
                    data = resource_path(entry, images).read_bytes()
                    assert data[8:16] == b"WEBPVP8 " and data[23:26] == bytes.fromhex("9d012a")
                    assert tuple(int.from_bytes(data[i:i+2], "little") & 0x3fff for i in (26, 28)) == (941, 1672)
                else:
                    assert resource_path(entry, images).read_bytes() == z.read(entry), entry
        for name in ["app/src/main/java/com/example/sololeveling/RealLifeProgress.kt", "app/src/main/java/com/example/sololeveling/CombatProgress.kt", "app/src/main/AndroidManifest.xml",
                     "build.gradle.kts", "settings.gradle.kts", "gradle.properties"]:
            assert (root / name).read_bytes() == z.read(name), name

print("PASS: real/combat source boundaries, canonical reward paths, save keys, resources, test sources.")

# Combat content, independent award boundary and persistent settlement.
skills = (src / "BattleSkills.kt").read_text(encoding="utf-8")
ids = re.findall(r'\b[apu]\("([a-z0-9_]+)"', skills)
assert len(ids) == len(set(ids)) == 108, len(ids)
assert game.count("combatProgress.earnBattleXp(") == 1
settle = method("acceptFight")
assert "f.status == FightStatus.WON" in settle
assert "if (!training && rift != null)" in settle
assert "world.rifts.filterNot { it.id==rift.id }" in settle
assert "save(sync" not in settle
assert re.search(r"battleWorld=world.copy\(result=result\)[\s\S]*?hearVictory\(rift,today\)\s+save\(\)",settle)
assert "backups.persist(sync)" in method("save")
assert "BattleStorage.encode(savedWorld)" in method("save").split("backups.persist(sync)")[1]
assert "battleWorld.finishInvasion" in settle
assert "battleWorld.events.firstOrNull" in method("startBattle")
assert "save(sync = true)" in method("useRecipe")
assert "combatProgress" not in method("useRecipe")
assert ".putString(\"battleWorldV1\"" in game
assert 'sp.getString("battleWorldV1"' in game
assert "internal fun recordCombatVictory" not in game
print("PASS: 108 unique skill IDs, guarded settlement, combat save field.")


assert "save(sync=true)" in method("upgradeHome")
assert "battleWorld.renovate(gear,expected)" in method("upgradeHome")
assert "featured" not in (src/"HeroUi.kt").read_text()
assert "0x9bff754a" not in (src/"WorldSky.kt").read_text().lower()
print("PASS: home purchase guard, uniform hero shortcuts and twilight overlay.")

# Check every full-body look against the live renderer, including the neutral fallback.
looks=(src / "WearPlan.kt").read_text(encoding="utf-8")
renderer=(src / "ArenaArt.java").read_text(encoding="utf-8")
roles=re.findall(r'^    [A-Z_]+\("([A-Z_]+)",R\.drawable\.(\w+)',looks,re.M)
sheets=re.findall(r'sheets\.put\("([A-Z_]+)",new Sheet\(R\.drawable\.(\w+),new int\[\]\{([0-9,]+)\},([0-9.f,]+)\)\);',renderer)
assert len(roles)==len(set(x for x,_ in roles))==len(set(x for _,x in roles))==29
seen=set()
for role,face in roles:
    matches=[s for s in sheets if s[0]==role]
    assert len(matches)==1,role
    _,art,heights,pivots=matches[0]
    if role!="PLAIN":
        outfit=face.removeprefix("portrait_")
        assert face=="portrait_"+outfit and art=="actor_up_"+outfit,role
        assert f'"{role}",R.drawable.{face},R.drawable.dress_{outfit},' in looks, role
        check_human_art("app/src/main/res/drawable-nodpi/dress_"+outfit+".webp")
    assert art not in seen,role
    seen.add(art)
    assert len(heights.split(','))==len(pivots.split(','))==6
    cell=512 if art=="alanec_combat" else 356
    assert all(0<int(h)<=cell for h in heights.split(','))
    assert all(0<float(p.rstrip('f'))<1 for p in pivots.split(','))
    for resource in (art,face):
        check_human_art("app/src/main/res/drawable-nodpi/"+resource+".webp")
print("PASS: 28 sets + base, 29 distinct portraits and registered six-pose sheets.")

# Verify the decoded size and alpha layout used by the runtime shaders and hit targets.
for key, size, alpha in [
    ("alanec_day",(1774,887),False), ("alanec_night",(1774,887),False),
    ("alanec_hero",(1024,1536),True), ("alanec_combat",(1536,1024),True),
    ("guild_hall",(1858,846),False), ("plaza_room_4",(1254,623),False)
]:
    data=images[key].read_bytes()
    assert data[8:12]==b"WEBP",key
    if data[12:16]==b"VP8X":
        actual=tuple(int.from_bytes(data[i:i+3],"little")+1 for i in (24,27))
    else:
        assert data[12:16]==b"VP8 ",key
        actual=tuple(int.from_bytes(data[i:i+2],"little") & 0x3fff for i in (26,28))
    assert actual==size and (data[12:16]==b"VP8X" and bool(data[20]&16))==alpha,key

theme=(src/"Amethyst.kt").read_text(encoding="utf-8")
colors=dict(re.findall(r"val (\w+) = Color\(0xFF([0-9A-F]{6})\)",theme))
def luminance(key):
    def linear(channel):
        v=channel/255
        return v/12.92 if v<=0.04045 else ((v+0.055)/1.055)**2.4
    return sum(k*linear(v) for k,v in zip((.2126,.7152,.0722),bytes.fromhex(colors[key])))
stops=re.search(r"raisedSurface = Brush.verticalGradient\(listOf\(([^)]+)\)",theme)
assert stops
contrast=(luminance("Dim")+.05)/(max(luminance(s.strip()) for s in stops[1].split(","))+.05)
assert contrast>=4.5,contrast
print(f"PASS: WebP dimensions, alpha and active panel contrast {contrast:.2f}:1")
