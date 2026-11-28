package com.example.data.ai

import android.util.Log
import com.example.model.Chapter
import com.example.model.CharacterProfile
import com.example.model.Novel
import com.example.model.WorldEntry
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class AiToolKind(val label: String, val promptHint: String) {
    BRAINSTORM_PLOT("Brainstorm Plot", "Suggest 4 compelling plot twists or next-scene directions consistent with the established lore."),
    DEVELOP_CHARACTER("Develop Character", "Deepen this character's internal conflict, hidden flaws, voice, and relationship dynamics."),
    IMPROVE_DIALOGUE("Refine Dialogue", "Sharpen the dialogue to increase subtext, tension, and distinct character voice."),
    GRAMMAR_SPELLING("Grammar & Proofread", "Correct grammar, punctuation, and spelling while strictly preserving the author's prose style."),
    REWRITE_PASSAGE("Rewrite Passage", "Offer a polished, atmospheric dark-fantasy rewrite of the selected or focus passage."),
    EXPAND_SCENE("Expand Scene", "Expand this scene with sensory atmosphere, character micro-actions, and pacing."),
    IMPROVE_DESCRIPTION("Enrich Description", "Enhance setting imagery and sensory texture without purple prose."),
    CHAPTER_OUTLINE("Chapter Outline", "Create a structured beat-by-beat outline for the next scenes of this chapter."),
    SUMMARIZE_CHAPTER("Summarize Chapter", "Write a concise 3-5 sentence synopsis capturing key plot turns and character shifts."),
    CHECK_CONTINUITY("Check Continuity", "Audit this chapter against the novel's characters and worldbuilding for canon or timeline inconsistencies."),
    SUGGEST_TITLES("Suggest Titles", "Propose 6 evocative chapter titles matching the dark-fantasy tone of the novel."),
    IMPROVE_PACING("Analyze Pacing", "Critique narrative pacing, tension curves, and scene transitions with specific fixes."),
    FIND_PLOT_HOLES("Find Plot Holes", "Identify logical gaps, motivation leaps, or unresolved threads in this passage/chapter."),
    CREATE_CHARACTER("Generate Character", "Draft a complete character profile (appearance, personality, motivations, arc, abilities) fitting this world."),
    ORGANIZE_LORE("Organize Worldbuilding", "Structure raw lore ideas into clean canon categories, rules, and story hooks.")
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

class AiWritingRepository {
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.75f
            }
        )
    }

    fun streamAssistantResponse(
        tool: AiToolKind,
        customInstruction: String,
        novel: Novel?,
        chapter: Chapter?,
        selectedText: String?,
        characters: List<CharacterProfile>,
        worldEntries: List<WorldEntry>
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        val prompt = buildContextPrompt(
            tool = tool,
            customInstruction = customInstruction,
            novel = novel,
            chapter = chapter,
            selectedText = selectedText,
            characters = characters,
            worldEntries = worldEntries
        )

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                model.generateContentStream(prompt).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                emit(AiStreamState.Success(accumulated.toString()))
            } else {
                emit(AiStreamState.Error("The AI assistant returned an empty response. Please try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            emit(AiStreamState.Error("AI request timed out after 60 seconds. Please try a shorter passage or retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "AI assistant failed. Check network and Firebase App Check configuration."))
        }
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.e(TAG, "AI stream error", error)
        emit(AiStreamState.Error(error.localizedMessage ?: "AI generation error."))
    }

    private fun buildContextPrompt(
        tool: AiToolKind,
        customInstruction: String,
        novel: Novel?,
        chapter: Chapter?,
        selectedText: String?,
        characters: List<CharacterProfile>,
        worldEntries: List<WorldEntry>
    ): String = buildString {
        appendLine("You are a senior fiction editor and co-authoring studio assistant.")
        appendLine("Preserve the author's voice, dark-fantasy tone, established lore, and story canon strictly.")
        appendLine("Return clean, directly usable prose or structured notes without filler preambles.")
        appendLine()

        if (novel != null) {
            appendLine("=== NOVEL CONTEXT ===")
            appendLine("Title: ${novel.title}${if (novel.subtitle.isNotBlank()) " — ${novel.subtitle}" else ""}")
            appendLine("Genre: ${novel.genre} | Status: ${novel.status}")
            if (novel.description.isNotBlank()) appendLine("Premise: ${novel.description}")
            appendLine()
        }

        if (characters.isNotEmpty()) {
            appendLine("=== CANON CHARACTERS ===")
            characters.take(8).forEach { c ->
                appendLine("- ${c.name} (${c.role}): ${c.motivations.ifBlank { c.personality }}")
            }
            appendLine()
        }

        if (worldEntries.isNotEmpty()) {
            appendLine("=== WORLDBUILDING LORE ===")
            worldEntries.take(8).forEach { w ->
                appendLine("- [${w.category}] ${w.title}: ${w.summary}")
            }
            appendLine()
        }

        if (chapter != null) {
            appendLine("=== ACTIVE CHAPTER ===")
            appendLine("Title: ${chapter.title} | Status: ${chapter.status}")
            if (chapter.summary.isNotBlank()) appendLine("Chapter Summary: ${chapter.summary}")
            if (chapter.notes.isNotBlank()) appendLine("Writer Notes: ${chapter.notes}")
            val excerpt = chapter.content.takeLast(6000)
            if (excerpt.isNotBlank()) {
                appendLine("Manuscript Excerpt:")
                appendLine(excerpt)
            }
            appendLine()
        }

        if (!selectedText.isNullOrBlank()) {
            appendLine("=== SELECTED PASSAGE ===")
            appendLine(selectedText)
            appendLine()
        }

        appendLine("=== TASK: ${tool.label} ===")
        appendLine(tool.promptHint)
        if (customInstruction.isNotBlank()) {
            appendLine("Author's specific request: $customInstruction")
        }
    }

    private companion object {
        const val TAG = "AiWritingRepo"
    }
}
