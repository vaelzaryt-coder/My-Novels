package com.example.data.local

import com.example.model.AuthorProfile
import com.example.model.Chapter
import com.example.model.ChapterStatus
import com.example.model.CharacterProfile
import com.example.model.Novel
import com.example.model.NovelStatus
import com.example.model.QuickNote
import com.example.model.StoryPlanItem
import com.example.model.StoryPlanKind
import com.example.model.Volume
import com.example.model.WorldCategory
import com.example.model.WorldEntry
import com.example.model.WritingActivity
import com.example.model.countWords

object TuoSeedData {
    const val TUO_NOVEL_ID = "novel_tuo_unsung_one"
    const val VOL_1_ID = "vol_tuo_1_ashes"
    const val VOL_2_ID = "vol_tuo_2_crown"

    fun buildProfile(userId: String, displayName: String?): AuthorProfile = AuthorProfile(
        id = userId,
        userId = userId,
        penName = displayName?.takeIf { it.isNotBlank() } ?: "Vaelen Noctis",
        bio = "Author of The Unsung One: Vengeance of the Fallen Hero. Weaving dark fantasy epics of fallen oaths, fractured crowns, and winter steel.",
        avatarPreset = "tuo_author",
        dailyWordGoal = 1500L,
        weeklyWordGoal = 10000L,
        currentStreak = 7L,
        todayWordCount = 840L,
        weeklyWordCount = 6420L,
        lastBackupLabel = "Local Studio Vault Ready"
    )

    fun buildNovels(userId: String): List<Novel> {
        val chaps = buildChapters(userId)
        val totalWords = chaps.sumOf { it.wordCount }
        return listOf(
            Novel(
                id = TUO_NOVEL_ID,
                userId = userId,
                title = "The Unsung One",
                subtitle = "Vengeance of the Fallen Hero",
                description = "Betrayed at the Siege of Dusk and stripped of his name from every royal chronicle, Kaelen Veyr rises from the obsidian depths of Vaelgard to dismantle the gilded empire built upon his sacrifice.",
                genre = "Dark Fantasy",
                status = NovelStatus.DRAFTING.name,
                collectionName = "The Ashen Chronicle",
                coverKey = "tuo_cover",
                tags = listOf("Dark Fantasy", "Vengeance", "Fallen Hero", "Arcane Lore"),
                targetWordCount = 110000L,
                totalWordCount = totalWords,
                chapterCount = chaps.size.toLong(),
                volumeCount = 2L,
                favorite = true,
                archived = false,
                lastEditedEpochMs = System.currentTimeMillis() - 1_800_000L
            )
        )
    }

    fun buildVolumes(userId: String): List<Volume> = listOf(
        Volume(
            id = VOL_1_ID,
            userId = userId,
            novelId = TUO_NOVEL_ID,
            title = "Volume I: Ashes of the Fallen",
            summary = "Kaelen awakens beneath the Sunken Bastion seven winters after the Siege of Dusk and reclaims the fractured Eclipse Blade.",
            orderIndex = 0L,
            archived = false
        ),
        Volume(
            id = VOL_2_ID,
            userId = userId,
            novelId = TUO_NOVEL_ID,
            title = "Volume II: Crown of Hollow Stars",
            summary = "The march across the Frostmarches toward the High Sanctum, where old allies now wear inquisitorial crimson.",
            orderIndex = 1L,
            archived = false
        )
    )

