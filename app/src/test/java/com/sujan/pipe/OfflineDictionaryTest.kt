package com.sujan.pipe

import com.sujan.pipe.data.OfflineDictionaryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets

class OfflineDictionaryTest {

    @Test
    fun `buildByteOffsetIndex and readSliceFromOffset handle UTF-8 accented words accurately`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "pipe_dict_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        try {
            val dictFile = File(tempDir, "pipe_dict.tsv")
            val idxFile = File(tempDir, "pipe_dict.idx")
            val rows = listOf(
                "apple\tnoun\tA round fruit.\t\t",
                "zebra\tnoun\tA striped African equine.\t\t",
                "éclair\tnoun\tAn oblong pastry filled with cream.\t\t",
                "über\tadj\tDenoting an outstanding example.\t\t",
            ).sortedBy { it.substringBefore('\t') }
            dictFile.writeText(rows.joinToString("\n") + "\n", StandardCharsets.UTF_8)

            val offsets = OfflineDictionaryManager.buildByteOffsetIndex(dictFile, idxFile)
            assertTrue("Expected UTF-8 2-char key éc in offsets: ${offsets.keys}", offsets.containsKey("éc"))
            assertTrue("Expected UTF-8 2-char key üb in offsets: ${offsets.keys}", offsets.containsKey("üb"))

            val eclairOffset = offsets["éc"]!!
            val eclairHits = OfflineDictionaryManager.readSliceFromOffset(dictFile, eclairOffset, "éclair", limit = 5)
            assertEquals(1, eclairHits.size)
            assertEquals("éclair", eclairHits.first().word)

            val uberOffset = offsets["üb"]!!
            val uberHits = OfflineDictionaryManager.readSliceFromOffset(dictFile, uberOffset, "über", limit = 5)
            assertEquals(1, uberHits.size)
            assertEquals("über", uberHits.first().word)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
