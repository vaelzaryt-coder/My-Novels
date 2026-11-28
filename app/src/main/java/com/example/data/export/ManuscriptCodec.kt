package com.example.data.export

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Html
import com.example.model.AuthorProfile
import com.example.model.Chapter
import com.example.model.CharacterProfile
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.Volume
import com.example.model.WorldEntry
import com.example.model.countWords
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class LibraryBackupPayload(
    val exportedAtEpochMs: Long,
    val profile: AuthorProfile?,
    val novels: List<Novel>,
    val volumes: List<Volume>,
    val chapters: List<Chapter>,
    val characters: List<CharacterProfile>,
    val worldEntries: List<WorldEntry>,
    val storyPlans: List<StoryPlanItem>,
    val quickNotes: List<QuickNote>
)

data class ImportedManuscript(
    val title: String,
    val chapters: List<Pair<String, String>>
)

object ManuscriptCodec {

    fun exportToStream(
        outputStream: OutputStream,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ) {
        when (options.format) {
            ExportFormat.TXT -> {
                outputStream.write(buildPlainText(novel, volumes, chapters, profile, options).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.MARKDOWN -> {
                outputStream.write(buildMarkdown(novel, volumes, chapters, profile, options).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.HTML -> {
                outputStream.write(buildSelfContainedHtml(novel, volumes, chapters, profile, options).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.PDF -> {
                writePdf(outputStream, novel, volumes, chapters, profile, options)
            }
            ExportFormat.DOCX -> {
                writeDocx(outputStream, novel, volumes, chapters, profile, options)
            }
            ExportFormat.EPUB -> {
                writeEpub(outputStream, novel, volumes, chapters, profile, options)
            }
        }
        outputStream.flush()
    }

    fun importFromUri(context: Context, uri: Uri, displayName: String?): ImportedManuscript {
        val lower = (displayName ?: uri.lastPathSegment ?: "").lowercase(Locale.ROOT)
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open selected file.")

        val baseTitle = (displayName ?: "Imported Manuscript")
            .substringBeforeLast(".")
            .ifBlank { "Imported Manuscript" }

        return when {
            lower.endsWith(".docx") -> parseDocx(rawBytes, baseTitle)
            lower.endsWith(".epub") -> parseEpub(rawBytes, baseTitle)
            lower.endsWith(".html") || lower.endsWith(".htm") -> {
                val htmlText = rawBytes.toString(Charsets.UTF_8)
                val body = htmlText.substringAfter("<body", htmlText).substringAfter(">", htmlText)
                val stripped = Html.fromHtml(body, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                splitIntoChapters(baseTitle, stripped)
            }
            else -> {
                val text = rawBytes.toString(Charsets.UTF_8).trim()
                splitIntoChapters(baseTitle, text)
            }
        }
    }

    fun serializeLibraryJson(
        profile: AuthorProfile?,
        novels: List<Novel>,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        characters: List<CharacterProfile>,
        worldEntries: List<WorldEntry>,
        storyPlans: List<StoryPlanItem>,
        quickNotes: List<QuickNote>
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAtEpochMs", System.currentTimeMillis())

        profile?.let { p ->
            root.put("profile", JSONObject().apply {
                put("penName", p.penName)
                put("bio", p.bio)
                put("avatarPreset", p.avatarPreset)
                put("dailyWordGoal", p.dailyWordGoal)
                put("weeklyWordGoal", p.weeklyWordGoal)
                put("currentStreak", p.currentStreak)
                put("todayWordCount", p.todayWordCount)
                put("weeklyWordCount", p.weeklyWordCount)
                put("backupFrequency", p.backupFrequency)
                put("autoBackupEnabled", p.autoBackupEnabled)
            })
        }

        root.put("novels", JSONArray().apply {
            novels.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("subtitle", n.subtitle)
                    put("description", n.description)
                    put("genre", n.genre)
                    put("status", n.status)
                    put("collectionName", n.collectionName)
                    put("coverKey", n.coverKey)
                    put("tags", JSONArray(n.tags))
                    put("targetWordCount", n.targetWordCount)
                    put("totalWordCount", n.totalWordCount)
                    put("chapterCount", n.chapterCount)
                    put("volumeCount", n.volumeCount)
                    put("favorite", n.favorite)
                    put("archived", n.archived)
                    put("googleDocId", n.googleDocId)
                    put("lastEditedEpochMs", n.lastEditedEpochMs)
                })
            }
        })

        root.put("volumes", JSONArray().apply {
            volumes.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("novelId", v.novelId)
                    put("title", v.title)
                    put("summary", v.summary)
                    put("orderIndex", v.orderIndex)
                    put("archived", v.archived)
                })
            }
        })

        root.put("chapters", JSONArray().apply {
            chapters.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("novelId", c.novelId)
                    put("volumeId", c.volumeId)
                    put("title", c.title)
                    put("content", c.content)
                    put("summary", c.summary)
                    put("notes", c.notes)
                    put("status", c.status)
                    put("orderIndex", c.orderIndex)
                    put("wordCount", c.wordCount)
                    put("targetWordCount", c.targetWordCount)
                    put("archived", c.archived)
                    put("googleDocId", c.googleDocId)
                    put("lastEditedEpochMs", c.lastEditedEpochMs)
                })
            }
        })

        root.put("characters", JSONArray().apply {
            characters.forEach { ch ->
                put(JSONObject().apply {
                    put("id", ch.id)
                    put("novelId", ch.novelId)
                    put("name", ch.name)
                    put("role", ch.role)
                    put("appearance", ch.appearance)
                    put("personality", ch.personality)
                    put("background", ch.background)
                    put("motivations", ch.motivations)
                    put("relationships", ch.relationships)
                    put("abilities", ch.abilities)
                    put("characterArc", ch.characterArc)
                    put("importantEvents", ch.importantEvents)
                    put("personalNotes", ch.personalNotes)
                    put("portraitUri", ch.portraitUri)
                    put("linkedChapterIds", JSONArray(ch.linkedChapterIds))
                })
            }
        })

        root.put("worldEntries", JSONArray().apply {
            worldEntries.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("novelId", w.novelId)
                    put("category", w.category)
                    put("title", w.title)
                    put("summary", w.summary)
                    put("details", w.details)
                    put("linkedEntityRefs", JSONArray(w.linkedEntityRefs))
                })
            }
        })

        root.put("storyPlans", JSONArray().apply {
            storyPlans.forEach { sp ->
                put(JSONObject().apply {
                    put("id", sp.id)
                    put("novelId", sp.novelId)
                    put("kind", sp.kind)
                    put("title", sp.title)
                    put("description", sp.description)
                    put("chronologyOrder", sp.chronologyOrder)
                    put("eraOrTimestamp", sp.eraOrTimestamp)
                    put("statusLabel", sp.statusLabel)
                    put("linkedChapterId", sp.linkedChapterId)
                })
            }
        })

        root.put("quickNotes", JSONArray().apply {
            quickNotes.forEach { qn ->
                put(JSONObject().apply {
                    put("id", qn.id)
                    put("title", qn.title)
                    put("body", qn.body)
                    put("inbox", qn.inbox)
                    put("linkedNovelId", qn.linkedNovelId)
                    put("linkedChapterId", qn.linkedChapterId)
                    put("linkedTargetLabel", qn.linkedTargetLabel)
                })
            }
        })

        return root.toString(2)
    }

    fun deserializeLibraryJson(jsonString: String, userId: String): LibraryBackupPayload {
        val root = JSONObject(jsonString)
        val exportedAt = root.optLong("exportedAtEpochMs", 0L)

        val profileObj = root.optJSONObject("profile")
        val profile = profileObj?.let { p ->
            AuthorProfile(
                id = userId,
                userId = userId,
                penName = p.optString("penName", "Author"),
                bio = p.optString("bio", ""),
                avatarPreset = p.optString("avatarPreset", "tuo_author"),
                dailyWordGoal = p.optLong("dailyWordGoal", 1500L),
                weeklyWordGoal = p.optLong("weeklyWordGoal", 10000L),
                currentStreak = p.optLong("currentStreak", 0L),
                todayWordCount = p.optLong("todayWordCount", 0L),
                weeklyWordCount = p.optLong("weeklyWordCount", 0L),
                backupFrequency = p.optString("backupFrequency", "MANUAL"),
                autoBackupEnabled = p.optBoolean("autoBackupEnabled", false)
            )
        }

        val novelsArr = root.optJSONArray("novels") ?: JSONArray()
        val novels = (0 until novelsArr.length()).map { idx ->
            val o = novelsArr.getJSONObject(idx)
            val tagsArr = o.optJSONArray("tags") ?: JSONArray()
            Novel(
                id = o.getString("id"),
                userId = userId,
                title = o.optString("title", "Untitled"),
                subtitle = o.optString("subtitle", ""),
                description = o.optString("description", ""),
                genre = o.optString("genre", "Fantasy"),
                status = o.optString("status", "DRAFTING"),
                collectionName = o.optString("collectionName", ""),
                coverKey = o.optString("coverKey", "tuo_cover"),
                tags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
                targetWordCount = o.optLong("targetWordCount", 80000L),
                totalWordCount = o.optLong("totalWordCount", 0L),
                chapterCount = o.optLong("chapterCount", 0L),
                volumeCount = o.optLong("volumeCount", 0L),
                favorite = o.optBoolean("favorite", false),
                archived = o.optBoolean("archived", false),
                googleDocId = o.optString("googleDocId", ""),
                lastEditedEpochMs = o.optLong("lastEditedEpochMs", exportedAt)
            )
        }

        val volsArr = root.optJSONArray("volumes") ?: JSONArray()
        val volumes = (0 until volsArr.length()).map { idx ->
            val o = volsArr.getJSONObject(idx)
            Volume(
                id = o.getString("id"),
                userId = userId,
                novelId = o.optString("novelId", ""),
                title = o.optString("title", "Volume"),
                summary = o.optString("summary", ""),
                orderIndex = o.optLong("orderIndex", idx.toLong()),
                archived = o.optBoolean("archived", false)
            )
        }

        val chapsArr = root.optJSONArray("chapters") ?: JSONArray()
        val chapters = (0 until chapsArr.length()).map { idx ->
            val o = chapsArr.getJSONObject(idx)
            val content = o.optString("content", "")
            Chapter(
                id = o.getString("id"),
                userId = userId,
                novelId = o.optString("novelId", ""),
                volumeId = o.optString("volumeId", ""),
                title = o.optString("title", "Chapter"),
                content = content,
                summary = o.optString("summary", ""),
                notes = o.optString("notes", ""),
                status = o.optString("status", "DRAFT"),
                orderIndex = o.optLong("orderIndex", idx.toLong()),
                wordCount = o.optLong("wordCount", countWords(content).toLong()),
                targetWordCount = o.optLong("targetWordCount", 2500L),
                archived = o.optBoolean("archived", false),
                googleDocId = o.optString("googleDocId", ""),
                lastEditedEpochMs = o.optLong("lastEditedEpochMs", exportedAt)
            )
        }

        val charArr = root.optJSONArray("characters") ?: JSONArray()
        val characters = (0 until charArr.length()).map { idx ->
            val o = charArr.getJSONObject(idx)
            val linkedArr = o.optJSONArray("linkedChapterIds") ?: JSONArray()
            CharacterProfile(
                id = o.getString("id"),
                userId = userId,
                novelId = o.optString("novelId", ""),
                name = o.optString("name", "Character"),
                role = o.optString("role", ""),
                appearance = o.optString("appearance", ""),
                personality = o.optString("personality", ""),
                background = o.optString("background", ""),
                motivations = o.optString("motivations", ""),
                relationships = o.optString("relationships", ""),
                abilities = o.optString("abilities", ""),
                characterArc = o.optString("characterArc", ""),
                importantEvents = o.optString("importantEvents", ""),
                personalNotes = o.optString("personalNotes", ""),
                portraitUri = o.optString("portraitUri", ""),
                linkedChapterIds = (0 until linkedArr.length()).map { linkedArr.getString(it) }
            )
        }

        val worldArr = root.optJSONArray("worldEntries") ?: JSONArray()
        val worldEntries = (0 until worldArr.length()).map { idx ->
            val o = worldArr.getJSONObject(idx)
            val refs = o.optJSONArray("linkedEntityRefs") ?: JSONArray()
            WorldEntry(
                id = o.getString("id"),
                userId = userId,
                novelId = o.optString("novelId", ""),
                category = o.optString("category", "LOCATIONS"),
                title = o.optString("title", "Entry"),
                summary = o.optString("summary", ""),
                details = o.optString("details", ""),
                linkedEntityRefs = (0 until refs.length()).map { refs.getString(it) }
            )
        }

        val planArr = root.optJSONArray("storyPlans") ?: JSONArray()
        val storyPlans = (0 until planArr.length()).map { idx ->
            val o = planArr.getJSONObject(idx)
            StoryPlanItem(
                id = o.getString("id"),
                userId = userId,
                novelId = o.optString("novelId", ""),
                kind = o.optString("kind", "OUTLINE"),
                title = o.optString("title", "Plan"),
                description = o.optString("description", ""),
                chronologyOrder = o.optLong("chronologyOrder", idx.toLong()),
                eraOrTimestamp = o.optString("eraOrTimestamp", ""),
                statusLabel = o.optString("statusLabel", "Planned"),
                linkedChapterId = o.optString("linkedChapterId", "")
            )
        }

        val noteArr = root.optJSONArray("quickNotes") ?: JSONArray()
        val quickNotes = (0 until noteArr.length()).map { idx ->
            val o = noteArr.getJSONObject(idx)
            QuickNote(
                id = o.getString("id"),
                userId = userId,
                title = o.optString("title", "Note"),
                body = o.optString("body", ""),
                inbox = o.optBoolean("inbox", true),
                linkedNovelId = o.optString("linkedNovelId", ""),
                linkedChapterId = o.optString("linkedChapterId", ""),
                linkedTargetLabel = o.optString("linkedTargetLabel", "")
            )
        }

        return LibraryBackupPayload(
            exportedAtEpochMs = exportedAt,
            profile = profile,
            novels = novels,
            volumes = volumes,
            chapters = chapters,
            characters = characters,
            worldEntries = worldEntries,
            storyPlans = storyPlans,
            quickNotes = quickNotes
        )
    }

    private fun stripFormatting(text: String): String =
        text.replace(Regex("[*_`#>]"), "").trim()

    private fun buildPlainText(
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ): String = buildString {
        if (options.includeTitlePage) {
            appendLine(novel.title.uppercase())
            if (novel.subtitle.isNotBlank()) appendLine(novel.subtitle)
            if (options.includeAuthorInfo) appendLine("By ${profile.penName}")
            appendLine()
            appendLine("============================================================")
            appendLine()
        }
        if (options.includeTableOfContents) {
            appendLine("TABLE OF CONTENTS")
            chapters.forEachIndexed { idx, ch ->
                appendLine("${idx + 1}. ${ch.title}")
            }
            appendLine()
            appendLine("============================================================")
            appendLine()
        }
        val volMap = volumes.associateBy { it.id }
        var currentVol = ""
        chapters.forEachIndexed { idx, ch ->
            if (ch.volumeId.isNotBlank() && ch.volumeId != currentVol) {
                currentVol = ch.volumeId
                volMap[ch.volumeId]?.let { v ->
                    appendLine(v.title.uppercase())
                    appendLine()
                }
            }
            appendLine(ch.title)
            appendLine("------------------------------------------------------------")
            if (options.includeOutlines && ch.summary.isNotBlank()) {
                appendLine("Synopsis: ${ch.summary}")
                appendLine()
            }
            if (options.includeChapterNotes && ch.notes.isNotBlank()) {
                appendLine("Notes: ${ch.notes}")
                appendLine()
            }
            val body = if (options.preserveFormatting) ch.content else stripFormatting(ch.content)
            appendLine(body)
            if (idx < chapters.lastIndex) {
                appendLine()
                appendLine("* * *")
                appendLine()
            }
        }
    }

    private fun buildMarkdown(
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ): String = buildString {
        if (options.includeTitlePage) {
            appendLine("# ${novel.title}")
            if (novel.subtitle.isNotBlank()) appendLine("*${novel.subtitle}*")
            if (options.includeAuthorInfo) appendLine("\n**Author:** ${profile.penName}")
            appendLine("\n---\n")
        }
        if (options.includeTableOfContents) {
            appendLine("## Table of Contents")
            chapters.forEachIndexed { idx, ch ->
                appendLine("${idx + 1}. ${ch.title}")
            }
            appendLine("\n---\n")
        }
        val volMap = volumes.associateBy { it.id }
        var currentVol = ""
        chapters.forEachIndexed { idx, ch ->
            if (ch.volumeId.isNotBlank() && ch.volumeId != currentVol) {
                currentVol = ch.volumeId
                volMap[ch.volumeId]?.let { v ->
                    appendLine("## ${v.title}\n")
                }
            }
            appendLine("### ${ch.title}\n")
            if (options.includeOutlines && ch.summary.isNotBlank()) {
                appendLine("> **Synopsis:** ${ch.summary}\n")
            }
            if (options.includeChapterNotes && ch.notes.isNotBlank()) {
                appendLine("> **Writer Notes:** ${ch.notes}\n")
            }
            val body = if (options.preserveFormatting) ch.content else stripFormatting(ch.content)
            appendLine(body)
            if (idx < chapters.lastIndex) appendLine("\n---\n")
        }
    }

    private fun markdownParagraphsToHtml(raw: String, preserveFormatting: Boolean): String {
        val text = if (preserveFormatting) raw else stripFormatting(raw)
        return text.split("\n\n").joinToString("\n") { block ->
            val trimmed = block.trim()
            when {
                trimmed == "* * *" || trimmed == "---" -> "<div class=\"scene-break\">✦ &nbsp; ✦ &nbsp; ✦</div>"
                trimmed.startsWith("### ") -> "<h3>${escapeHtml(trimmed.removePrefix("### "))}</h3>"
                trimmed.startsWith("## ") -> "<h2>${escapeHtml(trimmed.removePrefix("## "))}</h2>"
                trimmed.startsWith("# ") -> "<h1>${escapeHtml(trimmed.removePrefix("# "))}</h1>"
                trimmed.startsWith("> ") -> "<blockquote>${inlineHtml(trimmed.removePrefix("> "))}</blockquote>"
                trimmed.startsWith("- ") -> {
                    val items = trimmed.lines().joinToString("") { line ->
                        "<li>${inlineHtml(line.removePrefix("- ").trim())}</li>"
                    }
                    "<ul>$items</ul>"
                }
                else -> "<p>${inlineHtml(trimmed).replace("\n", "<br/>")}</p>"
            }
        }
    }

    private fun inlineHtml(raw: String): String {
        var s = escapeHtml(raw)
        s = s.replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
        s = s.replace(Regex("\\*(.+?)\\*"), "<em>$1</em>")
        s = s.replace(Regex("&lt;u&gt;(.+?)&lt;/u&gt;"), "<u>$1</u>")
        return s
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun buildSelfContainedHtml(
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val tocHtml = if (options.includeTableOfContents) {
            "<nav class=\"toc\"><h2>Table of Contents</h2><ol>" +
                chapters.mapIndexed { idx, c ->
                    "<li><a href=\"#chap_$idx\">${escapeHtml(c.title)}</a></li>"
                }.joinToString("") +
                "</ol></nav>"
        } else ""

        val volMap = volumes.associateBy { it.id }
        var currentVol = ""
        val chaptersHtml = chapters.mapIndexed { idx, ch ->
            val volHeader = if (ch.volumeId.isNotBlank() && ch.volumeId != currentVol) {
                currentVol = ch.volumeId
                volMap[ch.volumeId]?.let { v -> "<h2 class=\"volume-heading\">${escapeHtml(v.title)}</h2>" } ?: ""
            } else ""
            val outlineHtml = if (options.includeOutlines && ch.summary.isNotBlank()) {
                "<div class=\"meta-box\"><strong>Synopsis:</strong> ${escapeHtml(ch.summary)}</div>"
            } else ""
            val notesHtml = if (options.includeChapterNotes && ch.notes.isNotBlank()) {
                "<div class=\"meta-box\"><strong>Notes:</strong> ${escapeHtml(ch.notes)}</div>"
            } else ""
            val bodyHtml = markdownParagraphsToHtml(ch.content, options.preserveFormatting)
            """
            $volHeader
            <section id="chap_$idx" class="chapter">
              <h2 class="chapter-title">${escapeHtml(ch.title)}</h2>
              $outlineHtml
              $notesHtml
              $bodyHtml
            </section>
            """.trimIndent()
        }.joinToString("\n<hr class=\"chapter-divider\"/>\n")

        val titlePage = if (options.includeTitlePage) {
            """
            <header class="title-page">
              <p class="genre">${escapeHtml(novel.genre)} · ${chapters.sumOf { it.wordCount }} words</p>
              <h1>${escapeHtml(novel.title)}</h1>
              ${if (novel.subtitle.isNotBlank()) "<p class=\"subtitle\">${escapeHtml(novel.subtitle)}</p>" else ""}
              ${if (options.includeAuthorInfo) "<p class=\"author\">By ${escapeHtml(profile.penName)}</p>" else ""}
              <p class="date">Exported $dateStr</p>
            </header>
            """.trimIndent()
        } else ""

        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>${escapeHtml(novel.title)}</title>
          <style>
            :root { color-scheme: dark; }
            body {
              margin: 0; padding: 32px 20px; background: #070a14; color: #f3efe6;
              font-family: Georgia, "Times New Roman", serif; line-height: 1.75;
            }
            main { max-width: 760px; margin: 0 auto; background: #0c1224; padding: 40px 32px; border: 1px solid #253256; border-radius: 14px; }
            .title-page { text-align: center; padding: 36px 0 42px; border-bottom: 1px solid #253256; margin-bottom: 32px; }
            .title-page h1 { font-size: 2.3rem; margin: 8px 0; color: #f3efe6; }
            .subtitle { color: #cbb8ea; font-style: italic; font-size: 1.15rem; }
            .genre { font-family: sans-serif; text-transform: uppercase; letter-spacing: 0.14em; font-size: 0.78rem; color: #7fa3ff; }
            .author { font-family: sans-serif; color: #b4bdcb; margin-top: 18px; }
            .date { font-family: sans-serif; color: #79839a; font-size: 0.85rem; }
            .toc { background: #10172b; padding: 20px 24px; border-radius: 10px; border: 1px solid #253256; margin-bottom: 32px; }
            .toc h2 { margin-top: 0; font-family: sans-serif; font-size: 1rem; color: #7fa3ff; }
            .toc a { color: #f3efe6; text-decoration: none; }
            .volume-heading { color: #cbb8ea; border-bottom: 1px solid #261734; padding-bottom: 6px; margin-top: 40px; }
            .chapter-title { color: #f3efe6; margin-top: 28px; }
            .meta-box { background: #161f38; border-left: 3px solid #3a66d8; padding: 10px 14px; font-family: sans-serif; font-size: 0.9rem; margin: 14px 0; border-radius: 4px; }
            blockquote { border-left: 3px solid #b83348; margin: 18px 0; padding: 6px 16px; color: #d8d2c7; font-style: italic; background: #12172b; }
            .scene-break { text-align: center; letter-spacing: 0.5em; color: #b83348; margin: 26px 0; }
            .chapter-divider { border: 0; border-top: 1px solid #253256; margin: 40px 0; }
            p { text-indent: 1.4em; margin: 0 0 1.05em; }
          </style>
        </head>
        <body>
          <main>
            $titlePage
            $tocHtml
            $chaptersHtml
          </main>
        </body>
        </html>
        """.trimIndent()
    }

    private fun writePdf(
        outputStream: OutputStream,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 52f
        val usableWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 22f
            color = android.graphics.Color.BLACK
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 15f
            color = android.graphics.Color.rgb(25, 45, 95)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = 11.5f
            color = android.graphics.Color.DKGRAY
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = margin + 20f

        fun newPage() {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            y = margin + 16f
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float) {
            val words = text.split(Regex("\\s+"))
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > usableWidth && line.isNotEmpty()) {
                    if (y + lineHeight > pageHeight - margin) newPage()
                    page.canvas.drawText(line.toString(), margin, y, paint)
                    y += lineHeight
                    line = StringBuilder(word)
                } else {
                    line = StringBuilder(candidate)
                }
            }
            if (line.isNotEmpty()) {
                if (y + lineHeight > pageHeight - margin) newPage()
                page.canvas.drawText(line.toString(), margin, y, paint)
                y += lineHeight
            }
        }

        if (options.includeTitlePage) {
            y = 180f
            drawWrapped(novel.title, titlePaint, 28f)
            if (novel.subtitle.isNotBlank()) drawWrapped(novel.subtitle, headingPaint, 22f)
            y += 16f
            if (options.includeAuthorInfo) drawWrapped("By ${profile.penName}", bodyPaint, 18f)
            drawWrapped("${novel.genre} · ${chapters.sumOf { it.wordCount }} words", bodyPaint, 18f)
            newPage()
        }

        if (options.includeTableOfContents) {
            drawWrapped("Table of Contents", titlePaint, 26f)
            y += 8f
            chapters.forEachIndexed { idx, ch ->
                drawWrapped("${idx + 1}. ${ch.title} (${ch.wordCount} words)", bodyPaint, 17f)
            }
            newPage()
        }

        val volMap = volumes.associateBy { it.id }
        var lastVol = ""
        chapters.forEachIndexed { idx, ch ->
            if (idx > 0) newPage()
            if (ch.volumeId.isNotBlank() && ch.volumeId != lastVol) {
                lastVol = ch.volumeId
                volMap[ch.volumeId]?.let { v ->
                    drawWrapped(v.title, headingPaint, 22f)
                    y += 8f
                }
            }
            drawWrapped(ch.title, titlePaint, 26f)
            y += 10f
            if (options.includeOutlines && ch.summary.isNotBlank()) {
                drawWrapped("Synopsis: ${ch.summary}", bodyPaint, 16f)
                y += 8f
            }
            if (options.includeChapterNotes && ch.notes.isNotBlank()) {
                drawWrapped("Writer Notes: ${ch.notes}", bodyPaint, 16f)
                y += 8f
            }
            val clean = if (options.preserveFormatting) ch.content else stripFormatting(ch.content)
            clean.split("\n").forEach { paragraph ->
                if (paragraph.isBlank()) {
                    y += 9f
                } else {
                    drawWrapped(paragraph.trim(), bodyPaint, 16.5f)
                    y += 4f
                }
            }
        }

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    private fun writeDocx(
        outputStream: OutputStream,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ) {
        val text = buildPlainText(novel, volumes, chapters, profile, options)
        val paragraphsXml = text.split("\n").joinToString("\n") { line ->
            val escaped = escapeHtml(line)
            "<w:p><w:r><w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
        }

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                $paragraphsXml
                <w:sectPr/>
              </w:body>
            </w:document>
        """.trimIndent()

        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val rels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(contentTypes.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(rels.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    private fun writeEpub(
        outputStream: OutputStream,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ) {
        val manifestItems = StringBuilder()
        val spineItems = StringBuilder()
        val navItems = StringBuilder()

        ZipOutputStream(outputStream).use { zip ->
            // mimetype must be stored uncompressed ideally; standard ZipEntry works cleanly for readers
            zip.putNextEntry(ZipEntry("mimetype"))
            zip.write("application/epub+zip".toByteArray(Charsets.US_ASCII))
            zip.closeEntry()

            val containerXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
            """.trimIndent()
            zip.putNextEntry(ZipEntry("META-INF/container.xml"))
            zip.write(containerXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            chapters.forEachIndexed { idx, ch ->
                val fileName = "chapter_${idx + 1}.xhtml"
                manifestItems.appendLine("""<item id="chap$idx" href="$fileName" media-type="application/xhtml+xml"/>""")
                spineItems.appendLine("""<itemref idref="chap$idx"/>""")
                navItems.appendLine("""<li><a href="$fileName">${escapeHtml(ch.title)}</a></li>""")

                val body = markdownParagraphsToHtml(ch.content, options.preserveFormatting)
                val xhtml = """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <!DOCTYPE html>
                    <html xmlns="http://www.w3.org/1999/xhtml">
                    <head><title>${escapeHtml(ch.title)}</title></head>
                    <body>
                      <h1>${escapeHtml(ch.title)}</h1>
                      $body
                    </body>
                    </html>
                """.trimIndent()
                zip.putNextEntry(ZipEntry("OEBPS/$fileName"))
                zip.write(xhtml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val navXhtml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                <head><title>Table of Contents</title></head>
                <body>
                  <nav epub:type="toc" id="toc">
                    <h1>${escapeHtml(novel.title)}</h1>
                    <ol>$navItems</ol>
                  </nav>
                </body>
                </html>
            """.trimIndent()
            zip.putNextEntry(ZipEntry("OEBPS/nav.xhtml"))
            zip.write(navXhtml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            val opf = """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="bookid">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="bookid">${escapeHtml(novel.id)}</dc:identifier>
                    <dc:title>${escapeHtml(novel.title)}</dc:title>
                    <dc:creator>${escapeHtml(profile.penName)}</dc:creator>
                    <dc:language>en</dc:language>
                  </metadata>
                  <manifest>
                    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                    $manifestItems
                  </manifest>
                  <spine>
                    $spineItems
                  </spine>
                </package>
            """.trimIndent()
            zip.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zip.write(opf.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    }

    private fun parseDocx(bytes: ByteArray, fallbackTitle: String): ImportedManuscript {
        var docXml = ""
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    docXml = out.toString(Charsets.UTF_8.name())
                    break
                }
                entry = zip.nextEntry
            }
        }
        if (docXml.isBlank()) throw IllegalStateException("No word/document.xml found inside DOCX.")
        val paragraphs = docXml.split("</w:p>").mapNotNull { block ->
            val texts = Regex("<w:t[^>]*>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)
                .findAll(block)
                .map { it.groupValues[1] }
                .joinToString("")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim()
            texts.takeIf { it.isNotBlank() }
        }
        return splitIntoChapters(fallbackTitle, paragraphs.joinToString("\n\n"))
    }

    private fun parseEpub(bytes: ByteArray, fallbackTitle: String): ImportedManuscript {
        val chapters = mutableListOf<Pair<String, String>>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase(Locale.ROOT)
                if ((lower.endsWith(".xhtml") || lower.endsWith(".html")) && !lower.contains("nav.")) {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    val raw = out.toString(Charsets.UTF_8.name())
                    val title = Regex("<title[^>]*>(.*?)</title>", RegexOption.IGNORE_CASE)
                        .find(raw)?.groupValues?.getOrNull(1)?.trim()
                        ?.ifBlank { null } ?: "Chapter ${chapters.size + 1}"
                    val body = raw.substringAfter("<body", raw).substringAfter(">", raw)
                    val plain = Html.fromHtml(body, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                    if (plain.isNotBlank()) {
                        chapters.add(title to plain)
                    }
                }
                entry = zip.nextEntry
            }
        }
        if (chapters.isEmpty()) throw IllegalStateException("No readable chapters found inside EPUB.")
        return ImportedManuscript(fallbackTitle, chapters)
    }

    private fun splitIntoChapters(novelTitle: String, fullText: String): ImportedManuscript {
        val lines = fullText.lines()
        val chapters = mutableListOf<Pair<String, String>>()
        var currentTitle = "Chapter 1"
        val currentBody = StringBuilder()
        val chapterHeaderRegex = Regex("^(#{1,3}\\s+)?(Chapter|Prologue|Epilogue|Part)\\b.*", RegexOption.IGNORE_CASE)

        for (line in lines) {
            val trimmed = line.trim()
            if (chapterHeaderRegex.matches(trimmed) && trimmed.length < 100) {
                if (currentBody.isNotBlank()) {
                    chapters.add(currentTitle to currentBody.toString().trim())
                    currentBody.clear()
                }
                currentTitle = trimmed.removePrefix("#").removePrefix("#").removePrefix("#").trim()
            } else {
                currentBody.appendLine(line)
            }
        }
        if (currentBody.isNotBlank()) {
            chapters.add(currentTitle to currentBody.toString().trim())
        }
        if (chapters.isEmpty()) {
            chapters.add("Chapter 1" to fullText)
        }
        return ImportedManuscript(novelTitle, chapters)
    }
}