    fun buildChapters(userId: String): List<Chapter> {
        val now = System.currentTimeMillis()
        val pText = """
            # Prologue: Where Banners Burned

            The snow over Vaelgard did not fall white that night; it drifted down gray with the ash of seven thousand oaths.

            Kaelen Veyr knelt beside the shattered threshold of the Crimson Gate, his gauntlets slick with soot and thawing frost. Above him, the royal sapphire standards—banners he had carried through three winters of siege—curled into black lace against the storm-violet sky.

            "You were never meant to survive the breach, Commander," High Inquisitor Malakor said. His voice was calm, almost gentle, carried cleanly over the groaning timber of the bastion.

            > A hero remembered lives forever in stone; a hero erased leaves the throne uncontested.

            Kaelen raised his head. Even through the veil of smoke, he saw the royal seal already melted from the gatehouse keystone. Tomorrow, the chroniclers would ink a cleaner war. They would strike his name from the marble pillars and crown a savior who had never bled in the mud.

            * * *

            Beneath the rubble, something older than the empire stirred—a cold pulse of midnight starlight answering the oath still beating inside Kaelen's ribs.
        """.trimIndent()

        val c1Text = """
            # Chapter I: The Obsidian Oath

            Seven years of silence taste like iron and damp slate.

            When Kaelen opened his eyes inside the Sunken Bastion, the torches along the vaulted colonnade burned with a pale, drowned blue flame. Frost clung to the grooves of his breastplate, yet his scar—the jagged crescent drawn across his collarbone by Malakor's ritual lance—no longer bled. It hummed.

            He stood slowly, testing the balance of boots that had not walked a living road since the autumn of the Iron Eclipse. Beside the altar lay his blade, *Nocturne*, its fuller darkened by dried ash and starlight veins.

            "Three bells have tolled since the third watch," whispered a voice from the gallery.

            Seraphina stepped out from between two cracked basalt pillars, a lantern of muted violet glass swinging from her gloved fingers. Her silver cloak bore no house sigil—only the torn stitch-marks where a royal crest had once been ripped away.

            "You took your time waking, Unsung," she murmured. "The throne thinks you dust. Let us keep them comfortable in that lie until the gates open from within."
        """.trimIndent()

        val c2Text = """
            # Chapter II: Bells of Vaelgard

            At dusk, the harbor district of Vaelgard smelled of wet cedar, brine, and freshly minted copper.

            Merchants hurried beneath iron arcades while crimson-cloaked inquisitors tallied lanterns at every bridgehead. Nobody glanced twice at a hooded sellsword leading a salt-stained pack mule through the fishmongers' alley—least of all the wardens who wore Kaelen's old crest inverted upon their pauldrons.

            * * *

            In the back room of the Blind Mariner tavern, Seraphina unrolled a vellum chart weighted down with tarnished silver coins.

            - Three garrison towers still answer to old Northern captains.
            - The aqueduct beneath the cathedral leads straight to the Vault of Ash.
            - Malakor leaves the High Sanctum only on the night of the Pale Equinox.

            Kaelen traced a gauntleted finger across the ink line marking the old moat. "We do not strike the cathedral for vengeance alone," he said quietly. "Every ledger of the erased lies locked beneath that nave. When the bells ring at midnight, the city will hear the names it was forced to forget."
        """.trimIndent()

        val c3Text = """
            # Chapter III: Lanterns in the Rift

            Beyond the eastern causeway, the Obsidian Rift yawned like an unfinished sentence carved straight into the mountain spine.

            Cold wind swept upward from the chasm, carrying the faint chime of arcane ward-stones. Each step along the narrow basalt ledge demanded absolute stillness; a single loose pebble would alert the sentinel gargoyles perched along the upper buttresses.

            "Hold," Kaelen breathed, raising two fingers.

            Below them, a procession of violet lanterns wound along the lower switchbacks—smugglers carrying unrefined starlight ore toward the rebel foundries. If the Inquisitors caught scent of that caravan before dawn, the northern resistance would lose its only forge before the winter thaw.
        """.trimIndent()

        return listOf(
            Chapter(
                id = "chap_tuo_prologue",
                userId = userId,
                novelId = TUO_NOVEL_ID,
                volumeId = VOL_1_ID,
                title = "Prologue: Where Banners Burned",
                content = pText,
                summary = "The night of the Siege of Dusk: Malakor betrays Kaelen at the Crimson Gate and orders his name erased from history.",
                notes = "Keep sensory contrast sharp: royal blue standards vs crimson embers and cold ash.",
                status = ChapterStatus.FINAL.name,
                orderIndex = 0L,
                wordCount = countWords(pText).toLong(),
                targetWordCount = 1200L,
                lastEditedEpochMs = now - 86_400_000L
            ),
            Chapter(
                id = "chap_tuo_1",
                userId = userId,
                novelId = TUO_NOVEL_ID,
                volumeId = VOL_1_ID,
                title = "Chapter I: The Obsidian Oath",
                content = c1Text,
                summary = "Seven years later, Kaelen awakens beneath the Sunken Bastion and reunites with Seraphina Duskweave.",
                notes = "Introduce Nocturne's resonance without over-explaining the starlight magic system yet.",
                status = ChapterStatus.REVISED.name,
                orderIndex = 1L,
                wordCount = countWords(c1Text).toLong(),
                targetWordCount = 2500L,
                lastEditedEpochMs = now - 3_600_000L
            ),
            Chapter(
                id = "chap_tuo_2",
                userId = userId,
                novelId = TUO_NOVEL_ID,
                volumeId = VOL_1_ID,
                title = "Chapter II: Bells of Vaelgard",
                content = c2Text,
                summary = "Disguised in the lower wards, Kaelen and Seraphina map the subterranean aqueducts beneath the High Sanctum.",
                notes = "Expand tavern dialogue in next revision pass; deepen the sense of occupied city tension.",
                status = ChapterStatus.DRAFT.name,
                orderIndex = 2L,
                wordCount = countWords(c2Text).toLong(),
                targetWordCount = 2800L,
                lastEditedEpochMs = now - 1_800_000L
            ),
            Chapter(
                id = "chap_tuo_3",
                userId = userId,
                novelId = TUO_NOVEL_ID,
                volumeId = VOL_2_ID,
                title = "Chapter III: Lanterns in the Rift",
                content = c3Text,
                summary = "Kaelen intercepts an Inquisitorial ambush above the Obsidian Rift to protect the northern rebel forge caravan.",
                notes = "Outline beat: introduce Vespera's shadow-lantern sigil near the chasm bridge.",
                status = ChapterStatus.OUTLINE.name,
                orderIndex = 3L,
                wordCount = countWords(c3Text).toLong(),
                targetWordCount = 3000L,
                lastEditedEpochMs = now - 7_200_000L
            )
        )
    }

