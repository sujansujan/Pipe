package com.sujan.pipe

import com.sujan.pipe.data.DeviceIntegrationManager
import com.sujan.pipe.model.LocalFileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncrementalFileIndexTest {

    @Test
    fun `mergeIncrementalDelta adds new files, updates modified files, and prunes deletions only in scanned folders`() {
        val base = listOf(
            LocalFileItem("keep_old.pdf", "/storage/emulated/0/Archive/keep_old.pdf", false, "Archive", 1000L, 1_000_000L),
            LocalFileItem("draft.pdf", "/storage/emulated/0/Download/draft.pdf", false, "Download", 2000L, 2_000_000L),
            LocalFileItem("deleted.apk", "/storage/emulated/0/Download/deleted.apk", false, "Download", 5000L, 3_000_000L),
        )
        val freshByPath = linkedMapOf(
            "/storage/emulated/0/Download/draft.pdf" to LocalFileItem(
                "draft.pdf", "/storage/emulated/0/Download/draft.pdf", false, "Download", 4500L, 6_000_000L
            ),
            "/storage/emulated/0/Download/new_invoice.pdf" to LocalFileItem(
                "new_invoice.pdf", "/storage/emulated/0/Download/new_invoice.pdf", false, "Download", 8192L, 9_000_000L
            ),
            "/storage/emulated/0/DCIM/Screenshots/shot.png" to LocalFileItem(
                "shot.png", "/storage/emulated/0/DCIM/Screenshots/shot.png", false, "DCIM/Screenshots", 12000L, 9_500_000L
            ),
        )
        val result = DeviceIntegrationManager.mergeIncrementalDelta(
            base = base,
            freshByPath = freshByPath,
            scannedDirPaths = setOf("/storage/emulated/0/Download"),
        )

        assertTrue(result.hasChanges)
        assertEquals(2, result.addedCount)
        assertEquals(1, result.updatedCount)
        assertEquals(1, result.deletedCount)
        assertEquals(4, result.items.size)

        val byPath = result.items.associateBy { it.absolutePath }
        // Archive file untouched because Archive wasn't in scannedDirPaths
        assertTrue("/storage/emulated/0/Archive/keep_old.pdf" in byPath)
        // Deleted Download file pruned because Download was scanned
        assertFalse("/storage/emulated/0/Download/deleted.apk" in byPath)
        // Updated file reflects new size & mtime
        assertEquals(4500L, byPath["/storage/emulated/0/Download/draft.pdf"]?.sizeBytes)
        assertEquals(6_000_000L, byPath["/storage/emulated/0/Download/draft.pdf"]?.lastModifiedMs)
        // New files added
        assertTrue("/storage/emulated/0/Download/new_invoice.pdf" in byPath)
        assertTrue("/storage/emulated/0/DCIM/Screenshots/shot.png" in byPath)
    }

    @Test
    fun `mergeIncrementalDelta reports no changes when identical entries are merged`() {
        val existing = LocalFileItem("doc.pdf", "/storage/emulated/0/Documents/doc.pdf", false, "Documents", 1024L, 5_000_000L)
        val result = DeviceIntegrationManager.mergeIncrementalDelta(
            base = listOf(existing),
            freshByPath = mapOf(existing.absolutePath to existing.copy()),
            scannedDirPaths = setOf("/storage/emulated/0/Documents"),
        )
        assertFalse(result.hasChanges)
        assertEquals(0, result.addedCount)
        assertEquals(0, result.updatedCount)
        assertEquals(0, result.deletedCount)
        assertEquals(1, result.items.size)
    }
}
