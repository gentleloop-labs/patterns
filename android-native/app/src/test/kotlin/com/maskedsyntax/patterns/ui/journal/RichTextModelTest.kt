package com.maskedsyntax.patterns.ui.journal

import com.maskedsyntax.patterns.data.codec.RichDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextModelTest {
    private fun model(stored: String) = RichTextModel().apply { load(RichDocument.fromStored(stored)) }
    private val RichTextModel.stored get() = document().stored

    @Test fun roundTripsStoredContentUnchanged() {
        val samples = listOf(
            """[{"insert":"Hello "},{"insert":"bold","attributes":{"bold":true}},{"insert":" and "},{"insert":"both","attributes":{"bold":true,"italic":true}},{"insert":"\n"}]""",
            """[{"insert":"one"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"two"},{"insert":"\n","attributes":{"list":"bullet"}}]""",
            // Formats the editor has no buttons for, and an embed.
            """[{"insert":"link","attributes":{"link":"https://example.com","color":"#ff0000"}},{"insert":"\n","attributes":{"header":2}},{"insert":{"image":"x.png"}},{"insert":"\n"}]""",
            """[{"insert":"\n"}]""",
        )
        for (sample in samples) assertEquals(sample, model(sample).stored)
        // Legacy plain text is upgraded to a Delta, as Flutter does.
        assertEquals("""[{"insert":"plain\nlines\n"}]""", model("plain\nlines").stored)
    }

    @Test fun typedTextJoinsTheFormatBeforeIt() {
        val m = model("""[{"insert":"ab","attributes":{"bold":true}},{"insert":"\n"}]""")
        assertTrue(m.replace(2, 2, "c"))
        assertEquals("""[{"insert":"abc","attributes":{"bold":true}},{"insert":"\n"}]""", m.stored)
        // At a line's start, the character after it.
        assertTrue(m.replace(0, 0, "z"))
        assertEquals("""[{"insert":"zabc","attributes":{"bold":true}},{"insert":"\n"}]""", m.stored)
    }

    @Test fun boldTappedWithNothingSelectedAppliesToTheNextTypedText() {
        val m = model("plain")
        assertFalse(m.isBold(5, 5))
        m.toggleBold(5, 5)
        assertTrue(m.isBold(5, 5))
        m.replace(5, 5, "B")
        m.replace(6, 6, "C")
        assertEquals("""[{"insert":"plain"},{"insert":"BC","attributes":{"bold":true}},{"insert":"\n"}]""", m.stored)
        // Moving the caret away forgets an unused choice.
        m.toggleItalic(2, 2)
        m.selectionChanged(4, 4)
        m.replace(4, 4, "x")
        assertEquals("""[{"insert":"plaixn"},{"insert":"BC","attributes":{"bold":true}},{"insert":"\n"}]""", m.stored)
    }

    @Test fun composingKeyboardKeepsTheFormatOfCharactersItResends() {
        val m = model("""[{"insert":"he","attributes":{"bold":true}},{"insert":"\n"}]""")
        // Bold off at the caret, mid-word, then the keyboard re-sends the whole word.
        m.toggleBold(2, 2)
        m.replace(0, 2, "hel")
        m.replace(0, 3, "hell")
        assertEquals("""[{"insert":"he","attributes":{"bold":true}},{"insert":"ll\n"}]""", m.stored)
        // Autocorrect swaps a word: kept characters keep their format.
        m.replace(0, 4, "help")
        assertEquals("""[{"insert":"he","attributes":{"bold":true}},{"insert":"lp\n"}]""", m.stored)
    }

    @Test fun selectionToggleIsAllOrNothingAndSkipsNewlines() {
        val m = model("""[{"insert":"ab"},{"insert":"cd","attributes":{"bold":true}},{"insert":"\nef\n"}]""")
        assertFalse(m.isBold(0, 4))
        m.toggleBold(0, 7)
        assertEquals("""[{"insert":"abcd","attributes":{"bold":true}},{"insert":"\n"},{"insert":"ef","attributes":{"bold":true}},{"insert":"\n"}]""", m.stored)
        assertTrue(m.isBold(0, 7))
        m.toggleBold(0, 7)
        assertEquals("""[{"insert":"abcd\nef\n"}]""", m.stored)
    }

    @Test fun styleChangesKeepUnknownAttributes() {
        val m = model("""[{"insert":"x","attributes":{"link":"https://a.b"}},{"insert":"\n","attributes":{"align":"center"}}]""")
        m.toggleItalic(0, 1)
        m.toggleBullet(0, 1)
        assertEquals("""[{"insert":"x","attributes":{"link":"https://a.b","italic":true}},{"insert":"\n","attributes":{"align":"center","list":"bullet"}}]""", m.stored)
    }

    @Test fun bulletsToggleEveryTouchedLineAndReturnSplitsTheList() {
        val m = model("one\ntwo\nthree")
        m.toggleBullet(1, 5) // "one" and "two"
        assertTrue(m.isBullet(0, 5))
        assertFalse(m.isBullet(9, 9))
        // Return in a bullet line: both halves are bullets.
        assertTrue(m.replace(3, 3, "\n"))
        assertEquals(
            """[{"insert":"one"},{"insert":"\n\n","attributes":{"list":"bullet"}},{"insert":"two"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"three\n"}]""",
            m.stored,
        )
        // Return on the new, empty bullet line ends the list instead.
        assertFalse(m.replace(4, 4, "\n"))
        assertEquals(
            """[{"insert":"one"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"\ntwo"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"three\n"}]""",
            m.stored,
        )
        // Toggling with every touched line a bullet turns them off.
        m.toggleBullet(5, 8)
        assertEquals("""[{"insert":"one"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"\ntwo\nthree\n"}]""", m.stored)
    }

    @Test fun theLastLineKeepsItsFormatOutsideTheText() {
        val m = model("""[{"insert":"a"},{"insert":"\n","attributes":{"list":"bullet"}}]""")
        assertEquals("a", m.text)
        assertTrue(m.isBullet(1, 1))
        m.replace(1, 1, "\n") // a new last line, still a bullet
        // Quill merges neighbouring inserts with equal attributes.
        assertEquals("""[{"insert":"a"},{"insert":"\n\n","attributes":{"list":"bullet"}}]""", m.stored)
        assertFalse(m.replace(2, 2, "\n"))
        assertEquals("""[{"insert":"a"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"\n"}]""", m.stored)
    }

    @Test fun deletingAcrossLinesJoinsThemWithTheLaterLinesFormat() {
        val m = model("""[{"insert":"a"},{"insert":"\n","attributes":{"list":"bullet"}},{"insert":"b\n"}]""")
        m.replace(1, 2, "")
        assertEquals("""[{"insert":"ab\n"}]""", m.stored)
    }

    @Test fun pastedTextTakesTheTypingFormat() {
        val m = model("""[{"insert":"x","attributes":{"italic":true}},{"insert":"\n"}]""")
        m.replace(1, 1, "yz\nw")
        assertEquals("""[{"insert":"xyz","attributes":{"italic":true}},{"insert":"\n"},{"insert":"w","attributes":{"italic":true}},{"insert":"\n"}]""", m.stored)
    }
}