    fun buildCharacters(userId: String): List<CharacterProfile> = listOf(
        CharacterProfile(
            id = "char_kaelen_veyr",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            name = "Kaelen Veyr",
            role = "The Unsung One / Fallen Hero",
            appearance = "Tall, lean warrior with silver-streaked raven hair, weathered midnight cloak, and a crescent ritual scar across his collarbone.",
            personality = "Measured, observant, fiercely protective of the forgotten, haunted by the soldiers who died under his banner.",
            background = "Former Knight-Commander of the Sapphire Vanguard; betrayed at the Crimson Gate and erased from imperial histories.",
            motivations = "Expose the forged chronicles of the Iron Eclipse and restore the names of his fallen vanguard before Malakor ascends.",
            relationships = "Uneasy alliance with Seraphina Duskweave; sworn nemesis of High Inquisitor Malakor.",
            abilities = "Eclipse Resonance — channels dormant starlight through his blade Nocturne to sever arcane wards.",
            characterArc = "Moves from consuming vengeance toward becoming a reluctant protector of the living.",
            importantEvents = "Siege of Dusk betrayal; Awakening in the Sunken Bastion.",
            personalNotes = "Never let Kaelen monologue in anger—his wrath is quiet and deliberate.",
            linkedChapterIds = listOf("chap_tuo_prologue", "chap_tuo_1", "chap_tuo_2", "chap_tuo_3")
        ),
        CharacterProfile(
            id = "char_malakor",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            name = "High Inquisitor Malakor",
            role = "Primary Antagonist",
            appearance = "Immaculate crimson-trimmed obsidian vestments, silver mask with narrow eye-slits, rings of sealed bone.",
            personality = "Aristocratic, relentlessly pragmatic, genuinely believes rewritten history prevents civil war.",
            background = "Once Kaelen's chief tactician and sworn brother-in-arms before signing the Pact of Hollow Stars.",
            motivations = "Maintain imperial unity at any moral cost by purging inconvenient memories and rebel bloodlines.",
            relationships = "Former mentor and betrayer of Kaelen; commands the Crimson Vigil.",
            abilities = "Voice of Edict — blood-ink sigils that bind spoken oaths and erase written memory.",
            characterArc = "Gradually unraveled by his own paranoia as the erased legends resurface.",
            importantEvents = "Sealed the Crimson Gate; Authored the Black Ledger.",
            personalNotes = "Give him courteous, almost paternal phrasing when threatening enemies.",
            linkedChapterIds = listOf("chap_tuo_prologue", "chap_tuo_2")
        ),
        CharacterProfile(
            id = "char_seraphina",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            name = "Seraphina Duskweave",
            role = "Deuteragonist / Spymaster",
            appearance = "Slate-silver travelling cloak, violet-glass storm lantern, ink-stained gloves hiding silver daggers.",
            personality = "Quick-witted, sardonic, fiercely loyal beneath layers of calculated misdirection.",
            background = "Disgraced royal archivist who smuggled half of the true siege chronicles out of the capital before the purge.",
            motivations = "Reclaim the Vault of Ash archives and rescue her younger brother from the Inquisitorial spire.",
            relationships = "Kaelen's strategic lifeline in Vaelgard.",
            abilities = "Cipher-weaving, subterranean navigation, alchemy of muted violet smoke.",
            characterArc = "Learns to trust someone beyond transactional survival.",
            importantEvents = "Found Kaelen beneath the Sunken Bastion.",
            personalNotes = "Speaks in brisk, tactical shorthand during crises.",
            linkedChapterIds = listOf("chap_tuo_1", "chap_tuo_2")
        ),
        CharacterProfile(
            id = "char_vespera",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            name = "Vespera of the Hollow",
            role = "Enigmatic Rift-Warden",
            appearance = "Draped in tattered royal-blue silk woven with pale silver thread; carries an unlit censer.",
            personality = "Cryptic, patient, darkly amused by mortal crowns.",
            background = "Keeper of the forgotten cairns beneath the Obsidian Rift since before the founding of Vaelgard.",
            motivations = "Keep the dormant starlight veins from shattering under the empire's reckless mining.",
            relationships = "Bound by ancient truce to whoever bears Nocturne.",
            abilities = "Rift-walking and echo-reading from ruined stone.",
            characterArc = "Shifts from detached observer to decisive catalyst in Volume II.",
            importantEvents = "Guards the Rift crossing in Chapter III.",
            personalNotes = "Keep her origins ambiguous until Volume II climax.",
            linkedChapterIds = listOf("chap_tuo_3")
        )
    )

