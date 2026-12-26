package com.vknxworks.immichctrl

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** countLabel() hands the count over as text ("1,234"), so its plurals must not ask for a number. */
class CountTextsTest {
    @Test fun countsAreText() {
        val used = File("src/main/java").walk().filter { it.extension == "kt" }
            .flatMap { Regex("""countLabel\([^)]*R\.plurals\.(\w+)""").findAll(it.readText()).map { m -> m.groupValues[1] } }.toSet()
        assertTrue("$used", used.size > 5 && "tags_added" in used)
        val wrong = listOf("values", "values-nl", "values-de", "values-fr").flatMap { dir ->
            val text = File("src/main/res/$dir/strings.xml").readText()
            used.filter { name -> "%1\$d" in text.substringAfter("<plurals name=\"$name\">").substringBefore("</plurals>") }.map { "$dir $it" }
        }
        assertEquals(emptyList<String>(), wrong)
    }
}
