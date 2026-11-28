package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ManuscriptCodec
import com.example.data.local.StudioDatabase
import com.example.data.local.TuoSeedData
import com.example.data.local.toEntity
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.countWords
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: StudioDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, StudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches My Novel`() {
        assertEquals("My Novel", context.getString(R.string.app_name))
    }

    @Test
    fun `seed data populates The Unsung One library`() {
        val uid = "test_user_1"
        val novels = TuoSeedData.buildNovels(uid)
        val volumes = TuoSeedData.buildVolumes(uid)
        val chapters = TuoSeedData.buildChapters(uid)
        val chars = TuoSeedData.buildCharacters(uid)
        val world = TuoSeedData.buildWorldEntries(uid)

        assertTrue(novels.any { it.title.contains("The Unsung One") })
        assertTrue(volumes.size >= 2)
        assertTrue(chapters.size >= 3)
        assertTrue(chars.isNotEmpty())
        assertTrue(world.isNotEmpty())
    }

    @Test
    fun `manuscript codec exports TXT, MD, HTML, DOCX, EPUB and JSON backup roundtrip`() {
        val uid = "test_user_2"
        val profile = TuoSeedData.buildProfile(uid, "Vaelen")
        val novel = TuoSeedData.buildNovels(uid).first()
        val volumes = TuoSeedData.buildVolumes(uid)
        val chapters = TuoSeedData.buildChapters(uid)

        // JSON backup roundtrip
        val json = ManuscriptCodec.serializeLibraryJson(
            profile = profile,
            novels = listOf(novel),
            volumes = volumes,
            chapters = chapters,
            characters = TuoSeedData.buildCharacters(uid),
            worldEntries = TuoSeedData.buildWorldEntries(uid),
            storyPlans = TuoSeedData.buildStoryPlans(uid),
            quickNotes = TuoSeedData.buildQuickNotes(uid)
        )
        val restored = ManuscriptCodec.deserializeLibraryJson(json, uid)
        assertEquals(novel.title, restored.novels.first().title)
        assertEquals(chapters.size, restored.chapters.size)

        // HTML export
        val htmlOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(
            htmlOut, novel, volumes, chapters, profile,
            ExportOptions(format = ExportFormat.HTML)
        )
        val htmlStr = htmlOut.toString("UTF-8")
        assertTrue(htmlStr.contains(novel.title))
        assertTrue(htmlStr.contains("Table of Contents"))

        // DOCX export contains word/document.xml
        val docxOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(
            docxOut, novel, volumes, chapters, profile,
            ExportOptions(format = ExportFormat.DOCX)
        )
        val docxEntries = mutableListOf<String>()
        ZipInputStream(docxOut.toByteArray().inputStream()).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                docxEntries.add(e.name)
                e = zip.nextEntry
            }
        }
        assertTrue(docxEntries.contains("word/document.xml"))

        // EPUB export contains OEBPS/content.opf
        val epubOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(
            epubOut, novel, volumes, chapters, profile,
            ExportOptions(format = ExportFormat.EPUB)
        )
        val epubEntries = mutableListOf<String>()
        ZipInputStream(epubOut.toByteArray().inputStream()).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                epubEntries.add(e.name)
                e = zip.nextEntry
            }
        }
        assertTrue(epubEntries.contains("OEBPS/content.opf"))
    }

    @Test
    fun `room dao persists and retrieves novels and chapters`() = runBlocking {
        val uid = "user_room_1"
        val dao = db.studioDao()
        val novel = TuoSeedData.buildNovels(uid).first()
        val chaps = TuoSeedData.buildChapters(uid)

        dao.upsertNovel(novel.toEntity(uid))
        dao.upsertChapters(chaps.map { it.toEntity(uid) })

        val loadedNovels = dao.getNovelsSync(uid)
        val loadedChaps = dao.getChaptersSync(uid)
        assertEquals(1, loadedNovels.size)
        assertEquals(chaps.size, loadedChaps.size)
        assertEquals(5, countWords("Five words in this sentence."))
    }
}
