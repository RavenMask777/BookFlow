package app.bookflow.reader

import app.bookflow.core.model.BookProfile
import app.bookflow.reader.data.BookProfileStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BookProfileStoreTest {

    @Test
    fun profileUpsertResolvesOverridesAndFallsBackToGlobalDefaults() {
        val dir = Files.createTempDirectory("bf-profile-test").toFile()
        try {
            val store = BookProfileStore(dir)
            val sha = "  ABCDEF0123456789  "
            store.upsert(
                BookProfile(
                    fileSha256 = sha,
                    displayName = "Dune",
                    fontSizePx = 21,
                    condensePercent = 90,
                    panelScalePercent = 80,
                    updatedAtMs = 100L
                )
            )
            val loaded = store.get("abcdef0123456789")!!
            assertEquals("abcdef0123456789", loaded.fileSha256)
            assertEquals(21, loaded.resolveFontSizePx(globalDefault = 18))
            assertEquals(90, loaded.resolveCondensePercent(globalDefault = 100))
            assertEquals(80, loaded.resolvePanelScalePercent(globalDefault = 100))
            assertEquals(1.7f, loaded.resolveLineHeight(globalDefault = 1.7f), 0.001f)
            assertEquals("light", loaded.resolveThemeMode(globalDefault = "light"))
            assertTrue(loaded.hasAnyOverride())

            // Clearing all overrides removes the profile record
            store.upsert(BookProfile(fileSha256 = sha))
            assertNull(store.get(sha))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun corruptPrimaryProfilesFileQuarantinesAndRecoversFromBak() {
        val dir = Files.createTempDirectory("bf-profile-corrupt").toFile()
        try {
            val store = BookProfileStore(dir)
            val sha = "deadbeef"
            store.upsert(BookProfile(fileSha256 = sha, fontSizePx = 19, updatedAtMs = 1L))
            store.upsert(BookProfile(fileSha256 = sha, fontSizePx = 25, updatedAtMs = 2L))

            val primary = File(dir, "book_profiles_v1.json")
            primary.writeText("[{broken")

            val recovered = store.get(sha)!!
            assertEquals(19, recovered.fontSizePx)
            assertFalse(primary.exists())
            val quarantined = dir.listFiles { _, name ->
                name.startsWith("book_profiles_v1.json.corrupt-")
            }.orEmpty()
            assertEquals(1, quarantined.size)
        } finally {
            dir.deleteRecursively()
        }
    }
}
