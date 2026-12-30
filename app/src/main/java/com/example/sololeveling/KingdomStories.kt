package com.example.sololeveling

internal enum class Expression(val label:String,val frame:Int){
    WARM("Усмішка",0), JOY("Радість",1), THOUGHT("Задума",2)
}
internal data class LineReading(val text:String,val mood:Expression)
internal data class Answer(val text:String,val reaction:LineReading)
internal data class Conversation(val title:String,val opening:LineReading,val first:Answer,val second:Answer){
    fun option(i:Int)=if(i==0)first else second
}

private fun warm(s:String)=LineReading(s,Expression.WARM)
private fun bright(s:String)=LineReading(s,Expression.JOY)
private fun quiet(s:String)=LineReading(s,Expression.THOUGHT)

internal fun Resident.greeting(bond:Bond,sun:Sun):String{
    val early=sun==Sun.DAWN || sun==Sun.MORNING
    val late=sun==Sun.EVENING || sun==Sun.NIGHT
    return when(this){
        Resident.LIA->when(bond.trust){
            Trust.STRANGER->if(late)"Ще не спиш? Я Лія." else "Вітаю в гільдії. Я Лія."
            Trust.ACQUAINTANCE->"Знову ти! Сідай ближче."
            Trust.FRIEND->if(early)"Чай якраз заварився." else "Твоє місце біля вікна вільне."
            Trust.ALLY->"Маю для тебе новий запис."
            Trust.CLOSE->"Свої можуть заходити й після дзвону."
        }
        Resident.BRAN->when(bond.trust){
            Trust.STRANGER->if(early)"Доброго ранку! Горно вже гаряче." else "Я Бран. Обережно, іскри!"
            Trust.ACQUAINTANCE->"Упізнав твої кроки."
            Trust.FRIEND->"Заходь, друже. Покажу одну річ."
            Trust.ALLY->"Допоможеш мені зі звуком?"
            Trust.CLOSE->"Двері кузні для тебе завжди відчинені."
        }
    }
}

// Every page is rebuilt from the earlier answers, including when rereading it.
internal fun Resident.chapter(index:Int,bond:Bond):Conversation{
    fun chose(i:Int)=bond.answer(i)==0
    return if(this==Resident.LIA)when(index){
        0->Conversation("Чисте поле",warm("У книзі патрулів біля кожного імені є вільне місце. Що ти залишиш навпроти свого?"),
            Answer("Намалюю дорогу додому",bright("Я теж починала з мап. Навіть намалювала за поворотом наш сад.")),
            Answer("Напишу, хто на мене чекає",quiet("Мій брат завжди писав тут моє ім’я. А я думала, він кепкує.")))
        1->Conversation("Загублений аркуш",quiet((if(chose(0))"Твоя дорога нагадала мені сад." else "Твої слова нагадали мені брата.")+
            " Після повені я знайшла його записник. Усі сторінки злиплися. Як його відкрити?"),
            Answer("Попросімо палітурника",warm("Майстер приніс тоненький ніж. Уявляєш, він упізнав власну роботу!")),
            Answer("Розділимо аркуші самі",warm("Тримай край біля лампи. Бачиш, під чорнилом проступають лінії?")))
        2->Conversation("Чотири риски",quiet((if(chose(1))"Майстер зберіг першу сторінку." else "Ми врятували першу сторінку.")+
            " Чотири риски біля старої переправи. Я все гадала, навіщо він ходив туди щоночі."),
            Answer("Розпитаймо перевізника",bright("Він пам’ятає! Брат учив дітлахів рахувати удари дзвона в темряві.")),
            Answer("Підемо туди надвечір",bright("Чуєш чотири удари? Так діти з дальнього берега знаходили дорогу в тумані.")))
        3->Conversation("Голос ріки",warm((if(chose(2))"Перевізник приніс старий дзвоник." else "Ми знайшли дзвоник під причалом.")+
            " Відколи брат поїхав, ніхто не збирає дітей біля ріки. Де почнемо заняття?"),
            Answer("Біля гільдії",bright("Першим прибіг наш найсуворіший вартовий. Каже, він теж колись був учнем.")),
            Answer("На тій самій переправі",bright("На тому березі нам відповіли. Чотири удари, точно як у записнику!")))
        else->Conversation("Лист на північ",quiet((if(chose(3))"У дворі гільдії знову гамірно." else "З переправи знову чути сміх.")+
            " Я нарешті напишу братові. Він запитує, з ким я наважилася відкрити ту книгу."),
            Answer("Підпишімо лист удвох",bright("Посунь чорнильницю. Ось тут, поряд із моїм ім’ям, якраз вистачить місця.")),
            Answer("Вклади малюнок нашої дороги",warm("Домалюю дві постаті на березі. Цей аркуш я збережу й для себе.")))
    }else when(index){
        0->Conversation("Німий молот",warm("Бачиш цей малий молоток? Батько дозволяв брати його тільки по неділях. Як думаєш, для чого він?"),
            Answer("Для тонкої роботи",bright("Так! Ним ми вибивали імена на маленьких мідних дзвонах.")),
            Answer("Щоб навчати учнів",bright("Першим учнем був я. Три тижні вчився робити один тихий удар.")))
        1->Conversation("Тріщина",quiet((if(chose(0))"Ти вмієш помічати дрібниці." else "Згадав сьогодні той перший урок.")+
            " Останній батьків дзвін тріснув. Я десять років тримав його під лавою."),
            Answer("Збережемо його голос",warm("Є в мене камертон. Колись батько налаштовував дзвін саме за ним.")),
            Answer("Дамо металу нове життя",quiet("Давно чекав, поки хтось це скаже. Я вже приготував форму.")))
        2->Conversation("Домішка",quiet((if(chose(1))"Підібрав метал до старого тону." else "Стара мідь уже в тиглі.")+
            " До сплаву бракує жмені олова. У мене є дві речі, з якими важко розлучитися."),
            Answer("Візьмемо мій старий кухоль",bright("Такий самий стоїть у мене! Хай наші кухлі звучать дуетом.")),
            Answer("Переплавимо твої олов’яні ґудзики",bright("Нарешті буде привід пришити кістяні. Давно збирався.")))
        3->Conversation("Перший звук",warm((if(chose(2))"За наші кухлі!" else "Ось і мої ґудзики заспівали!")+
            " Послухай, як довго тримається звук. Кому віддамо дзвін?"),
            Answer("Варті біля південної брами",bright("Поставимо там, де колись стояла батькова кузня.")),
            Answer("Майстрам ринкової площі",bright("Давно хотів, щоб базар починався з музики. А то все з торгу за моркву.")))
        else->Conversation("Друге клеймо",quiet((if(chose(3))"З брами вже чути наш дзвін." else "На площі вже лунає наш дзвін.")+
            " Поряд із батьковим клеймом я лишив місце. Який знак виберемо для нас?"),
            Answer("Два схрещені молоти",bright("Один великий і один малий. Тримай, останній удар за тобою.")),
            Answer("Дорогу, що веде до кузні",warm("Навіть якщо колись загубиш ключ, я впізнаю твій стукіт.")))
    }
}