    fun buildWorldEntries(userId: String): List<WorldEntry> = listOf(
        WorldEntry(
            id = "world_vaelgard",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.KINGDOMS.name,
            title = "Citadel-City of Vaelgard",
            summary = "Tiered obsidian metropolis perched above the northern sea cliffs and starlight aqueducts.",
            details = "Divided into the Harbor Wards, the Iron Arcades, and the High Sanctum. Since the Siege of Dusk, crimson inquisitorial banners hang where the sapphire vanguard standards once flew.",
            linkedEntityRefs = listOf("chap_tuo_prologue", "chap_tuo_2", "char_malakor")
        ),
        WorldEntry(
            id = "world_starlight",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.MAGIC_SYSTEMS.name,
            title = "Eclipse & Starlight Resonance",
            summary = "Memory-bound arcane craft powered by mined midnight starlight and sworn oaths.",
            details = "Unlike common flame sorcery, Starlight Resonance draws strength from preserved memory and spoken truth. When an oath is broken, the metal dims and turns brittle; when kept across ruin, it awakens azure luminescence.",
            linkedEntityRefs = listOf("char_kaelen_veyr", "chap_tuo_1")
        ),
        WorldEntry(
            id = "world_nocturne",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.ARTIFACTS.name,
            title = "Nocturne, the Eclipse Blade",
            summary = "Dark-forged longsword veined with starlight silver that answers only to Kaelen's oath.",
            details = "Forged before the First Crown from meteoric iron pulled out of the Obsidian Rift. Capable of slicing through blood-ink ward sigils.",
            linkedEntityRefs = listOf("char_kaelen_veyr", "chap_tuo_1")
        ),
        WorldEntry(
            id = "world_crimson_vigil",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.FACTIONS.name,
            title = "The Crimson Vigil",
            summary = "Malakor's elite inquisitorial order tasked with censoring history and hunting vanguard remnants.",
            details = "Recognizable by inverted sapphire crests stitched in crimson thread. They control every archive, bridge toll, and printing press in Vaelgard.",
            linkedEntityRefs = listOf("char_malakor", "chap_tuo_2")
        ),
        WorldEntry(
            id = "world_sunken_bastion",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.LOCATIONS.name,
            title = "The Sunken Bastion",
            summary = "Flooded subterranean fortress beneath Vaelgard's old harbor cliffs.",
            details = "Accessible only at low tide or through collapsed cellar grates in the Blind Mariner quarter. Serves as Kaelen's sanctuary in Volume I.",
            linkedEntityRefs = listOf("chap_tuo_1", "char_seraphina")
        ),
        WorldEntry(
            id = "world_siege_of_dusk",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            category = WorldCategory.HISTORY.name,
            title = "The Siege of Dusk (Iron Eclipse)",
            summary = "The decisive battle seven years ago where Kaelen's vanguard held the wall and was betrayed from within.",
            details = "Imperial edicts claim the vanguard perished in a reckless mutiny. Only Seraphina's hidden ledgers preserve the truth.",
            linkedEntityRefs = listOf("chap_tuo_prologue", "char_kaelen_veyr", "char_malakor")
        )
    )

