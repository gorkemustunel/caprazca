package com.example

import com.example.data.model.WordEntity
import com.example.data.repository.DictionaryData
import com.example.widget.WidgetData
import com.example.widget.WidgetDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date
import java.util.TimeZone

class WidgetDataTest {

    private fun word(id: String, tr: String = "çeviri") = WordEntity(
        id = id, english = id, turkish = tr, partOfSpeech = "noun", cefrLevel = "A1",
        englishDefinition = "", turkishDefinition = "", exampleSentence = "", exampleTranslation = "", phonetic = ""
    )

    private val istanbul = TimeZone.getTimeZone("Europe/Istanbul")

    @Test
    fun sameDayAlwaysGivesSameWord() {
        val words = DictionaryData.getPreloadedWords()
        val morning = WidgetDay.today(Date(1_767_243_600_000L), istanbul) // 2026-01-01 08:00 TRT
        val night = WidgetDay.today(Date(1_767_243_600_000L + 15 * 3_600_000L), istanbul) // 23:00 TRT
        assertEquals(morning.key, night.key)
        assertEquals(WidgetData.wordOfTheDay(words, morning)?.id, WidgetData.wordOfTheDay(words, night)?.id)
    }

    @Test
    fun nextDayGivesDifferentWord() {
        val words = DictionaryData.getPreloadedWords()
        val day1 = WidgetDay.today(Date(1_767_243_600_000L), istanbul)
        val day2 = WidgetDay.today(Date(1_767_243_600_000L + 24 * 3_600_000L), istanbul)
        assertEquals(day1.dayNumber + 1, day2.dayNumber)
        assertNotEquals(WidgetData.wordOfTheDay(words, day1)?.id, WidgetData.wordOfTheDay(words, day2)?.id)
    }

    @Test
    fun dayKeyUsesLocalTimezoneNotUtc() {
        // 2026-01-01 01:30 TRT = 2025-12-31 22:30 UTC
        val day = WidgetDay.today(Date(1_767_220_200_000L), istanbul)
        assertEquals("2026-01-01", day.key)
    }

    @Test
    fun skipsPhraseIdsAndEmptyTranslations() {
        val words = listOf(word("look_up"), word("cat", tr = ""), word("dog", tr = "köpek"))
        val day = WidgetDay("2026-01-01", 20_454L)
        assertEquals("dog", WidgetData.wordOfTheDay(words, day)?.id)
    }

    @Test
    fun emptyDictionaryReturnsNull() {
        assertNull(WidgetData.wordOfTheDay(emptyList(), WidgetDay("2026-01-01", 1L)))
    }

    @Test
    fun preloadedDictionaryAlwaysHasAWord() {
        assertNotNull(WidgetData.wordOfTheDay(DictionaryData.getPreloadedWords(), WidgetDay("2026-01-01", 1L)))
    }
}
