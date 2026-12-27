package com.example.sololeveling

internal class Phrase(val ua:String,val en:String,vararg val alternatives:String) {
    private fun norm(s:String)=s.lowercase().trim().replace('’','\'').replace('‘','\'').replace("ʼ","'")
        .trimEnd('.','!','?',' ').replace(",","").replace(Regex("\\s+")," ")
        .replace("i'm ","i am ").replace("we're ","we are ").replace("he's ","he is ")
        .replace("she's ","she is ").replace("don't ","do not ").replace("doesn't ","does not ")
        .replace("isn't ","is not ").replace("aren't ","are not ").replace("where's ","where is ")
    fun accepts(input:String)=norm(input).let { v->v==norm(en) || alternatives.any { norm(it)==v } }
}
// IDs are positions stored in the daily log. Append future exercises at the end.
internal val phrases=listOf(
    Phrase("Я вдома.","I am at home.","I am home."),
    Phrase("Вона читає щодня.","She reads every day.","She reads daily."),
    Phrase("Ти любиш каву?","Do you like coffee?","Do you love coffee?"),
    Phrase("Я не п’ю молоко.","I do not drink milk."),
    Phrase("Вони живуть у Києві.","They live in Kyiv.","They live in Kiev."),
    Phrase("Він мій друг.","He is my friend.","He is a friend of mine."),
    Phrase("Де мій ключ?","Where is my key?"),
    Phrase("Ми готові.","We are ready."),
    Phrase("Я часто слухаю музику.","I often listen to music.","I listen to music often."),
    Phrase("Вона зараз спить.","She is sleeping now.","She is asleep now.","She is sleeping right now."),
    Phrase("Я вивчаю англійську.","I am learning English.","I study English.","I am studying English.","I learn English."),
    Phrase("Ти зараз працюєш?","Are you working now?","Are you working right now?"),
    Phrase("Зачини двері, будь ласка.","Close the door, please.","Please close the door.","Shut the door please.","Please shut the door."),
    Phrase("Це моє місто.","This is my city.","This is my town."),
    Phrase("Він не їсть хліба.","He does not eat bread."),
    Phrase("Ти говориш англійською?","Do you speak English?","Can you speak English?"),
    Phrase("Чи можеш ти мені допомогти?","Can you help me?","Could you help me?"),
    Phrase("У мене є карта.","I have a map.","I've got a map.","I have got a map."),
    Phrase("Я хочу відпочити.","I want to rest.","I want to take a break.","I want to have a rest."),
    Phrase("Вона не вдома.","She is not at home.","She is not home."),
    Phrase("Я граю з друзями щовечора.","I play with my friends every evening.","I play with friends every evening."),
    Phrase("Ми йдемо до школи пішки щодня.","We walk to school every day.","We go to school on foot every day."),
    Phrase("Мені потрібна вода.","I need water.","I need some water."),
    Phrase("Твій друг тут?","Is your friend here?"),
    Phrase("Ми живемо біля річки.","We live near the river.","We live by the river.","We live near a river.","We live by a river."),
    Phrase("Він завжди встає рано.","He always gets up early."),
    Phrase("Я не втомився.","I am not tired."),
    Phrase("Де ти живеш?","Where do you live?"),
    Phrase("Вони зараз грають.","They are playing now.","They're playing now.","They are playing right now."),
    Phrase("Це мій меч.","This is my sword.","It is my sword.","It's my sword."),
    Phrase("У тебе є щит?","Do you have a shield?","Have you got a shield?"),
    Phrase("Ми бачимо вежу.","We see a tower.","We see the tower.","We can see a tower.","We can see the tower."),
    Phrase("Де міст?","Where is the bridge?"),
    Phrase("Відчини вікно, будь ласка.","Open the window, please.","Please open the window."),
    Phrase("Я читаю книгу зараз.","I am reading a book now.","I am reading a book right now.","I am reading the book now."),
    Phrase("Вона любить чай.","She likes tea.","She loves tea."),
    Phrase("Що ти зараз робиш?","What are you doing now?","What are you doing right now?"),
    Phrase("Ти часто бігаєш?","Do you often run?","Do you run often?"),
    Phrase("Я завжди снідаю.","I always have breakfast.","I always eat breakfast."),
    Phrase("Сьогодні я зайнятий.","I am busy today.","Today I am busy.")
)