    fun buildStoryPlans(userId: String): List<StoryPlanItem> = listOf(
        StoryPlanItem(
            id = "plan_tuo_1",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            kind = StoryPlanKind.TIMELINE_EVENT.name,
            title = "Betrayal at the Crimson Gate",
            description = "Malakor seals the outer gate during the Siege of Dusk; Kaelen falls beneath the ruined keystone.",
            chronologyOrder = 1L,
            eraOrTimestamp = "Year 412 · Night of the Iron Eclipse",
            statusLabel = "Canon",
            linkedChapterId = "chap_tuo_prologue"
        ),
        StoryPlanItem(
            id = "plan_tuo_2",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            kind = StoryPlanKind.TIMELINE_EVENT.name,
            title = "Awakening in the Sunken Bastion",
            description = "Seven winters later, Nocturne's resonance rouses Kaelen as Seraphina arrives with word of the Equinox purge.",
            chronologyOrder = 2L,
            eraOrTimestamp = "Year 419 · Third Frost",
            statusLabel = "Canon",
            linkedChapterId = "chap_tuo_1"
        ),
        StoryPlanItem(
            id = "plan_tuo_3",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            kind = StoryPlanKind.OUTLINE.name,
            title = "Act I: Shadows Beneath the Harbor",
            description = "Re-establish Kaelen's survival quietly, gather three surviving vanguard captains, and map the cathedral aqueducts.",
            chronologyOrder = 3L,
            eraOrTimestamp = "Volume I · Chapters 1–6",
            statusLabel = "In Progress",
            linkedChapterId = "chap_tuo_2"
        ),
        StoryPlanItem(
            id = "plan_tuo_4",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            kind = StoryPlanKind.SCENE_CARD.name,
            title = "Ambush Over the Obsidian Rift",
            description = "Goal: Protect the starlight ore caravan. Conflict: Sentinel gargoyles + inquisitor scouts. Outcome: Vespera intervenes.",
            chronologyOrder = 4L,
            eraOrTimestamp = "Volume II · Opening Scene",
            statusLabel = "Outlined",
            linkedChapterId = "chap_tuo_3"
        ),
        StoryPlanItem(
            id = "plan_tuo_5",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            kind = StoryPlanKind.SUBPLOT.name,
            title = "The Forged Ledgers of the Vault of Ash",
            description = "Seraphina seeks the original parchment census to prove her brother's innocence and expose Malakor's rewrite.",
            chronologyOrder = 5L,
            eraOrTimestamp = "Volumes I–II",
            statusLabel = "Active Thread",
            linkedChapterId = "chap_tuo_2"
        )
    )

    fun buildQuickNotes(userId: String): List<QuickNote> = listOf(
        QuickNote(
            id = "note_tuo_1",
            userId = userId,
            title = "Motif: Inverted Vanguard Crest",
            body = "Every time an Inquisitor enters a scene, show the sapphire crest stitched upside down in crimson—visual reminder of stolen honor.",
            inbox = false,
            linkedNovelId = TUO_NOVEL_ID,
            linkedChapterId = "chap_tuo_2",
            linkedTargetLabel = "The Unsung One · Ch. II"
        ),
        QuickNote(
            id = "note_tuo_2",
            userId = userId,
            title = "Dialogue rhythm for Malakor",
            body = "Let Malakor never raise his voice. His cruelty should sound like a patient archivist correcting a typo.",
            inbox = false,
            linkedNovelId = TUO_NOVEL_ID,
            linkedChapterId = "chap_tuo_prologue",
            linkedTargetLabel = "High Inquisitor Malakor"
        ),
        QuickNote(
            id = "note_inbox_1",
            userId = userId,
            title = "Idea: Winter sea-fog ambush scene",
            body = "What if the harbor bells ring out of tune because salt ice froze the clappers? Could signal the smugglers' crossing.",
            inbox = true,
            linkedNovelId = "",
            linkedChapterId = "",
            linkedTargetLabel = "Inbox · Unsorted"
        )
    )

    fun buildActivities(userId: String): List<WritingActivity> = listOf(
        WritingActivity(
            id = "act_tuo_1",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            chapterId = "chap_tuo_2",
            title = "Chapter II: Bells of Vaelgard",
            actionType = "EDITED",
            wordsWritten = 420L,
            durationMinutes = 25L
        ),
        WritingActivity(
            id = "act_tuo_2",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            chapterId = "chap_tuo_1",
            title = "Chapter I: The Obsidian Oath",
            actionType = "SESSION",
            wordsWritten = 420L,
            durationMinutes = 30L
        ),
        WritingActivity(
            id = "act_tuo_3",
            userId = userId,
            novelId = TUO_NOVEL_ID,
            chapterId = "chap_tuo_prologue",
            title = "Prologue: Where Banners Burned",
            actionType = "CREATED",
            wordsWritten = 240L,
            durationMinutes = 15L
        )
    )
}
