# Карта коду

Один модуль Android `app`, Kotlin і Jetpack Compose. Візуалізацію арени виконує також Java View. Стан сесії координує `Game.kt`. Зміни екранів не потребують перепакування ілюстрацій.

**[Код застосунку](app/src/main/java/com/example/sololeveling)** · **[Модульні тести](app/src/test/java/com/example/sololeveling)** · **[Ресурси](app/src/main/res)**

У таблиці імена файлів усередині пакета `com.example.sololeveling` подано без розширення. Усі тести мають суфікс `Test.kt`.

| Задача | Де читати й змінювати | З чого почати перевірку |
|---|---|---|
| Горизонтальний режим, бічна навігація, панорами | AndroidManifest.xml, MainActivity, RealmUi, GameWindows, CapitalMap, CapitalPlan, IllustratedMap | WideWorldTest, CapitalPlanTest |
| Спільні панелі, сцена героя, шкали, фільтри квестів і досягнень | Amethyst, ChapterUi, CompletionFilter, RealmUi | ChapterTest |
| Жива тераса, камера, вітер, світло та трофеї | HeroUi, TerraceScene, TerraceMotion, FaceLight, TerraceAir, TerraceHeraldry, WorldSky, LivingWorld, EstateUi | TerraceMotionTest, LivingWorldTest, HeroFrameTest |
| Переходи погоди й атмосферні явища | LivingWorld, CapitalMap, WorldSky, SkyWonders, HeroUi | AtmosphereTest, LivingWorldTest |
| Музика, оточення, бойові й інтерфейсні звуки | KingdomAudio, SoundPlan, SettingsUi, BattleUi, res/raw | AtmosphereTest |
| Переходи, відгук кнопок, показ нагород | AlanecMotion, GameWindows, RewardPresentation, RewardUi, Game, BattleUi | RewardPresentationTest, ProgressionTest, WillTest |
| Профіль, звіт, налаштування | HeroUi, FeaturesUi, SettingsUi, RealmUi | HeroFrameTest, ProgressionTest |
| Навігація, щоденні та тижневі завдання | MainActivity, Game, QuestAlternatives, QuestIcons, ExerciseGroups | ExercisePickerTest, QuestGearUpdateTest |
| Рівень, іспити, реальний і бойовий XP | RealLifeProgress, CombatProgress, Extras, Game | ProgressionTest |
| Підходи, програми, дні відпочинку | TrainingUi, ProgramsUi, Life, WorkoutPlan, WorkoutCodec | LifeTest, WorkoutPlanTest |
| Англійська та словник | StudyUi, WordTopicsUi, Language, WordTopics, Life | WordTopicsTest, LifeTest |
| Особисті цілі, рекорди й трофеї | PersonalUi, PersonalPath, PathCodec, EstateUi | PersonalPathTest |
| Есенція, вівтарі, експедиція духа | WillUi, Will, Game, BattleStorage | WillTest |
| Герой, спорядження, збройна палата | HeroUi, HeroFrame, GearUi, Gear, GearCatalog, BagTools, Armory, ArmoryUi, HeroGrowth, RewardUi | HeroFrameTest, ArmoryTest, WearPlanTest, HeroStyleTest |
| Пози, комплекти та анімації | WearPlan, SetTalents, OutfitArt, OutfitCatalog, HeroStyle, HeroMarks, ArenaArt, ArenaMotion | TailoringTest, VisualCombatTest, HeroStyleTest |
| Мапи, події, розломи й нашестя | AtlasUi, FrontierUi, IllustratedMap, WorldSky, LivingWorld, BattleWorld, Locations, HuntRules | IllustratedMapTest, LivingWorldTest, LocationTest |
| Глибини підземель, печатки й кімнати | Depths, DepthsUi, AtlasUi, BattleUi, BattleEngine, BattleStorage, Game | DepthsTest |
| Бій, черга ходів і шкода | BattleUi, BattleEngine, BattleTactics, BattleDamage, BattleDifficulty, CombatMath, EncounterHealth | BattleEngineTest, BattleTacticsTest, DamagePreviewTest, EnemyHealthTest |
| Арена та ефекти | BattleArenaView, ArenaEffects, ArenaHudLayout, CinemaUi, CinemaStage, CinemaArt, ArenaMesh, BattlePresentation | VisualCombatTest, ArenaCommandTest, tools/CinemaSmoke.java, tools/check.py |
| Навички, ремесло, пробудження | SkillTree, BattleSkills, SkillIcons, Mastery, MasteryUi, Loot, Locations | MasteryTest, LocationTest |
| Хроніки героя, діалоги, Перший міст і журнал | TwoShores, Chronicle, StoryArt, ChronicleUi, ReadingUi, CapitalUi, DistrictUi, Game, BattleStorage | ChronicleTest, StoryTestModeTest |
| Столиця, площа, камера та огляд інтер’єрів | CapitalUi, CapitalMap, CapitalPlan, CapitalLife, CityDetails, InteriorUi, GuildUi | CapitalPlanTest, CapitalLifeTest, WideWorldTest |
| Крамниці, продавці, бібліотека, Колізей | DistrictUi, ReadingUi, District, DistrictCodec, Bestiary, MarketUi, ShopLayout, ShopLayers, ShopStage, MerchantPose, MarketStock | CapitalLifeTest, WideWorldTest, DistrictTest |
| Маєток, супутники, далекі землі | EstateUi, Expeditions, HomeTier, FrontierUi | EstateTest, HomeTierTest |
| Гільдія, загрози та патрулі | Guild, GuildBoard, GuildUi, Game | GuildTest, GuildBoardTest |
| Довіра, особисті історії та гості площі | KingdomPeople, KingdomStories, SquareMeetings, PeopleUi, Game, BattleStorage | KingdomPeopleTest |
| Експорт та відновлення | BackupUi, ProgressFiles, ProgressArchive, Game, LifeCodec, BattleStorage | ArmoryTest, ProgressionTest |

