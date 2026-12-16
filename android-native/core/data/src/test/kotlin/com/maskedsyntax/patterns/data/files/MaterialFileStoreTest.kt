package com.maskedsyntax.patterns.data.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MaterialFileStoreTest {

    @get:Rule val temp = TemporaryFolder()

    private fun store(support: File = temp.newFolder(), tmp: File = temp.newFolder(), micros: Long = 1772352904120045) =
        MaterialFileStore(support, tmp, clockMicros = { micros })

    @Test fun onlyPlainFileNamesAreSafe() {
        for (ok in listOf("m_1.m4a", "a b.jpg", ".hidden", "...", "ü.png")) assertTrue(ok, MaterialFileStore.isSafeFileName(ok))
        for (bad in listOf("", ".", "..", "../x", "a/b", "a\\b", "/abs", "a\u0000b")) assertFalse(bad, MaterialFileStore.isSafeFileName(bad))
    }

    @Test fun saveCopiesUnderFlutterStyleNames() {
        val s = store()
        val src = temp.newFile("rec.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        assertEquals("m_1772352904120045.m4a", s.save(src, ".m4a"))
        assertEquals("m_1772352904120046.m4a", s.save(src, "m4a")) // never overwrites
        assertArrayEquals(byteArrayOf(1, 2, 3), s.resolve("m_1772352904120045.m4a").readBytes())
    }

    @Test fun unsafeNamesNeverTouchFilesOutsideTheFolder() {
        val support = temp.newFolder()
        val outside = File(support, "patterns.db").apply { writeText("db") }
        val s = store(support)
        s.delete("../patterns.db")
        assertTrue(outside.exists())
        assertFalse(s.resolve("../patterns.db").exists())
        assertEquals(emptyList<File>(), s.filesNamed(listOf("../patterns.db", "missing.jpg")))
    }

    @Test fun committedRestoreInterruptedBeforeSwapIsFinished() {
        val support = temp.newFolder()
        File(support, "materials").mkdirs(); File(support, "materials/old.jpg").writeText("old")
        File(support, "materials.restore").mkdirs(); File(support, "materials.restore/new.jpg").writeText("new")
        File(support, "materials.restore/.restore-committed").writeText("")
        assertEquals(listOf("new.jpg"), store(support).dir().list()!!.toList())
    }

    @Test fun uncommittedRestoreIsRolledBack() {
        val support = temp.newFolder()
        File(support, "materials").mkdirs(); File(support, "materials/old.jpg").writeText("old")
        File(support, "materials.restore").mkdirs(); File(support, "materials.restore/new.jpg").writeText("new")
        assertEquals(listOf("old.jpg"), store(support).dir().list()!!.toList())
        assertFalse(File(support, "materials.restore").exists())
    }

    @Test fun crashMidSwapPutsThePreviousFolderBack() {
        val support = temp.newFolder()
        File(support, "materials.old").mkdirs(); File(support, "materials.old/old.jpg").writeText("old")
        assertEquals(listOf("old.jpg"), store(support).dir().list()!!.toList())
    }

    @Test fun sweepRemovesOnlyOldRecordings() {
        val tmp = temp.newFolder()
        val old = File(tmp, "rec_1.m4a").apply { writeText("x"); setLastModified(0) }
        val fresh = File(tmp, "rec_2.m4a").apply { writeText("x") }
        val other = File(tmp, "keep.m4a").apply { writeText("x"); setLastModified(0) }
        assertEquals(1, store(tmp = tmp).sweepRecordingScratch())
        assertFalse(old.exists()); assertTrue(fresh.exists()); assertTrue(other.exists())
        assertEquals(1, store(tmp = tmp).sweepRecordingScratch(olderThanMillis = 0))
    }
}
