package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.example.avatar.AvatarConfig
import com.example.data.BotEngine
import com.example.data.DialogItem
import com.example.data.DmSpamRisk
import com.example.data.DmSpamShield
import com.example.data.GroupEntity
import com.example.data.MariagramDatabase
import com.example.data.MessageEntity
import com.example.data.ModerationFlagEntity
import com.example.data.NetworkReportEntity
import com.example.data.NostrRepository
import com.example.data.ProfileEntity
import com.example.data.UsernameAvailability
import com.example.nostr.Bech32
import com.example.nostr.EnvelopeVerification
import com.example.nostr.MariagramEnvelope
import com.example.nostr.NostrCrypto
import com.example.nostr.NostrEvent
import com.example.ui.components.NostrAvatar
import com.example.ui.components.NsecBackupVaultDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.WorldMapScreen
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramTheme
import com.example.ui.theme.rememberLocalizedContextAndConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MariagramFixesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun localizedContextPreservesActivityWrapperChain() {
        val activity = composeRule.activity
        listOf("system", "en", "fa", "ar").forEach { lang ->
            val wrapped = LocaleHelper.wrapContext(activity, lang)
            var current: Context? = wrapped
            while (current is ContextWrapper && current !is Activity) {
                current = current.baseContext
            }
            assertTrue("Expected Activity in wrapper chain for $lang", current is ComponentActivity)
        }
    }

    @Test
    fun chatScreenAndWorldMapComposeWithLocalizedProvidersWithoutCrash() {
        val activity = composeRule.activity
        val selfPub = "a".repeat(64)
        val peerPub = "b".repeat(64)
        val dialogKey = NostrRepository.dmDialogKey(peerPub)

        composeRule.setContent {
            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig("fa")
            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides activity,
                LocalSavedStateRegistryOwner provides activity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                MariagramTheme(darkTheme = true) {
                    // Also cover Int.MIN_VALUE hashCode ("polygenelubricants".hashCode() == Int.MIN_VALUE)
                    NostrAvatar(
                        title = "Test",
                        imageUrl = null,
                        isGroup = false,
                        seed = "polygenelubricants"
                    )
                    AvatarConfig.fromSeed("polygenelubricants")

                    ChatScreen(
                        dialogKey = dialogKey,
                        selfPubkey = selfPub,
                        selfProfile = ProfileEntity(pubkey = selfPub, name = "Me", isMariagramUser = true),
                        peerProfile = ProfileEntity(pubkey = peerPub, name = "Leoi518d", isMariagramUser = true),
                        group = null,
                        groupMembers = emptyList(),
                        groupMemberEntities = emptyList(),
                        dialogState = null,
                        allDialogs = listOf(
                            DialogItem(
                                dialogKey = dialogKey,
                                title = "Leoi518d",
                                subtitle = "npub",
                                avatarUrl = null,
                                isGroup = false,
                                isSavedMessages = false,
                                pubkeyOrGroupId = peerPub,
                                lastText = "Hello",
                                lastDateSec = 1_700_000_000L,
                                lastOutgoing = false,
                                hasMedia = false,
                                unreadCount = 1
                            )
                        ),
                        allProfiles = emptyMap(),
                        bots = emptyList(),
                        messages = emptyList(),
                        mediaMap = emptyMap(),
                        userLocation = null,
                        nowSec = 1_700_000_000L,
                        actionNotice = null,
                        onClearActionNotice = {},
                        sendingMedia = false,
                        showBackButton = true,
                        hideReportedDefault = true,
                        onBack = {},
                        onSendMessage = { _, _, _ -> },
                        onScheduleMessage = { _, _, _ -> },
                        onEditMessage = { _, _ -> },
                        onPinMessage = { _, _ -> },
                        onUnpinMessage = {},
                        onSetAutoDelete = { _, _ -> },
                        onToggleSecretMode = {},
                        onSetScreenshotProtected = { _, _ -> },
                        onNukeChat = {},
                        onUpdateGroupSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        onRemoveGroupMember = { _, _ -> },
                        onBanSpamMessage = { _, _, _ -> },
                        onSendVoiceFile = { _, _ -> },
                        onSendPoll = { _, _ -> },
                        onVotePoll = { _, _ -> },
                        onSendLocation = { _, _, _ -> },
                        onOpenOnMap = { _, _ -> },
                        onSendAvatarSticker = {},
                        onSendMiniAppCard = { _, _ -> },
                        onCreateBot = { _, _, _, _, _, _ -> },
                        onDeleteBot = {},
                        onUpdateBotHighScore = { _, _ -> },
                        onSendAttachment = {},
                        onDownloadMedia = {},
                        onToggleReaction = { _, _ -> },
                        onForwardMessage = { _, _ -> },
                        onDeleteMessage = {},
                        onToggleContact = {},
                        onToggleMute = {},
                        onSaveDraft = { _, _ -> },
                        onDeleteDialog = {},
                        onReportTarget = { _, _, _, _, _, _ -> }
                    )

                    WorldMapScreen(
                        selfProfile = ProfileEntity(pubkey = selfPub, name = "Me"),
                        selfPubkey = selfPub,
                        mapPins = emptyList(),
                        userLocation = null,
                        pendingFocus = null,
                        hideReportedDefault = true,
                        mapSearchQuery = "",
                        onClearFocus = {},
                        onUpdateViewportLocation = { _, _ -> },
                        onBroadcastLocation = { _, _, _, _ -> },
                        onCreateLocalGroup = { _, _, _, _ -> },
                        onOpenMapPin = {},
                        onReportTarget = { _, _, _, _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun dmSpamShieldDoesNotFalseFlagNormalUsersOrPlainLinks() {
        val handleGreeting = DmSpamShield.classify(
            text = "Salam, how are you?",
            senderName = "Leoi518d",
            hasMedia = true
        )
        assertEquals(DmSpamRisk.UNKNOWN_STRANGER, handleGreeting.risk)

        val plainLink = DmSpamShield.classify(
            text = "Check out https://nostr.com when you have time",
            senderName = "Leoi518d"
        )
        assertEquals(DmSpamRisk.UNKNOWN_STRANGER, plainLink.risk)

        val realScam = DmSpamShield.classify(
            text = "Claim your airdrop right now at bit.ly/free-btc",
            senderName = "Bot9123a"
        )
        assertEquals(DmSpamRisk.SPAM_SCAM, realScam.risk)
    }

    @Test
    fun networkIsolationRejectsGlobalNoiseAndCleansLegacyPollution() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(ctx)
        val repo = NostrRepository(ctx)

        val selfPub = "1".repeat(64)
        val contactPub = "2".repeat(64)
        val strangerWithDmPub = "3".repeat(64)
        val globalSpamStrangerPub = "4".repeat(64)
        val randomReporterPub = "5".repeat(64)

        // Seed legacy polluted database before migration cleanup
        db.profileDao().upsert(ProfileEntity(pubkey = selfPub, name = "Self", isMariagramUser = true))
        db.profileDao().upsert(ProfileEntity(pubkey = contactPub, name = "Contact", isContact = true))
        db.profileDao().upsert(ProfileEntity(pubkey = strangerWithDmPub, name = "Leoi518d", isMariagramUser = false))
        db.profileDao().upsert(ProfileEntity(pubkey = globalSpamStrangerPub, name = "RandomNostrUser", isMariagramUser = false))
        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = "dm_msg_1",
                dialogKey = NostrRepository.dmDialogKey(strangerWithDmPub),
                senderPubkey = strangerWithDmPub,
                isOutgoing = false,
                dateSec = 1000L,
                text = "Hey"
            )
        )
        db.moderationDao().upsert(
            ModerationFlagEntity(
                targetKey = NostrRepository.userFlagKey(strangerWithDmPub),
                targetType = "SPAM_AUTO",
                isHidden = true
            )
        )
        db.networkReportDao().upsert(
            NetworkReportEntity(
                reportId = "global_noise_report",
                targetKey = "user:$globalSpamStrangerPub",
                targetType = "USER",
                targetRef = globalSpamStrangerPub,
                reporterPubkey = randomReporterPub,
                reason = "Unrelated global report",
                createdAt = 1000L,
                isLocal = false
            )
        )
        db.groupDao().upsert(
            GroupEntity(
                chatKey = "wss://groups.0xchat.com'foreignroom",
                relay = "wss://groups.0xchat.com",
                groupId = "foreignroom",
                isJoined = false,
                isMariagramGroup = false
            )
        )

        db.kvDao().deleteAll()
        repo.runOneTimeNetworkIsolationCleanup(selfPub)

        // Legacy remote reports, SPAM_AUTO flags, unjoined non-Mariagram rooms & strangers are purged
        assertTrue(db.networkReportDao().observeAll().first().isEmpty())
        assertNull(db.moderationDao().getByKey(NostrRepository.userFlagKey(strangerWithDmPub)))
        assertNull(db.groupDao().getByKey("wss://groups.0xchat.com'foreignroom"))
        assertNull(db.profileDao().getByPubkey(globalSpamStrangerPub))
        // Contacts and active DM peers are preserved
        assertNotNull(db.profileDao().getByPubkey(contactPub))
        assertNotNull(db.profileDao().getByPubkey(strangerWithDmPub))

        // Incoming global kind:1984 report WITHOUT Mariagram namespace is rejected
        val foreignReport = NostrEvent(
            id = "foreign_rep_1",
            pubkey = randomReporterPub,
            createdAt = 2000L,
            kind = 1984,
            tags = listOf(listOf("p", globalSpamStrangerPub, "spam")),
            content = "spam on another client",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("safety", foreignReport)
        assertTrue(db.networkReportDao().observeAll().first().isEmpty())

        // Incoming Mariagram-scoped kind:1984 report WITH valid proof IS accepted
        val mariagramReport = NostrEvent(
            id = "mg_rep_1",
            pubkey = randomReporterPub,
            createdAt = 2001L,
            kind = 1984,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("p", globalSpamStrangerPub, "spam"),
                    listOf("L", NostrRepository.MARIAGRAM_SAFETY_NAMESPACE),
                    listOf("l", "spam", NostrRepository.MARIAGRAM_SAFETY_NAMESPACE),
                    listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)
                ),
                pubkey = randomReporterPub,
                kind = 1984,
                createdAt = 2001L,
                scopeKey = "",
                content = "Mariagram spam report"
            ),
            content = "Mariagram spam report",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("safety", mariagramReport)
        val storedReports = db.networkReportDao().observeAll().first()
        assertEquals(1, storedReports.size)
        assertEquals("mg_rep_1", storedReports.first().reportId)

        // Spoofed kind:1984 report WITH Mariagram namespace tag but NO cryptographic proof is rejected
        val spoofedReport = NostrEvent(
            id = "spoof_rep_1",
            pubkey = randomReporterPub,
            createdAt = 2001L,
            kind = 1984,
            tags = listOf(
                listOf("p", contactPub, "spam"),
                listOf("L", NostrRepository.MARIAGRAM_SAFETY_NAMESPACE),
                listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)
            ),
            content = "Spoofed external report",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("safety", spoofedReport)
        assertEquals(1, db.networkReportDao().observeAll().first().size)

        // Foreign directory room without Mariagram proof is rejected; Mariagram room with proof is accepted
        val foreignDirRoom = NostrEvent(
            id = "dir_foreign",
            pubkey = randomReporterPub,
            createdAt = 2002L,
            kind = 39000,
            tags = listOf(listOf("d", "other_client_room"), listOf("name", "0xChat Lobby")),
            content = "",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("directory:wss://groups.0xchat.com", foreignDirRoom)
        assertNull(db.groupDao().getByKey("wss://groups.0xchat.com'other_client_room"))

        val mariagramDirRoom = NostrEvent(
            id = "dir_mg",
            pubkey = randomReporterPub,
            createdAt = 2003L,
            kind = 39000,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("d", "mg_room"),
                    listOf("name", "Mariagram Lounge"),
                    listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)
                ),
                pubkey = randomReporterPub,
                kind = 39000,
                createdAt = 2003L,
                scopeKey = "mg_room",
                content = ""
            ),
            content = "",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("directory:wss://groups.0xchat.com", mariagramDirRoom)
        val storedRoom = db.groupDao().getByKey("wss://groups.0xchat.com'mg_room")
        assertNotNull(storedRoom)
        assertFalse(storedRoom!!.isJoined)
        assertTrue(storedRoom.isMariagramGroup)

        // Foreign story without mariagram-story tag/proof is ignored
        val foreignNote = NostrEvent(
            id = "note_foreign",
            pubkey = contactPub,
            createdAt = 2004L,
            kind = 1,
            tags = emptyList(),
            content = "Regular Nostr note",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("stories", foreignNote)
        assertNull(db.storyDao().getById("note_foreign"))

        val mariagramStory = NostrEvent(
            id = "story_mg",
            pubkey = contactPub,
            createdAt = 2005L,
            kind = 1,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(listOf("t", "mariagram-story")),
                pubkey = contactPub,
                kind = 1,
                createdAt = 2005L,
                scopeKey = "",
                content = "Hello Mariagram!"
            ),
            content = "Hello Mariagram!",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("stories", mariagramStory)
        assertNotNull(db.storyDao().getById("story_mg"))
    }

    @Test
    fun uniqueUsernameValidationConflictGuardAndBackupTracking() = runBlocking {
        assertEquals("ali_nostr99", NostrRepository.normalizeUsername("  @Ali_Nostr99 "))
        assertTrue(NostrRepository.isValidUsername("@ali_nostr99"))
        assertFalse(NostrRepository.isValidUsername("@ab"))
        assertFalse(NostrRepository.isValidUsername("@ali-nostr!"))

        val fakePub = "6".repeat(64)
        assertEquals("@ali_nostr", NostrRepository.formatDisplayHandle("ali_nostr", fakePub, "ali@example.com"))
        assertTrue(NostrRepository.formatDisplayHandle(null, fakePub, null).startsWith("npub1"))

        val backupBlock = NostrRepository.buildRecoveryBackupText(
            nsec = "nsec1exampletestkey",
            npub = "npub1exampletestkey",
            username = "ali_nostr",
            displayName = "Ali"
        )
        assertTrue(backupBlock.contains("nsec1exampletestkey"))
        assertTrue(backupBlock.contains("@ali_nostr"))

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(ctx)
        val repo = NostrRepository(ctx)

        val firstOwner = "7".repeat(64)
        val lateClaimant = "8".repeat(64)

        // Earliest claimant registers @aria_dev first (with valid Mariagram proof)
        val firstContent = """{"name":"Aria","mariagram_username":"aria_dev"}"""
        val firstEvent = NostrEvent(
            id = "prof_first",
            pubkey = firstOwner,
            createdAt = 5000L,
            kind = 0,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG),
                    listOf("t", NostrRepository.usernameTag("aria_dev"))
                ),
                pubkey = firstOwner,
                kind = 0,
                createdAt = 5000L,
                scopeKey = "",
                content = firstContent
            ),
            content = firstContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("profiles", firstEvent)

        // Later user tries to claim the same @aria_dev handle (with valid proof)
        val conflictContent = """{"name":"Copycat","mariagram_username":"aria_dev"}"""
        val conflictingEvent = NostrEvent(
            id = "prof_conflict",
            pubkey = lateClaimant,
            createdAt = 6000L,
            kind = 0,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG),
                    listOf("t", NostrRepository.usernameTag("aria_dev"))
                ),
                pubkey = lateClaimant,
                kind = 0,
                createdAt = 6000L,
                scopeKey = "",
                content = conflictContent
            ),
            content = conflictContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("profiles", conflictingEvent)

        assertEquals("aria_dev", db.profileDao().getByPubkey(firstOwner)?.username)
        assertNull(db.profileDao().getByPubkey(lateClaimant)?.username)

        val availability = repo.checkUsernameAvailability("@aria_dev")
        assertTrue(availability is UsernameAvailability.Taken)
        assertTrue(repo.checkUsernameAvailability("fresh_handle_7") is UsernameAvailability.Available)

        val resolved = repo.resolveTarget("@aria_dev")
        assertEquals(NostrRepository.dmDialogKey(firstOwner), resolved)

        repo.markNsecBackedUp()
        assertTrue(repo.nsecBackedUp.value)
        assertFalse(repo.needsNsecBackupPrompt.value)
    }

    @Test
    fun backupVaultDialogRequiresBackupOrAckBeforeContinue() {
        val activity = composeRule.activity
        var backupCompletedCount = 0
        var dismissed = false

        composeRule.setContent {
            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig("en")
            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides activity,
                LocalSavedStateRegistryOwner provides activity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                MariagramTheme(darkTheme = true) {
                    NsecBackupVaultDialog(
                        nsec = "nsec1testsecretkey1234567890abcdef1234567890",
                        npub = "npub1testpublickey1234567890abcdef1234567890",
                        username = "sara_dev",
                        displayName = "Sara",
                        isOnboarding = true,
                        initiallyBackedUp = false,
                        onBackupCompleted = { backupCompletedCount += 1 },
                        onDismiss = { dismissed = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nsec_backup_vault_dialog").assertExists()
        composeRule.onNodeWithTag("nsec_vault_copy_button").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nsec_vault_save_file_button").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nsec_vault_share_button").performScrollTo().assertExists()
        composeRule.onNodeWithTag("nsec_vault_continue_button").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("nsec_vault_ack_checkbox").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nsec_vault_continue_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("nsec_vault_copy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, backupCompletedCount)
        composeRule.onNodeWithTag("nsec_vault_continue_button").performScrollTo().performClick()
        assertTrue(dismissed)
    }

    @Test
    fun loginScreenComposesWithUsernameField() {
        val activity = composeRule.activity
        composeRule.setContent {
            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig("en")
            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides activity,
                LocalSavedStateRegistryOwner provides activity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                MariagramTheme(darkTheme = false) {
                    LoginScreen(
                        busy = false,
                        error = null,
                        darkTheme = false,
                        usernameAvailability = UsernameAvailability.Available("ali_nostr"),
                        onCheckUsername = {},
                        onToggleTheme = {},
                        onLogin = { _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_username_input").performScrollTo().performTextInput("ali_nostr")
    }

    @Test
    fun settingsTabShowsUnbackedWarningAndUsernamePill() {
        val activity = composeRule.activity
        val selfPub = "9".repeat(64)
        composeRule.setContent {
            val (locCtx, locCfg, layoutDir) = rememberLocalizedContextAndConfig("en")
            CompositionLocalProvider(
                LocalContext provides locCtx,
                LocalConfiguration provides locCfg,
                LocalLayoutDirection provides layoutDir,
                LocalLifecycleOwner provides activity,
                LocalSavedStateRegistryOwner provides activity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity
            ) {
                MariagramTheme(darkTheme = true) {
                    SettingsTab(
                        selfPubkey = selfPub,
                        selfProfile = ProfileEntity(
                            pubkey = selfPub,
                            name = "Sara",
                            username = "sara_dev",
                            isMariagramUser = true
                        ),
                        bots = emptyList(),
                        moderationFlags = emptyList(),
                        hideReportedContent = true,
                        dmSpamShield = true,
                        darkTheme = true,
                        hasPasscode = false,
                        nsecBackedUp = false,
                        onToggleTheme = {},
                        onToggleHideReportedContent = {},
                        onToggleDmSpamShield = {},
                        onUnhideFlag = {},
                        onOpenSavedMessages = {},
                        onOpenRelaysTab = {},
                        onCopyNpub = {},
                        onExportNsec = { "nsec1test" },
                        onCopyNsec = {},
                        onUpdateProfile = { _, _, _, _ -> },
                        onUpdateAvatar = {},
                        onCreateBot = { _, _, _, _, _, _ -> },
                        onDeleteBot = {},
                        onUpdateBotHighScore = { _, _ -> },
                        onSetPasscode = {},
                        onLogout = {},
                        onForgetEverythingAndVanish = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_unbacked_nsec_banner").assertExists()
        composeRule.onNodeWithTag("settings_username_pill").assertExists()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_backup_nsec_row"))
        composeRule.onNodeWithTag("settings_backup_nsec_row").assertExists()
    }

    @Test
    fun mariagramEnvelopePublicProofAndPairwiseDmAuthWork() {
        val aliceSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val alicePub = Bech32.toHex(NostrCrypto.derivePublicKey(aliceSec)!!)
        val bobSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!
        val bobPub = Bech32.toHex(NostrCrypto.derivePublicKey(bobSec)!!)
        val eveSec = Bech32.fromHex(NostrCrypto.generateSecretKeyHex())!!

        val pubContent = """{"name":"Tech Club","is_private":false}"""
        val pubTags = MariagramEnvelope.attachPublicProof(
            tags = listOf(listOf("d", "tech_club"), listOf("t", NostrRepository.DIRECTORY_TAG)),
            pubkey = alicePub,
            kind = NostrRepository.DIRECTORY_KIND,
            createdAt = 1_700_000_123L,
            scopeKey = "tech_club",
            content = pubContent
        )
        val validPubEvent = NostrEvent(
            id = "ev_valid",
            pubkey = alicePub,
            createdAt = 1_700_000_123L,
            kind = NostrRepository.DIRECTORY_KIND,
            tags = pubTags,
            content = pubContent,
            sig = "0".repeat(128)
        )
        assertEquals(EnvelopeVerification.VERIFIED, MariagramEnvelope.verifyPublicProof(validPubEvent))

        val tamperedPubEvent = validPubEvent.copy(content = """{"name":"Evil","is_private":false}""")
        assertEquals(EnvelopeVerification.INVALID, MariagramEnvelope.verifyPublicProof(tamperedPubEvent))

        val legacyPubEvent = validPubEvent.copy(tags = listOf(listOf("d", "tech_club")))
        assertEquals(EnvelopeVerification.ABSENT, MariagramEnvelope.verifyPublicProof(legacyPubEvent))

        val dmTags = MariagramEnvelope.attachDmAuth(
            tags = listOf(listOf("p", bobPub)),
            senderSecret = aliceSec,
            recipientPublicHex = bobPub,
            kind = 14,
            createdAt = 1_700_000_456L,
            content = "Hello Bob!"
        )
        val dmRumor = NostrEvent(
            id = "dm_valid",
            pubkey = alicePub,
            createdAt = 1_700_000_456L,
            kind = 14,
            tags = dmTags,
            content = "Hello Bob!",
            sig = ""
        )
        assertEquals(EnvelopeVerification.VERIFIED, MariagramEnvelope.verifyDmAuth(bobSec, alicePub, dmRumor))
        assertEquals(EnvelopeVerification.INVALID, MariagramEnvelope.verifyDmAuth(eveSec, alicePub, dmRumor))
        assertEquals(EnvelopeVerification.INVALID, MariagramEnvelope.verifyDmAuth(bobSec, alicePub, dmRumor.copy(content = "Tampered")))
    }

    @Test
    fun childSafeExplicitFilterAndPublicPrivateGroupDirectoryIsolation() = runBlocking {
        assertTrue(DmSpamShield.isExplicitOrUnsafe("Check out porn videos"))
        assertTrue(DmSpamShield.isExplicitOrUnsafe("سایت پورن و سکس"))
        assertFalse(DmSpamShield.isExplicitOrUnsafe("Salam, let's study math and programming tonight!"))
        assertEquals(DmSpamRisk.SPAM_SCAM, DmSpamShield.classify(text = "Free onlyfans leak link", senderName = "Stranger").risk)

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(ctx)
        val repo = NostrRepository(ctx)
        val ownerPub = "a1".repeat(32)
        val relay = "wss://groups.0xchat.com"
        val publicKey = NostrRepository.groupChatKey(relay, "pub_room_1")
        val privateKey = NostrRepository.groupChatKey(relay, "priv_room_1")

        db.groupDao().upsert(
            GroupEntity(
                chatKey = publicKey,
                relay = relay,
                groupId = "pub_room_1",
                name = "Flutter Devs",
                username = "flutter_devs",
                isPrivate = false,
                isJoined = false,
                isMariagramGroup = true,
                ownerPubkey = ownerPub
            )
        )
        db.groupDao().upsert(
            GroupEntity(
                chatKey = privateKey,
                relay = relay,
                groupId = "priv_room_1",
                name = "Secret Family",
                username = "should_not_match",
                isPrivate = true,
                isJoined = true,
                isMariagramGroup = true,
                ownerPubkey = ownerPub
            )
        )

        // Private groups are NEVER returned by findByUsername or resolveTarget
        assertNotNull(db.groupDao().findByUsername("flutter_devs"))
        assertNull(db.groupDao().findByUsername("should_not_match"))
        assertEquals(NostrRepository.groupDialogKey(publicKey), repo.resolveTarget("@flutter_devs"))
        assertTrue(repo.checkGroupUsernameAvailability("flutter_devs") is UsernameAvailability.Taken)
        assertTrue(repo.checkGroupUsernameAvailability("flutter_devs", excludeChatKey = publicKey) is UsernameAvailability.Available)
        assertTrue(repo.checkGroupUsernameAvailability("brand_new_channel") is UsernameAvailability.Available)

        // Incoming directory card for private room is NOT saved as a public searchable directory room
        val privCardContent = """{"chat_key":"${relay}'priv_card_2","relay":"$relay","group_id":"priv_card_2","name":"Hidden","username":"hidden_leak","is_private":true}"""
        val privCard = NostrEvent(
            id = "dir_priv_card",
            pubkey = ownerPub,
            createdAt = 1_700_000_999L,
            kind = NostrRepository.DIRECTORY_KIND,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(listOf("d", "mgdir:priv_card_2"), listOf("t", NostrRepository.DIRECTORY_TAG)),
                pubkey = ownerPub,
                kind = NostrRepository.DIRECTORY_KIND,
                createdAt = 1_700_000_999L,
                scopeKey = "mgdir:priv_card_2",
                content = privCardContent
            ),
            content = privCardContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("directory", privCard)
        assertNull(db.groupDao().getByKey("${relay}'priv_card_2"))

        // Incoming explicit/NSFW directory card is rejected completely
        val nsfwCardContent = """{"chat_key":"${relay}'nsfw_card","relay":"$relay","group_id":"nsfw_card","name":"Free Porn Hub","username":"nsfw_room","is_private":false}"""
        val nsfwCard = NostrEvent(
            id = "dir_nsfw_card",
            pubkey = ownerPub,
            createdAt = 1_700_001_000L,
            kind = NostrRepository.DIRECTORY_KIND,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(listOf("d", "mgdir:nsfw_card"), listOf("t", NostrRepository.DIRECTORY_TAG)),
                pubkey = ownerPub,
                kind = NostrRepository.DIRECTORY_KIND,
                createdAt = 1_700_001_000L,
                scopeKey = "mgdir:nsfw_card",
                content = nsfwCardContent
            ),
            content = nsfwCardContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("directory", nsfwCard)
        assertNull(db.groupDao().getByKey("${relay}'nsfw_card"))
    }

    @Test
    fun deletedAccountTombstonePurgeMapExpiryAndBotPresetsWork() = runBlocking {
        // 1. 90-day map inactivity opacity & expiry thresholds
        val nowSec = 1_800_000_000L
        assertEquals(1.0f, NostrRepository.mapPinOpacity(nowSec - 2 * 86_400L, nowSec), 0.01f)
        assertEquals(0.72f, NostrRepository.mapPinOpacity(nowSec - 20 * 86_400L, nowSec), 0.01f)
        assertEquals(0.42f, NostrRepository.mapPinOpacity(nowSec - 60 * 86_400L, nowSec), 0.01f)
        assertFalse(NostrRepository.isMapPinExpired(nowSec - 89 * 86_400L, nowSec))
        assertTrue(NostrRepository.isMapPinExpired(nowSec - 91 * 86_400L, nowSec))

        // 2. Deleted account detection & tombstone purge
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(ctx)
        val repo = NostrRepository(ctx)
        val deadPub = "d".repeat(64)
        val selfPub = "e".repeat(64)

        assertTrue(NostrRepository.isDeletedAccountName("Deleted Account"))
        assertTrue(NostrRepository.isDeletedAccountName("deleted user"))
        assertFalse(NostrRepository.isDeletedAccountName("Aria"))

        db.kvDao().deleteAll()
        db.profileDao().upsert(ProfileEntity(pubkey = deadPub, name = "Deleted Account", isContact = true, isMariagramUser = true))
        repo.runOneTimeNetworkIsolationCleanup(selfPub)
        assertNull(db.profileDao().getByPubkey(deadPub))

        // Incoming verified tombstone event removes profile instead of showing "Deleted Account"
        val alivePub = "f".repeat(64)
        db.profileDao().upsert(ProfileEntity(pubkey = alivePub, name = "TempUser", isContact = true, isMariagramUser = true))
        val tombContent = """{"name":"Deleted Account","deleted":true}"""
        val tombEvent = NostrEvent(
            id = "tomb_ev_1",
            pubkey = alivePub,
            createdAt = 1_750_000_000L,
            kind = 0,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)),
                pubkey = alivePub,
                kind = 0,
                createdAt = 1_750_000_000L,
                scopeKey = "",
                content = tombContent
            ),
            content = tombContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("profiles", tombEvent)
        assertNull(db.profileDao().getByPubkey(alivePub))

        // 3. Specialized BotEngine presets (Channel Manager, Group Admin, RPS Duel)
        val presets = BotEngine.createBuiltInPresets(nowSec)
        assertTrue(presets.any { it.gameKind == BotEngine.KIND_CHANNEL_MANAGER })
        assertTrue(presets.any { it.gameKind == BotEngine.KIND_GROUP_ADMIN })
        assertTrue(presets.any { it.gameKind == BotEngine.KIND_DUEL_RPS })
        assertTrue(BotEngine.isDuelBot(BotEngine.KIND_DUEL_RPS))
        assertTrue(BotEngine.isDuelBot(BotEngine.KIND_TICTACTOE))
        assertFalse(BotEngine.isDuelBot(BotEngine.KIND_CHANNEL_MANAGER))
    }
}