## Швидкодія та оформлення

- `SceneImages` завантажує растрові `drawable-nodpi` через `Dispatchers.Default`. Для зображень у Compose використовуй `scenePainter`, для Canvas — `sceneImage` або `sceneBitmap`. Дві черги декодування повторно перевіряють кеш під блокуванням. Ліміт LruCache становить 1/8 максимальної пам’яті JVM, до 32 МіБ. Видалення з кешу не руйнує Bitmap, який ще показує екран.
- `TerraceViewport` задає центроване обрізання фону 1774×887 і координати натискань. Оформлення Compose спирається на 30 базових кольорів з `Amethyst.kt`. Окремі кольори бойових ефектів у рендері й даних навичок задаються як ARGB. Шрифт заголовків — [Alegreya](https://github.com/google/fonts/tree/main/ofl/alegreya), [ліцензія OFL](app/src/main/assets/Alegreya-OFL.txt).
- Реліз проходить R8 та скорочення ресурсів. Для діагностики потрібен файл `app/build/outputs/mapping/release/mapping.txt` саме відповідної збірки. GitHub Actions зберігає його окремо в артефакті `Alanec_R8_mapping`. `OptimizationTest` перевіряє чергу записів та обрізання тераси. `tools/check_progression.py` перевіряє контраст і розміри основної графіки.

## Вікна гри

Звіт і налаштування відображаються над грою в App. Для окремих вікон використовуй GameDialog або GameAlertDialog з GameWindows. Для постійних відступів враховуй виріз дисплея. Клавіатура має власний відступ.

## Потоки даних

- `OutfitArt.FittingRoom` порівнює поточний вигляд із чернеткою. Примірка набору працює на копії спорядження. `HeroStyle` визначає майстерність, колір аури й руни. `HeroMarks` містить прив’язки шолома до шести поз, а `weaponPoint` задає місце відблиску для кожного образу.
- `armoryV1` читає старі вісім полів і два додаткові прапорці `showHelm` та `effects`. За замовчуванням шолом схований, ефекти ввімкнено. `Armory.snapshot` фіксує вигляд і шолом на початку бою. Відсутнє поле `fight.showHelm` означає false. Ключі архіву прогресу ті самі.
- `HeroGrowth.changes` порівнює стан при збереженні з попереднім станом у пам’яті. `HeroMoment` лише показує зміни й не виконує повторних нарахувань.
- Реальна дія проходить через `Game.complete`, `completeBoss` або відповідний метод тренування. Зіставляй запис із методом скасування та переходом доби в `roll`. Збережені суми нагород дозволяють скасувати дію після зміни спорядження.
- Бій проходить через `startBattle`, `playTurn` і `acceptFight`. Це місце розподілу нагород. Для особливих режимів перевіряй також їхні власні методи завершення. Відображення результату саме собою не має повторювати виплату.
- `RewardBalance.changeTo` обчислює показані суми з різниці балансів. `RewardReceipt`, підпис нагороди та список ілюстрацій існують у пам’яті до закриття. Бойовий підсумок читає збережений `BattleResult`. Анімації не змінюють прогрес, попередня сцена одразу звільняє обробники керування.
- `fight.depthsV1` зберігає шлях, натиснуті символи, стан печатки та кімнату. Без поля триває звичайний двохвильовий бій. На другій хвилі з незаповненою кімнатою `inChamber` зупиняє чергу до `explore(Enter)`. Варіант задачі залежить від seed, спроби й маршруту. Зміна генератора потребує сумісності з розпочатими загадками.
- `Game.save` фіксує значення та незмінні версії моделей. `ProgressFiles` через спільну `SaveQueue` кодує стан бою, інвентар і журнал, записує контрольну суму та поля однією операцією і створює копію. Ходи не чекають на диск. Експорт, відновлення, контрольні копії й зупинка Activity чекають завершення попередніх записів. Поточні значення лежать у SharedPreferences `sl`, історія — у каталозі `history` всередині noBackupFilesDir. `ProgressCodec` у ProgressArchive перевіряє ключі, типи та вкладені записи.
- `BattleWorld.story` вибирає активну спробу, `writeStory` записує її. Окреме поле `twoShoresTestV1` у бойовому світі зберігає тест. Перед публічним релізом вимкни `ENABLE_STORY_TESTS` у Chronicle.kt. Вихід з уже розпочатого тесту залишається доступним. `StoryArt` прив’язує кадр до початкового номера репліки, включно з переглядом з журналу. Ресурси лежать в art/graphics-09.zip.
- `lifeV1` містить тренування, словник та особистий шлях. `battleWorldV1` містить незавершену битву, райони, маєток, гільдію та волю. Поле twoShoresV1 у цьому ж об’єкті зберігає сцену й репліку, порядок розмови, вузол та повтор бою. Зберігай порядок реплік під час редагування або додай міграцію. Бій chronicle:bridge використовує звичайний запис fight та окреме завершення resolveBridge. Для нових полів перевір обидва напрями серіалізації й старе збереження без поля. Формат `gear` позиційний, ідентифікатори вже виданих предметів мають залишатися стабільними.

## Збирання та пошук

[Gradle модуля](app/build.gradle.kts) додає ресурси з [art](art/README.md) під час preBuild. [Інструкції до збірки](README.md) містять команди для окремого тесту й усіх перевірок. Для швидкого пошуку в Git можна виконати `git grep -n 'fun syncWill' -- app/src/main`. Згенеровані класи, кеші й картинки в app/build не редагуються.

## Люди королівства

`BattleWorld.people` зберігається в необов’язковому полі `peopleV1` всередині `battleWorldV1`. Стара копія отримує порожній стан. Імпорт суворо перевіряє відповіді. Локальне читання ізолює помилку нового поля від решти світу. Порядок розділів, варіантів відповіді та номерів `Guest.slot` важливий для відтворення записів.

`Game.talk` перевіряє день і стан на час натискання, потім зберігає відповідь. `hearVictory` викликається після підтвердження результату. Рішення з тестової гілки Хронік не впливають на довіру. `LocalTownArt` передає один атлас `kingdom_people.webp` у вікна міста. Перші два ряди містять емоції Лії та Брана, третій — гостей.

## Жива тераса

У горизонтальній сцені `TerraceScene` розміщує героя, панораму й атмосферні ефекти. Координати в `TerraceAir` і `TerraceHeraldry` відповідають малюнку 1774 × 887. Області дотику в `HeroUi` задано частками екрана. Прапори залежать від `Estate.hasTrophy` та `Game.perfectDays`. Експонат бере індекс із `Estate.display` після перевірки права на трофей.

У гільдії `GuildHall` вписує всю панораму `guild_hall.webp` у вікно. Позиції `Notice` задані частками ширини й висоти цієї панорами, вони також визначають межі дотику. Атлас `guild_bills.webp` містить 3 × 3 ілюстрації в порядку `Contract`. `Guild.notices()` залишає минуле особливе замовлення до видачі останньої нагороди.

`TerraceHeraldry` бере прапори та підзорну трубу з `terrace_regalia.webp`, а `CapitalLife` бере містян і голубів із `square_life.webp`. Обидва атласи мають розмір 768 × 512. Після заміни перевір межі кадрів та точки опори.

`ShopLayers` під час входу розділяє ілюстрацію крамниці 1254 × 623 за контуром продавця. `RoomProjection` відображає нерухому кімнату, а `MerchantPose` рухає лише прозорий шар персонажа 576 × 448 зі зміщенням 320 пікселів праворуч. Караван використовує контур ювеліра. При заміні ілюстрації звір контури, положення предметів і світла.

`FaceLight` задає координати ока та застібки на кожній текстурі. Після заміни малюнка звір їх із новим файлом. `TerracePose.project` переносить точки на рухому сітку. Ліхтар тимчасово підставляє образ і освітлення лише для малювання. Вибір не записується у збереження. `sunlight` задає освітлення тераси й столиці незалежно від циклу подій.

Час сцени читають шари малювання. Анімація зупиняється у фоні, під вікнами профілю, колекції та системних повідомлень. `TerracePose` проєктує позу на наявну текстуру комплекту. `Mantle` обмежує крок інтегрування, щоб після паузи плащ не смикався. Позу й камеру не записуємо в прогрес.

## Погода та звук

`Sunlight.dayPainting` вибирає денну або нічну ілюстрацію тераси. Горизонтальна столиця та її маєток використовують `nightFilter` за тієї ж умови, що й мапа локацій. Перемальовування неба окремою маскою немає. `WorldSky` показує опади на мапах подорожей та в огляді через ліхтар. На звичайній терасі залишаються рідкісні явища. `MarketGround` задає позиції ніг варти та маршрути містян у пікселях кожної панорами.

`climate` обирає місцевий прогноз на три години, враховує чинну світову подію й протягом перших трьох хвилин змішує старий і новий стани. Ваги `Climate.weight` використовують графіка та звук. `visitor` обчислює хвилинні явища на основі часу й видимості. Візуальний зорепад не нараховує бонусів події `Omen.STARS`. Огляд через ліхтар змінює лише тимчасову копію клімату.

`SoundPlan` визначає музичну тему й шари оточення. `KingdomPlayer` відтворює Ogg Vorbis із `res/raw` через MediaPlayer і SoundPool. Під час паузи Activity він звільняє програвачі та аудіофокус. Гучність зберігається в локальних налаштуваннях `alanec_audio` окремо від прогресу. `AudioSnapshot` реагує на зміни між послідовними станами, а звуки бою використовують ідентифікатор поточної анімації. Звукові ефекти не виконують ігрових дій.

## Горизонтальна арена

FightScreen зберігає одну чергу команд під час зміни розмірів вікна. FightOrientation на час бою керує орієнтацією та системними панелями. MainActivity приймає зміну розмірів без перезапуску. CinemaBattle відображає горизонтальне керування, якщо є щонайменше 490 × 232 dp. Дотики й анімації обох режимів обробляє BattleArenaView. CinemaStage задає розміщення ворогів, CinemaArt читає пару ворогів 1200 × 600. Герой завжди використовує обраний образ на повний зріст.

Game.playTurn приймає дію тільки для поточного стану бою. ArenaCommand містить стани до і після одного обчислення. Game.acceptFight зберігає результат одразу, а arenaWorld на час анімації показує початковий кадр. finishPlayback лише знімає його. Призупинення чи закриття екрана не запускає повторного розрахунку. Перехід до нагороди, наступної хвилі або загадки відображається після анімації.

ArenaScene вибирає сцену й колір освітлення для обох орієнтацій. Спочатку перевіряються міст, Колізей, Сховище, випробування та обраний маршрут підземелля. Решта боїв використовує регіон розлому. Мапа та ілюстрації діалогів зберігають власні ресурси. Перевірка — ArenaSceneTest.

BattleChoices формує картки з даних поточного бою та обраної цілі. BattleMenu відображає їх у трьох режимах і передає ключ дії у FightScreen тільки після підтвердження. Вибір оформлення зберігається локально у налаштуваннях arena_ui окремо від прогресу. Перевірка — BattleChoicesTest.
