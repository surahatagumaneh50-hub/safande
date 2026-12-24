package com.example

import com.example.data.DictionaryTextFormatter
import com.example.data.SoninkeDictionarySeeder
import com.example.database.DictionaryEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SoninkeDictionarySeederTest {

    @Test
    fun parseCsvLine_handlesQuotedCommasAndEscapedQuotes() {
        val line = "e2,a,a,1,Pronom.,\"he, him; \"\"she\"\"\",\"pronom, il\",\"\",General,\"\",https://example.com"
        val cols = SoninkeDictionarySeeder.parseCsvLine(line)
        assertEquals("e2", cols[0])
        assertEquals("he, him; \"she\"", cols[5])
        assertEquals("pronom, il", cols[6])
    }

    @Test
    fun parseBundledAsset_importsAllUniqueEntriesIncludingSpecialLetters() {
        val assetFile = File("src/main/assets/soninke_dictionary.csv").takeIf { it.exists() }
            ?: File("app/src/main/assets/soninke_dictionary.csv")
        assertTrue("Bundled CSV asset must exist", assetFile.exists())

        val entries = assetFile.inputStream().use { SoninkeDictionarySeeder.parseCsvStream(it) }
        assertEquals(6377, entries.size)
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertTrue(entries.all { it.isBundled && it.verificationStatus == "VERIFIED" })
        assertTrue(entries.any { it.letter == "ŋ" })
        assertTrue(entries.any { it.letter == "ɲ" })
        assertTrue(entries.any { it.crossRef.isNotBlank() && it.enTranslation.isBlank() && it.frTranslation.isBlank() })
        assertTrue(entries.count { it.enTranslation.isNotBlank() } > 5000)
        assertTrue(entries.count { it.frTranslation.isNotBlank() } > 5000)
    }

    @Test
    fun formatter_extractsPrimaryGlossSensesAndMatchesAffixLetters() {
        assertEquals(
            "saint, sage",
            DictionaryTextFormatter.primaryDefinition("saint, sage; | If something is beyond your comprehension.")
        )
        assertEquals(
            listOf("saint", "sage"),
            DictionaryTextFormatter.searchableSenses("saint, sage; | Example sentence.")
        )
        val affixEntry = DictionaryEntryEntity(
            id = "snk_e3",
            soninkeWord = "-a",
            letter = "a",
            partOfSpeech = "Verbe transitif."
        )
        assertTrue(DictionaryTextFormatter.matchesLetter(affixEntry, "A"))
        assertEquals("Verb (tr.)", DictionaryTextFormatter.shortPos(affixEntry.partOfSpeech))
    }
}
