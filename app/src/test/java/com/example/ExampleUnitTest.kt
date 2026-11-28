package com.example

import com.example.data.export.ManuscriptCodec
import com.example.data.local.TuoSeedData
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.countWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ExampleUnitTest {

    @Test
    fun `word counter handles empty and prose strings`() {
        assertEquals(0, countWords(""))
        assertEquals(0, countWords("   \n\t "))
        assertEquals(5, countWords("Ashfall over the northern bastion."))
    }

    @Test
    fun `seed data populates The Unsung One library`() {
        val uid = "unit_user_1"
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
    fun `manuscript codec exports TXT, MD, HTML, DOCX, and EPUB archives`() {
        val uid = "unit_user_2"
        val profile = TuoSeedData.buildProfile(uid, "Vaelen")
        val novel = TuoSeedData.buildNovels(uid).first()
        val volumes = TuoSeedData.buildVolumes(uid)
        val chapters = TuoSeedData.buildChapters(uid)

        val txtOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(txtOut, novel, volumes, chapters, profile, ExportOptions(format = ExportFormat.TXT))
        assertTrue(txtOut.toString("UTF-8").contains(novel.title.uppercase()))

        val mdOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(mdOut, novel, volumes, chapters, profile, ExportOptions(format = ExportFormat.MARKDOWN))
        assertTrue(mdOut.toString("UTF-8").contains("# ${novel.title}"))

        val htmlOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(htmlOut, novel, volumes, chapters, profile, ExportOptions(format = ExportFormat.HTML))
        assertTrue(htmlOut.toString("UTF-8").contains("Table of Contents"))

        val docxOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(docxOut, novel, volumes, chapters, profile, ExportOptions(format = ExportFormat.DOCX))
        val docxEntries = mutableListOf<String>()
        ZipInputStream(docxOut.toByteArray().inputStream()).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                docxEntries.add(e.name)
                e = zip.nextEntry
            }
        }
        assertTrue(docxEntries.contains("word/document.xml"))

        val epubOut = ByteArrayOutputStream()
        ManuscriptCodec.exportToStream(epubOut, novel, volumes, chapters, profile, ExportOptions(format = ExportFormat.EPUB))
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
    fun `chapter word count computes live from manuscript content`() {
        val baseChapter = TuoSeedData.buildChapters("unit_user_3").first()
        val staleCached = baseChapter.copy(
            content = "Ashfall drifted across the obsidian parapet while twelve bells tolled.",
            wordCount = 999L
        )
        assertEquals(10, countWords(staleCached.content))
    }
}
