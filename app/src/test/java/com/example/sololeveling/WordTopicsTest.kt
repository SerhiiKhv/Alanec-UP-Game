package com.example.sololeveling

import org.junit.Assert.*
import org.junit.Test

class WordTopicsTest {
    private val travel=Life().createTopic("Подорожі")
    private val t=travel.addWords("Подорожі","train — потяг\n ticket - квиток\nriver=річка")
    private val mix=t.createTopic("Спорт").addWords("Спорт","train — тренуватися\nplayer;гравець")
    @Test fun noStarterDeck(){
        assertTrue(Life().cards.isEmpty())
        assertTrue(Life().topics.isEmpty())
        assertEquals(Life(),Life().edit(null,"book","книга"))
        assertEquals(travel,travel.createTopic(" подорожі "))
        assertEquals(travel,travel.createTopic("   "))
        assertEquals(travel,travel.createTopic("Усі теми"))
        assertEquals("Мій дім",travel.createTopic("  Мій   дім  ").selectedTopic)
    }
    @Test fun onlySelectedWordsAreDue(){
        assertEquals(2,mix.deck.size)
        assertEquals(5,mix.chooseTopic("").deck.size)
        assertEquals(5,mix.cards.map{it.cardKey}.distinct().size)
        assertEquals(3,mix.chooseTopic("Подорожі").due(10).size)
        assertEquals(2,mix.due(10).size)
        assertEquals(mix,mix.chooseTopic("невідома"))
        val scored=mix.study(mix.deck.first(),10,true)
        assertEquals(1,scored.due(10).size)
        assertEquals(3,scored.chooseTopic("Подорожі").due(10).size)
    }
    @Test fun renameAndMoveKeepDates(){
        val s=mix.study(mix.deck.last(),40,true)
        val r=s.renameTopic("Спорт","Гра")
        assertEquals("Гра",r.selectedTopic)
        assertEquals(41L,r.deck.last().due)
        assertEquals(r,r.renameTopic("Гра","подорожі"))
        val moved=r.edit(r.deck.last(),"player","учасник","Подорожі")
        assertEquals(1,moved.deck.size)
        assertEquals(41L,moved.chooseTopic("Подорожі").deck.single{it.en=="player"}.due)
        assertEquals(r,r.edit(r.deck.first(),"train","потяг","Подорожі"))
    }
    @Test fun removeOnlyOneTopic(){
        val a=mix.dropTopic("Спорт")
        assertEquals(t.cards,a.cards)
        assertEquals("",a.selectedTopic)
        assertTrue(a.dropTopic("Подорожі").cards.isEmpty())
        assertEquals(mix,mix.dropTopic(""))
    }
    @Test fun parsePastedList(){
        val data=" train — потяг\r\ncheck-in = реєстрація\n\nstation\tстанція\nTRAIN - Потяг\nPay;платити"
        val batch=t.parseWords("Подорожі",data)
        assertNull(batch.error)
        assertEquals(2,batch.repeats)
        assertEquals(listOf("check-in","station","Pay"),batch.cards.map{it.en})
        val a=t.addWords("Подорожі",data)
        assertEquals(a,a.addWords("Подорожі",data))
        assertEquals(6,a.cards.size)
    }
    @Test fun atomicValidation(){
        for(bad in listOf("no translation","train — інший","— переклад","hello=","x".repeat(61)+" = 1")){
            val data="name=ім’я\n$bad"
            assertEquals(t,t.addWords("Подорожі",data))
            assertTrue(t.parseWords("Подорожі",data).error!!.contains("2"))
        }
        assertEquals(t,t.addWords("Інша","new = новий"))
        assertEquals(t,t.addWords("Подорожі","abc = 1\nABC = 2"))
    }
    @Test fun distractorsAndDailyCounters(){
        val w=mix.deck.first()
        assertEquals(setOf("тренуватися","гравець"),QuizPool(mix.deck).answersFor(w).toSet())
        assertFalse("потяг" in QuizPool(mix.cards).answersFor(w))
        val scored=mix.study(w,2,true).chooseTopic("Подорожі")
        val second=scored.study(scored.deck.first(),2,true)
        assertEquals(1,second.count("L0",2))
        assertEquals(2,second.chooseTopic("").cards.count{it.passed==2L})
    }
    @Test fun ambiguousGlossCannotBecomeAnIncorrectOption(){
        val cards=listOf(NoteCard("light","світло"),NoteCard("light","легкий",topic="Прикметники"),NoteCard("easy","легкий"))
        val quiz=QuizPool(cards)
        assertFalse(quiz.canAsk(cards.first()))
        assertTrue(quiz.canAsk(cards.last()))
        val expanded=QuizPool(cards+NoteCard("sky","небо"))
        assertEquals(setOf("світло","небо"),expanded.answersFor(cards.first()).toSet())
    }
    @Test fun limits(){
        val l=travel.addWords("Подорожі",(1..2000).joinToString("\n"){"word$it = слово$it"})
        assertEquals(2000,l.cards.size)
        assertEquals(l,l.addWords("Подорожі","next = наступний"))
        assertEquals(l,l.edit(null,"next","наступний"))
    }
}