internal fun Resident.news(world:BattleWorld,people:KingdomPeople):List<LineReading> = buildList {
    val lia=this@news==Resident.LIA
    when(world.chronicle.knot){
        Knot.CAPITAL->add(quiet(if(lia)"Ти зберіг для Ярини роки з Марком. Я вписала їх обох у книгу Першого мосту."
            else "Ярина пам’ятає дитинство Марка. Якби мені дали ще день у кузні з батьком, я б теж за нього тримався."))
        Knot.REFLECTION->add(quiet(if(lia)"Ти зберіг роки із Северином. Я залишила Ярині чисті сторінки, щоб записати розповіді Марка."
            else "Северин розповів, що Ярина впізнала його. Після твого вибору я весь вечір перебирав старі листи."))
        null->Unit
    }
    if(people.victory.isNotEmpty()){
        val feat=people.victory
        val response=when{
            feat.startsWith("Патруль") -> if(lia)"Я вже закреслила тривожну позначку на мапі. Патруль повернувся!" else "Застава просить нові петлі для воріт. Нарешті туди можна безпечно довезти залізо."
            feat.startsWith("Колізей") -> if(lia)"У гільдії й досі сперечаються, як тобі вдався останній удар." else "Я й крізь гуркіт молота почув, як трибуни скандували твоє ім’я!"
            feat.startsWith(RiftType.WORLD.label) -> if(lia)"Для цієї перемоги я залишила цілу сторінку. Заслужено!" else "Здолати світового боса! Сьогодні учні тільки про це й говорять."
            feat.startsWith(RiftType.INVASION.label) -> if(lia)"Після твоєї перемоги варта знову відчинила браму." else "Нашестя відбито! Тепер я можу повернутися до замовлень містян."
            else -> if(lia)"У реєстрі є запис про твою перемогу. Розкажеш колись, як усе було?" else "За твою перемогу я вдарив молотом так, що з полиці злетіла підкова!"
        }
        add(bright("«$feat». $response"))
    }else if(world.records.wins>0){
        add(bright(if(lia)"Зазирнула в реєстр. За тобою вже ${world.records.wins} перемог у походах!"
            else "Кажуть, за тобою вже ${world.records.wins} перемог у походах. І як тримається руків’я?"))
    }
    val contact=if(lia)Guest.COURIER else Guest.PARTY
    val answer=people.visit(contact)
    if(answer!=null){
        val advice=contact.encounter(people.day).option(answer).text
        add(warm(if(lia)"Левко повторив мені твою пораду «$advice». Здається, він готовий до наступної поїздки."
            else "Рута з Яном заходили по спорядження. Кажуть, ти порадив їм «$advice». Я б і сам так зробив."))
    }else if(people.available<3)add(warm(if(lia)"Чула, ти сьогодні зупинився поговорити на площі. Розкажеш, що чути за мурами?"
        else "Хтось із площі вже забіг до мене. Добре, що ти знайшов час для розмови."))
}
