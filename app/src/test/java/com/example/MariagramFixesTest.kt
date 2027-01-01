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
import com.example.data.ChatFolderConfig
import com.example.data.ChatFolderDefaults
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

    @Test
    fun chatFoldersEncodeDecodeFilterAndSanitizeWork() {
        val custom = ChatFolderConfig(
            id = "work_1",
            title = "Work Team",
            isVisible = true,
            includeContacts = true,
            includeNonContacts = false,
            includeGroups = true,
            includeChannels = false,
            includeSavedMessages = false,
            excludeMuted = true,
            excludeRead = false,
            excludeArchived = true,
            includedDialogKeys = setOf("dm:vip"),
            excludedDialogKeys = setOf("group:noisy")
        )
        val encoded = ChatFolderDefaults.encode(listOf(custom))
        val decoded = ChatFolderDefaults.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals("Work Team", decoded.first().title)
        assertTrue(decoded.first().excludeMuted)

        // Sanitizing all-hidden folders forces at least one visible tab
        val forcedVisible = ChatFolderDefaults.sanitize(listOf(custom.copy(isVisible = false)))
        assertTrue(forcedVisible.any { it.isVisible })

        val contactDm = DialogItem(
            dialogKey = "dm:friend", title = "Friend", subtitle = "", avatarUrl = null,
            isGroup = false, isSavedMessages = false, pubkeyOrGroupId = "friend",
            lastText = "hi", lastDateSec = 100L, lastOutgoing = false, hasMedia = false, unreadCount = 2
        )
        val vipNonContact = DialogItem(
            dialogKey = "dm:vip", title = "VIP", subtitle = "", avatarUrl = null,
            isGroup = false, isSavedMessages = false, pubkeyOrGroupId = "vip",
            lastText = "urgent", lastDateSec = 200L, lastOutgoing = false, hasMedia = false, unreadCount = 1, isMuted = true
        )
        val noisyGroup = DialogItem(
            dialogKey = "group:noisy", title = "Noisy", subtitle = "", avatarUrl = null,
            isGroup = true, isSavedMessages = false, pubkeyOrGroupId = "noisy",
            lastText = "spam", lastDateSec = 300L, lastOutgoing = false, hasMedia = false, unreadCount = 5
        )
        val contacts = setOf("friend")
        assertTrue(ChatFolderDefaults.matches(custom, contactDm, contacts, emptySet()))
        assertTrue(ChatFolderDefaults.matches(custom, vipNonContact, contacts, emptySet())) // manually included overrides mute/non-contact
        assertFalse(ChatFolderDefaults.matches(custom, noisyGroup, contacts, emptySet())) // manually excluded
        assertEquals(2, ChatFolderDefaults.unreadCount(custom, listOf(contactDm, vipNonContact, noisyGroup), contacts, emptySet()))
    }

    @Test
    fun offlineMediaSafetyShieldMapEventsAndAnimatedStickersWork() {
        // 1. Pixel screening: safe blue sky vs heavy skin exposure vs crimson/gore intensity
        val size = 32 * 32
        val safeBlue = IntArray(size) { 0xFF3377CC.toInt() }
        assertEquals(
            com.example.safety.MediaRiskLevel.SAFE,
            com.example.safety.MediaSafetyShield.analyzePixels(safeBlue, 32, 32).level
        )
        val exposedSkin = IntArray(size) { 0xFFE8B090.toInt() }
        assertTrue(
            com.example.safety.MediaSafetyShield.analyzePixels(exposedSkin, 32, 32).isFlagged
        )
        val heavyCrimson = IntArray(size) { 0xFFB81212.toInt() }
        assertEquals(
            com.example.safety.MediaRiskLevel.HIGH_RISK,
            com.example.safety.MediaSafetyShield.analyzePixels(heavyCrimson, 32, 32).level
        )

        // Metadata token check & Strict/Balanced/Off avatar replacement policy
        assertTrue(com.example.safety.MediaSafetyShield.checkMetadata("https://cdn.example.com/nsfw_pic.jpg")?.isFlagged == true)
        assertTrue(
            com.example.safety.MediaSafetyShield.shouldReplaceExternalAvatar(
                imageUrl = "https://cdn.example.com/clean.jpg",
                isCommunityFlagged = false,
                activeMode = com.example.safety.SafeVisualMode.STRICT
            )
        )
        assertFalse(
            com.example.safety.MediaSafetyShield.shouldReplaceExternalAvatar(
                imageUrl = "https://cdn.example.com/clean.jpg",
                isCommunityFlagged = false,
                activeMode = com.example.safety.SafeVisualMode.BALANCED
            )
        )
        assertTrue(
            com.example.safety.MediaSafetyShield.shouldReplaceExternalAvatar(
                imageUrl = "https://cdn.example.com/clean.jpg",
                isCommunityFlagged = true,
                activeMode = com.example.safety.SafeVisualMode.OFF
            )
        )

        // 2. MapEventCodec filters expired events and keeps active ones
        val nowSec = 10_000L
        val activeEvent = com.example.data.MapEventPin(
            eventId = "evt_live",
            creatorPubkey = "a".repeat(64),
            title = "Coffee Meetup",
            description = "Downtown",
            category = com.example.data.MapEventCategory.COFFEE,
            lat = 38.08,
            lon = 46.29,
            geohash = "tn6e",
            createdAt = nowSec - 60L,
            expiresAt = nowSec + 3600L,
            rsvpPubkeys = setOf("a".repeat(64))
        )
        val expiredEvent = activeEvent.copy(eventId = "evt_old", expiresAt = nowSec - 10L)
        val encoded = com.example.data.MapEventCodec.encodeList(listOf(activeEvent, expiredEvent))
        val decoded = com.example.data.MapEventCodec.decodeList(encoded, nowSec = nowSec)
        assertEquals(1, decoded.size)
        assertEquals("evt_live", decoded[0].eventId)
        assertTrue(decoded[0].remainingLabel(nowSec).contains("1h"))

        // 3. AnimatedStickerId resolves explicit animation IDs and falls back to AvatarPose
        assertEquals(
            com.example.avatar.AnimatedStickerId.DUEL,
            com.example.avatar.AnimatedStickerId.fromName("DUEL", com.example.avatar.AvatarPose.CHILL)
        )
        assertEquals(
            com.example.avatar.AnimatedStickerId.HYPE,
            com.example.avatar.AnimatedStickerId.fromName("", com.example.avatar.AvatarPose.PARTY)
        )

        // 4. CollectiveIntelligence marks explicit/violence reports as safety-flagged
        val report = NetworkReportEntity(
            reportId = "r_exp_1",
            targetKey = "user:bad",
            targetType = "USER",
            targetRef = "bad",
            targetDisplayName = "Bad Actor",
            reporterPubkey = "rep1",
            category = "explicit",
            reason = "Explicit / NSFW Profile Photo or Media",
            createdAt = nowSec
        )
        val snap = com.example.data.CollectiveIntelligence.analyze(listOf(report), emptyList())
        assertTrue(snap.isSafetyFlagged("user:bad"))
    }

    @Test
    fun relayFailoverEngineAndCallSignalingWork() {
        val nowSec = 1_800_000_000L

        // 1. Directory payload parsing across JSON arrays, objects, maps & plain text fallback
        val jsonArrayStrings = """["wss://alpha.example.org","ws://insecure.example.org","wss://secret.onion","wss://127.0.0.1","wss://localhost","wss://beta.example.net/relay"]"""
        val parsedStrings = com.example.nostr.RelayFailoverEngine.parseDirectoryPayload(jsonArrayStrings)
        assertEquals(listOf("wss://alpha.example.org", "wss://beta.example.net/relay"), parsedStrings)

        val jsonObjects = """{"relays":[{"url":"wss://live.example.org","online":true},{"url":"wss://down.example.org","online":false},{"relay":"wss://reach.example.net","reachable":true}]}"""
        val parsedObjects = com.example.nostr.RelayFailoverEngine.parseDirectoryPayload(jsonObjects)
        assertEquals(listOf("wss://live.example.org", "wss://reach.example.net"), parsedObjects)

        val jsonMap = """{"wss://map-on.example.org":{"online":true},"wss://map-off.example.org":{"online":false},"wss://map-bool.example.org":true}"""
        val parsedMap = com.example.nostr.RelayFailoverEngine.parseDirectoryPayload(jsonMap)
        assertEquals(listOf("wss://map-on.example.org", "wss://map-bool.example.org"), parsedMap)

        val plainText = "Check wss://one.example.org, wss://two.example.org and ws://ignored.example.org"
        val parsedText = com.example.nostr.RelayFailoverEngine.parseDirectoryPayload(plainText)
        assertEquals(listOf("wss://one.example.org", "wss://two.example.org"), parsedText)

        // 2. Failover plan evicts dead non-pinned relays, preserves pinned relays & promotes best backups
        val deadRelay = "wss://dead.example.org"
        val pinnedDead = "wss://pinned-dead.example.org"
        val healthyRelay = "wss://healthy.example.org"
        val backupFast = "wss://backup-fast.example.org"
        val backupSlow = "wss://backup-slow.example.org"

        val healthMap = mapOf(
            deadRelay to com.example.nostr.RelayHealthRecord(
                url = deadRelay,
                failureCount = 5,
                consecutiveFailures = 3,
                lastFailureSec = nowSec - 10L
            ),
            pinnedDead to com.example.nostr.RelayHealthRecord(
                url = pinnedDead,
                failureCount = 5,
                consecutiveFailures = 5,
                isPinnedByUser = true
            ),
            healthyRelay to com.example.nostr.RelayHealthRecord(
                url = healthyRelay,
                successCount = 10,
                consecutiveFailures = 0,
                lastSuccessSec = nowSec - 5L,
                avgLatencyMs = 220L
            ),
            backupFast to com.example.nostr.RelayHealthRecord(
                url = backupFast,
                successCount = 4,
                consecutiveFailures = 0,
                lastSuccessSec = nowSec - 20L,
                avgLatencyMs = 180L
            ),
            backupSlow to com.example.nostr.RelayHealthRecord(
                url = backupSlow,
                successCount = 2,
                consecutiveFailures = 0,
                lastSuccessSec = nowSec - 500L,
                avgLatencyMs = 2400L
            )
        )
        assertTrue(healthMap.getValue(backupFast).reliabilityScore(nowSec) > healthMap.getValue(backupSlow).reliabilityScore(nowSec))

        val plan = com.example.nostr.RelayFailoverEngine.computeFailoverPlan(
            currentActive = listOf(deadRelay, pinnedDead, healthyRelay),
            connectedNow = setOf(healthyRelay),
            healthMap = healthMap,
            verifiedBackups = listOf(backupSlow, backupFast),
            nowSec = nowSec
        )
        assertTrue(deadRelay in plan.evictedRelays)
        assertFalse(pinnedDead in plan.evictedRelays)
        assertTrue(healthyRelay in plan.nextActiveRelays)
        assertTrue(pinnedDead in plan.nextActiveRelays)
        assertEquals(backupFast, plan.promotedRelays.first())

        // Empty backup pool never leaves active pool empty
        val emptyBackupPlan = com.example.nostr.RelayFailoverEngine.computeFailoverPlan(
            currentActive = listOf(deadRelay),
            connectedNow = emptySet(),
            healthMap = healthMap,
            verifiedBackups = emptyList(),
            nowSec = nowSec
        )
        assertFalse(emptyBackupPlan.nextActiveRelays.isEmpty())
        assertTrue(emptyBackupPlan.evictedRelays.isEmpty())

        // 3. Candidate probing prioritizes previously live > unseen > repeatedly failing and excludes active
        val failingCandidate = "wss://failing.example.org"
        val unseenCandidate = "wss://unseen.example.org"
        val probeMap = healthMap + mapOf(
            failingCandidate to com.example.nostr.RelayHealthRecord(
                url = failingCandidate,
                failureCount = 4,
                consecutiveFailures = 4
            )
        )
        val selected = com.example.nostr.RelayFailoverEngine.selectProbeCandidates(
            currentActive = setOf(healthyRelay, deadRelay),
            candidatePool = listOf(failingCandidate, unseenCandidate, backupFast, healthyRelay),
            healthMap = probeMap,
            nowSec = nowSec,
            limit = 20
        )
        assertFalse(healthyRelay in selected)
        assertFalse(deadRelay in selected)
        assertTrue(selected.indexOf(backupFast) < selected.indexOf(unseenCandidate))
        assertTrue(selected.indexOf(unseenCandidate) < selected.indexOf(failingCandidate))

        // 4. Health map JSON round-trip
        val encodedHealth = com.example.nostr.RelayFailoverEngine.encodeHealthMap(healthMap)
        val decodedHealth = com.example.nostr.RelayFailoverEngine.decodeHealthMap(encodedHealth)
        assertEquals(healthMap.size, decodedHealth.size)
        assertEquals(220L, decodedHealth[healthyRelay]?.avgLatencyMs)
        assertTrue(decodedHealth[pinnedDead]?.isPinnedByUser == true)

        // 5. CallSignal JSON round-trip across all call signaling message types
        com.example.call.CallSignalType.entries.forEach { signalType ->
            val signal = com.example.call.CallSignal(
                callId = "call_123",
                type = signalType,
                sdp = if (signalType == com.example.call.CallSignalType.INVITE || signalType == com.example.call.CallSignalType.ANSWER) "v=0\r\no=- 1 2 IN IP4 127.0.0.1" else null,
                sdpMid = if (signalType == com.example.call.CallSignalType.ICE) "0" else null,
                sdpMLineIndex = if (signalType == com.example.call.CallSignalType.ICE) 1 else 0,
                candidate = if (signalType == com.example.call.CallSignalType.ICE) "candidate:1 1 UDP 2130706431 192.0.2.1 50000 typ host" else null,
                reason = if (signalType == com.example.call.CallSignalType.HANGUP) "ended" else null,
                isVideo = signalType == com.example.call.CallSignalType.INVITE || signalType == com.example.call.CallSignalType.CONF_INVITE,
                isMuted = signalType == com.example.call.CallSignalType.MEDIA_STATE,
                isCameraOn = signalType == com.example.call.CallSignalType.MEDIA_STATE,
                handRaised = signalType == com.example.call.CallSignalType.HAND_RAISE,
                reaction = if (signalType == com.example.call.CallSignalType.REACT) "🔥" else null,
                roomId = if (signalType == com.example.call.CallSignalType.CONF_INVITE) "room_alpha" else null,
                roomTitle = if (signalType == com.example.call.CallSignalType.CONF_INVITE) "Flamingo Sync" else null,
                members = if (signalType == com.example.call.CallSignalType.CONF_INVITE) listOf("pk1", "pk2") else emptyList()
            )
            val decoded = com.example.call.CallSignal.fromJsonString(signal.toJsonString())
            assertNotNull(decoded)
            assertEquals("call_123", decoded!!.callId)
            assertEquals(signalType, decoded.type)
            assertEquals(signal.sdp, decoded.sdp)
            assertEquals(signal.sdpMid, decoded.sdpMid)
            assertEquals(signal.sdpMLineIndex, decoded.sdpMLineIndex)
            assertEquals(signal.candidate, decoded.candidate)
            assertEquals(signal.reason, decoded.reason)
            assertEquals(signal.isVideo, decoded.isVideo)
            assertEquals(signal.isMuted, decoded.isMuted)
            assertEquals(signal.isCameraOn, decoded.isCameraOn)
            assertEquals(signal.handRaised, decoded.handRaised)
            assertEquals(signal.reaction, decoded.reaction)
            assertEquals(signal.roomId, decoded.roomId)
            assertEquals(signal.roomTitle, decoded.roomTitle)
            assertEquals(signal.members, decoded.members)
        }
        val idleCall = com.example.call.ActiveCallState()
        assertFalse(idleCall.isVisible)
        assertEquals(com.example.call.ConferenceLayoutMode.SPOTLIGHT, idleCall.layoutMode)
    }

    @Test
    fun iceServerProviderTurnConfigAndOrderingWork() {
        // 1. URL sanitization & multi-line/comma parsing
        assertEquals(
            "turns:turn.example.com:443?transport=tcp",
            com.example.call.IceServerProvider.sanitizeIceServerUrl(" turns:turn.example.com:443?transport=tcp ")
        )
        assertNull(com.example.call.IceServerProvider.sanitizeIceServerUrl("http://not-ice.example.com"))
        assertNull(com.example.call.IceServerProvider.sanitizeIceServerUrl("turn:badhost:99999"))
        assertNull(com.example.call.IceServerProvider.sanitizeIceServerUrl("turn:no-dot-host:3478"))

        val parsedUrls = com.example.call.IceServerProvider.parseUrlList(
            "turns:a.example.com:443?transport=tcp, turn:b.example.com:3478\nhttp://skip.me\nturn:a.example.com:443"
        )
        assertEquals(
            listOf(
                "turns:a.example.com:443?transport=tcp",
                "turn:b.example.com:3478",
                "turn:a.example.com:443"
            ),
            parsedUrls
        )

        // 2. Default config includes built-in TURN relays (80/443 UDP/TCP/TLS) + STUN
        val defaultSpecs = com.example.call.IceServerProvider.buildIceServerSpecs(com.example.call.TurnConfig())
        assertTrue(defaultSpecs.count { it.isTurn } >= 4)
        assertTrue(defaultSpecs.any { it.url == "turns:openrelay.metered.ca:443?transport=tcp" })
        assertTrue(defaultSpecs.any { !it.isTurn && it.url.startsWith("stun:") })

        // 3. Custom TURN servers always take priority before built-in fallback
        val customCfg = com.example.call.TurnConfig(
            useBuiltInPublicTurn = true,
            relayOnlyMode = false,
            customUrlsRaw = "turns:private.example.org:443?transport=tcp",
            customUsername = "alice",
            customCredential = "secret123"
        )
        val customSpecs = com.example.call.IceServerProvider.buildIceServerSpecs(customCfg)
        assertEquals("turns:private.example.org:443?transport=tcp", customSpecs.first().url)
        assertEquals("alice", customSpecs.first().username)
        assertEquals("secret123", customSpecs.first().credential)
        assertEquals("custom", customSpecs.first().source)
        assertTrue(customSpecs.any { it.source == "builtin" && it.isTurn })

        // 4. Relay-only mode omits pure STUN servers
        val relayOnlySpecs = com.example.call.IceServerProvider.buildIceServerSpecs(
            customCfg.copy(relayOnlyMode = true, useBuiltInPublicTurn = false)
        )
        assertEquals(1, relayOnlySpecs.size)
        assertTrue(relayOnlySpecs.all { it.isTurn })

        // 5. TurnConfig JSON round-trip & host/port extraction
        val roundTrip = com.example.call.TurnConfig.fromJsonString(customCfg.toJsonString())
        assertEquals(customCfg, roundTrip)
        assertEquals("private.example.org" to 443, com.example.call.IceServerProvider.extractHostAndPort("turns:private.example.org:443?transport=tcp"))
        assertEquals("turn.example.org" to 3478, com.example.call.IceServerProvider.extractHostAndPort("turn:turn.example.org"))
        assertEquals("turn.example.org" to 5349, com.example.call.IceServerProvider.extractHostAndPort("turns:turn.example.org"))
    }

    @Test
    fun visualBotFlowEnginePermissionsAndSafeHttpWork() = runBlocking {
        // 1. Safe HTTPS JSON URL validation (blocks HTTP, loopback, private & metadata hosts)
        assertTrue(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://api.coinbase.com/v2/prices/BTC-USD/spot"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("http://api.coinbase.com/v2/prices/BTC-USD/spot"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://localhost/secret"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://127.0.0.1/admin"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://10.0.0.1/internal"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://192.168.1.5/router"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://172.16.0.10/api"))
        assertFalse(com.example.bot.BotSafeHttp.isAllowedPublicHttpsUrl("https://hidden.onion/api"))
        assertEquals(
            "97500.50",
            com.example.bot.BotSafeHttp.extractJsonPath("""{"data":{"amount":"97500.50","currency":"USD"}}""", "data.amount")
        )

        // 2. Encode/decode round-trip, legacy array upgrade & drag-and-drop block reordering
        val chanFlow = com.example.bot.BotFlowTemplates.channelManagerFlow()
        val decoded = com.example.bot.BotFlowDocument.decode(chanFlow.encode())
        assertEquals(chanFlow.blocks.size, decoded.blocks.size)
        assertTrue(decoded.adminOnlyInGroups)
        assertTrue(decoded.requiresAdminForAnyBlock())

        val moved = decoded.moveBlock(0, 1)
        assertEquals(decoded.blocks[1].id, moved.blocks[0].id)
        assertEquals(decoded.blocks[0].id, moved.blocks[1].id)

        val legacyUpgraded = com.example.bot.BotFlowDocument.decode("""[{"cmd":"/hi","reply":"Hello there!"}]""")
        assertEquals(2, legacyUpgraded.blocks.size)
        assertEquals("/hi", legacyUpgraded.blocks[0].param)
        assertEquals("Hello there!", legacyUpgraded.blocks[1].param)
        assertTrue(BotEngine.parseCommands(chanFlow.encode()).any { it.first == "/post" })

        // 3. Presets include all 7 editable flow-backed bots & games
        val presets = BotEngine.createBuiltInPresets(1_800_000_000L)
        assertTrue(presets.size >= 7)
        val chanBot = presets.first { it.gameKind == BotEngine.KIND_CHANNEL_MANAGER }
        val rpsBot = presets.first { it.gameKind == BotEngine.KIND_DUEL_RPS }
        val quizBot = presets.first { it.gameKind == BotEngine.KIND_QUIZ }

        // 4. Admin-only enforcement in groups: MEMBER blocked, ADMIN allowed
        val memberRun = com.example.bot.BotFlowExecutor.execute(
            doc = chanFlow,
            ctx = com.example.bot.BotExecutionContext(
                bot = chanBot,
                inputText = "/post Weekly update",
                senderName = "Bob",
                senderRole = com.example.data.GroupRoles.MEMBER,
                isGroup = true,
                dryRun = true
            )
        )
        assertTrue(memberRun.matched)
        assertFalse(memberRun.allowed)
        assertNotNull(memberRun.deniedReason)

        val adminRun = com.example.bot.BotFlowExecutor.execute(
            doc = chanFlow,
            ctx = com.example.bot.BotExecutionContext(
                bot = chanBot,
                inputText = "/post Weekly update",
                senderName = "Alice",
                senderRole = com.example.data.GroupRoles.ADMIN,
                isGroup = true,
                dryRun = true
            )
        )
        assertTrue(adminRun.matched)
        assertTrue(adminRun.allowed)
        val emittedCard = adminRun.actions.filterIsInstance<com.example.bot.BotEmittedAction.InteractiveCard>().firstOrNull()
        assertNotNull(emittedCard)
        assertTrue(emittedCard!!.payload.body.contains("Weekly update"))
        assertTrue(emittedCard.payload.adminOnly)

        // 5. Interactive game cards allow regular members to tap inline buttons
        val rpsFlow = com.example.bot.BotFlowTemplates.rpsDuelFlow()
        val rpsTap = com.example.bot.BotFlowExecutor.execute(
            doc = rpsFlow,
            ctx = com.example.bot.BotExecutionContext(
                bot = rpsBot,
                inputText = "rps_rock",
                senderName = "Bob",
                senderRole = com.example.data.GroupRoles.MEMBER,
                isGroup = true,
                isButtonTapOnPostedCard = true,
                dryRun = true,
                randomSeed = 7
            )
        )
        assertTrue(rpsTap.matched)
        assertTrue(rpsTap.allowed)
        assertTrue(rpsTap.actions.any { it is com.example.bot.BotEmittedAction.UpdateScore })
        assertTrue(rpsTap.actions.any { it is com.example.bot.BotEmittedAction.ReplyText })

        // Quiz answer scoring works
        val quizTap = com.example.bot.BotFlowExecutor.execute(
            doc = com.example.bot.BotFlowTemplates.triviaQuizFlow(),
            ctx = com.example.bot.BotExecutionContext(
                bot = quizBot,
                inputText = "quiz_ok",
                senderName = "Sara",
                senderRole = com.example.data.GroupRoles.MEMBER,
                isGroup = true,
                isButtonTapOnPostedCard = true,
                dryRun = true
            )
        )
        assertTrue(quizTap.allowed)
        assertEquals(10, quizTap.actions.filterIsInstance<com.example.bot.BotEmittedAction.UpdateScore>().first().newScore)

        // 6. BotCardPayload JSON round-trip
        val cardJson = emittedCard.payload.toJsonString()
        val cardParsed = com.example.bot.BotCardPayload.fromJsonString(cardJson)
        assertNotNull(cardParsed)
        assertEquals(emittedCard.payload.title, cardParsed!!.title)
        assertEquals(emittedCard.payload.buttons.size, cardParsed.buttons.size)
        assertTrue(cardParsed.adminOnly)
    }

    @Test
    fun localizationParityAndRtlHelpersWork() {
        fun resolveResFile(relative: String): java.io.File {
            val f1 = java.io.File(relative)
            if (f1.exists()) return f1
            return java.io.File("app/$relative")
        }

        fun parseStringResources(file: java.io.File): Map<String, String> {
            assertTrue("Missing resource file: ${file.path}", file.exists())
            val dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance()
            val doc = dbf.newDocumentBuilder().parse(file)
            val nodes = doc.getElementsByTagName("string")
            val map = linkedMapOf<String, String>()
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as org.w3c.dom.Element
                val name = el.getAttribute("name")
                val value = el.textContent ?: ""
                assertFalse("Duplicate string key '$name' in ${file.path}", map.containsKey(name))
                map[name] = value
            }
            return map
        }

        val en = parseStringResources(resolveResFile("src/main/res/values/strings.xml"))
        val fa = parseStringResources(resolveResFile("src/main/res/values-fa/strings.xml"))
        val ar = parseStringResources(resolveResFile("src/main/res/values-ar/strings.xml"))

        val missingInFa = en.keys - fa.keys
        val extraInFa = fa.keys - en.keys
        assertTrue("Missing keys in values-fa: $missingInFa", missingInFa.isEmpty())
        assertTrue("Extra keys in values-fa: $extraInFa", extraInFa.isEmpty())

        val missingInAr = en.keys - ar.keys
        val extraInAr = ar.keys - en.keys
        assertTrue("Missing keys in values-ar: $missingInAr", missingInAr.isEmpty())
        assertTrue("Extra keys in values-ar: $extraInAr", extraInAr.isEmpty())

        val placeholderRegex = Regex("""%\d+\$[sd]""")
        for (key in en.keys) {
            val enVal = en.getValue(key)
            val faVal = fa.getValue(key)
            val arVal = ar.getValue(key)
            assertTrue("Blank EN value for $key", enVal.isNotBlank())
            assertTrue("Blank FA value for $key", faVal.isNotBlank())
            assertTrue("Blank AR value for $key", arVal.isNotBlank())

            val enPlaceholders = placeholderRegex.findAll(enVal).map { it.value }.sorted().toList()
            val faPlaceholders = placeholderRegex.findAll(faVal).map { it.value }.sorted().toList()
            val arPlaceholders = placeholderRegex.findAll(arVal).map { it.value }.sorted().toList()
            assertEquals("Placeholder mismatch in FA for $key", enPlaceholders, faPlaceholders)
            assertEquals("Placeholder mismatch in AR for $key", enPlaceholders, arPlaceholders)
        }

        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, com.example.ui.theme.LocaleHelper.layoutDirectionFor("fa"))
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, com.example.ui.theme.LocaleHelper.layoutDirectionFor("ar"))
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, com.example.ui.theme.LocaleHelper.layoutDirectionFor("en"))
        assertEquals("\u20666/7\u2069", com.example.ui.theme.LocaleHelper.ltrIsolate("6/7"))

        val defaults = com.example.data.ChatFolderDefaults.defaultFolders()
        assertTrue(defaults.all { com.example.data.ChatFolderDefaults.isDefaultTitleForId(it) })
        val custom = defaults.first().copy(title = "My Custom Tab")
        assertFalse(com.example.data.ChatFolderDefaults.isDefaultTitleForId(custom))

        // Verify switching fa -> en -> ar -> system never gets stuck or corrupts global Locale
        val activity = composeRule.activity
        val originalDefaultLocale = java.util.Locale.getDefault()
        LocaleHelper.saveLanguage(activity, "fa")
        assertEquals("fa", LocaleHelper.getSavedLanguage(activity))
        assertEquals("پیام جدید", LocaleHelper.wrapContext(activity, "fa").getString(R.string.new_chat))

        LocaleHelper.saveLanguage(activity, "en")
        assertEquals("en", LocaleHelper.getSavedLanguage(activity))
        assertEquals("New Message", LocaleHelper.wrapContext(activity, "en").getString(R.string.new_chat))

        LocaleHelper.saveLanguage(activity, "ar")
        assertEquals("ar", LocaleHelper.getSavedLanguage(activity))
        assertEquals("رسالة جديدة", LocaleHelper.wrapContext(activity, "ar").getString(R.string.new_chat))

        LocaleHelper.saveLanguage(activity, "system")
        assertEquals("system", LocaleHelper.getSavedLanguage(activity))
        assertEquals(originalDefaultLocale, java.util.Locale.getDefault())

        // Both LTR (English) and RTL (Persian/Arabic) typography must use MikhakFamily
        assertEquals(com.example.ui.theme.MikhakFamily, com.example.ui.theme.MariagramTypography.bodyLarge.fontFamily)
        assertEquals(com.example.ui.theme.MikhakFamily, com.example.ui.theme.MariagramRtlTypography.bodyLarge.fontFamily)
        assertEquals(com.example.ui.theme.MikhakFamily, com.example.ui.theme.MariagramTypography.titleLarge.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Black, com.example.ui.theme.MariagramTypography.titleLarge.fontWeight)
    }

    @Test
    fun smartAvatarEmojiTwinAndSuggestionEngineWork() {
        // 1. Curated twin library is rich and all twins have valid specs
        assertTrue(com.example.avatar.AvatarEmojiTwinEngine.curatedEntries.size >= 70)
        com.example.avatar.AvatarEmojiTwinEngine.curatedEntries.forEach { entry ->
            val spec = com.example.avatar.AvatarEmojiTwinEngine.specFor(entry.emoji)
            assertEquals(entry.emoji, spec.emoji)
        }

        // 2. Arbitrary unknown Unicode emojis deterministically generate coherent twins
        val custom1 = com.example.avatar.AvatarEmojiTwinEngine.specFor("🦄")
        val custom2 = com.example.avatar.AvatarEmojiTwinEngine.specFor("🦄")
        assertEquals(custom1, custom2)
        assertEquals("🦄", custom1.emoji)

        // 3. Round-trip twin animation encoding for chat STICKER messages
        val encoded = com.example.avatar.AvatarEmojiTwinEngine.encodeTwinAnim("🥶")
        assertTrue(com.example.avatar.AvatarEmojiTwinEngine.isTwinAnim(encoded))
        assertEquals("🥶", com.example.avatar.AvatarEmojiTwinEngine.decodeTwinEmoji(encoded))
        assertNull(com.example.avatar.AvatarEmojiTwinEngine.decodeTwinEmoji("WAVE"))

        // 4. Expanded animated sticker pack covers all categories with unique IDs
        val stickers = com.example.avatar.AnimatedStickerId.entries
        assertTrue("Expected >= 24 animated stickers, got ${stickers.size}", stickers.size >= 24)
        val nonAllCategories = com.example.avatar.StickerCategory.entries.filter { it != com.example.avatar.StickerCategory.ALL }
        nonAllCategories.forEach { cat ->
            assertTrue("Category $cat has no stickers", stickers.any { it.category == cat })
        }

        // 5. Quad-lingual SmartEmojiStickerEngine suggestions (Persian, Finglish, Arabic, English + elongated + raw emoji)
        val faGreet = com.example.avatar.SmartEmojiStickerEngine.suggest("سلام چطوری")
        assertTrue(faGreet.suggestedEmojis.contains("👋"))
        assertTrue(faGreet.suggestedStickers.contains(com.example.avatar.AnimatedStickerId.WAVE))

        val faLaugh = com.example.avatar.SmartEmojiStickerEngine.suggest("میخندم پاره شدم 😂")
        assertEquals("😂", faLaugh.suggestedEmojis.first())
        assertTrue(faLaugh.suggestedStickers.contains(com.example.avatar.AnimatedStickerId.LAUGH))

        val faParty = com.example.avatar.SmartEmojiStickerEngine.suggest("تبرییییییک تولدت مبارک")
        assertTrue(faParty.suggestedEmojis.contains("🎉"))
        assertTrue(faParty.suggestedStickers.contains(com.example.avatar.AnimatedStickerId.HYPE))

        val finglish = com.example.avatar.SmartEmojiStickerEngine.suggest("mersi azizam damet garm")
        assertTrue(finglish.suggestedEmojis.contains("🙏"))
        assertTrue(finglish.suggestedStickers.contains(com.example.avatar.AnimatedStickerId.THANKS))

        val arabic = com.example.avatar.SmartEmojiStickerEngine.suggest("شكرا حبيبي")
        assertTrue(arabic.suggestedEmojis.isNotEmpty())
        assertTrue(arabic.suggestedStickers.isNotEmpty())

        val english = com.example.avatar.SmartEmojiStickerEngine.suggest("congrats fire gg")
        assertTrue(english.suggestedEmojis.contains("🔥") || english.suggestedEmojis.contains("🎉"))
        assertTrue(english.suggestedStickers.isNotEmpty())

        // 6. Pasting ANY unknown emoji in picker search synthesizes a live twin at index 0
        val filtered = com.example.avatar.SmartEmojiStickerEngine.filterEmojis("🦋", com.example.avatar.EmojiTwinCategory.ALL)
        assertEquals("🦋", filtered.first().emoji)

        // 7. Arabic letter normalization unifies ي/ك -> ی/ک
        assertEquals("سلام چطوری", com.example.avatar.SmartEmojiStickerEngine.normalize("سَلام چطوري"))
    }

    @Test
    fun crossPlatformWebClientAndLinksWork() {
        val wsUrls = listOf("ws://192.168.1.42:18080")
        assertEquals("http://192.168.1.42:18080/", com.example.web.CrossPlatformLinks.buildWebAppUrl(wsUrls))
        assertEquals("https://relay.example.com", com.example.web.CrossPlatformLinks.wsToHttpBaseUrl("wss://relay.example.com/"))

        val confUrl = com.example.web.CrossPlatformLinks.buildWebConferenceUrl(wsUrls, "team room", "Flamingo Sync")
        assertTrue(confUrl.startsWith("http://192.168.1.42:18080/conf?room=team+room&title=Flamingo+Sync"))
        assertEquals("nostr:npub1test", com.example.web.CrossPlatformLinks.buildNostrDeepLink("npub1test"))
        assertEquals("https://njump.me/npub1test", com.example.web.CrossPlatformLinks.buildUniversalWebProfileUrl("npub1test"))

        val inviteText = com.example.web.CrossPlatformLinks.buildShareInviteText(
            displayName = "Ali",
            npub = "npub1test",
            webUrl = "http://192.168.1.42:18080/",
            confUrl = confUrl
        )
        assertTrue(inviteText.contains("Windows"))
        assertTrue(inviteText.contains("iOS"))
        assertTrue(inviteText.contains("macOS"))
        assertTrue(inviteText.contains("Linux"))
        assertTrue(inviteText.contains("nostr:npub1test"))

        // Embedded HTTP server routes HTML/PWA for browsers and JSON for /health
        val webResp = com.example.mesh.MeshMicroRelayServer.resolveHttpResponse(
            path = "/",
            queryParams = mapOf("lang" to "fa"),
            hostHeader = "192.168.1.42:18080",
            acceptHeader = "text/html,application/xhtml+xml",
            capsulesCount = 12,
            bridgeEnabled = true
        )
        assertTrue(webResp.contentType.startsWith("text/html"))
        assertTrue(webResp.body.contains("dir=\"rtl\""))
        assertTrue(webResp.body.contains("ws://192.168.1.42:18080"))
        assertTrue(webResp.body.contains("getUserMedia"))

        val confResp = com.example.mesh.MeshMicroRelayServer.resolveHttpResponse(
            path = "/conf",
            queryParams = mapOf("room" to "alpha", "title" to "Team"),
            hostHeader = "192.168.1.42:18080",
            acceptHeader = "text/html",
            capsulesCount = 4,
            bridgeEnabled = false
        )
        assertTrue(confResp.body.contains("showTab('conf')"))

        val manifestResp = com.example.mesh.MeshMicroRelayServer.resolveHttpResponse(
            path = "/manifest.json",
            queryParams = emptyMap(),
            hostHeader = "192.168.1.42:18080",
            acceptHeader = "*/*",
            capsulesCount = 0,
            bridgeEnabled = false
        )
        assertTrue(manifestResp.contentType.contains("manifest+json"))
        val manifestObj = org.json.JSONObject(manifestResp.body)
        assertEquals("standalone", manifestObj.optString("display"))

        val healthResp = com.example.mesh.MeshMicroRelayServer.resolveHttpResponse(
            path = "/health",
            queryParams = emptyMap(),
            hostHeader = "192.168.1.42:18080",
            acceptHeader = "application/json",
            capsulesCount = 7,
            bridgeEnabled = true
        )
        assertTrue(healthResp.contentType.startsWith("application/json"))
        val healthObj = org.json.JSONObject(healthResp.body)
        assertTrue(healthObj.optBoolean("web_ui"))
        assertEquals(7, healthObj.optInt("capsules"))
    }

    @Test
    fun nativeCoreBridgeParityWorks() {
        assertTrue(com.example.core.NativeCoreBridge.version().startsWith("1.0.0"))
        assertTrue(com.example.core.NativeCoreBridge.isValidHexPubkey("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"))
        assertFalse(com.example.core.NativeCoreBridge.isValidHexPubkey("1234"))
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            com.example.core.NativeCoreBridge.sha256Hex(ByteArray(0))
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            com.example.core.NativeCoreBridge.sha256Hex("abc".toByteArray(Charsets.UTF_8))
        )
        val h1 = com.example.core.NativeCoreBridge.fastHash64("mariagram")
        val h2 = com.example.core.NativeCoreBridge.fastHash64("mariagram")
        assertEquals(h1, h2)
        assertTrue(com.example.core.NativeCoreBridge.validateIceUrl("turns:turn.example.com:443?transport=tcp"))
        assertFalse(com.example.core.NativeCoreBridge.validateIceUrl("turn:turn.example.com:99999"))
        assertTrue(
            com.example.core.NativeCoreBridge.computeRelayScore(80, 20, 0, true) >
                com.example.core.NativeCoreBridge.computeRelayScore(1200, 1, 5, false)
        )
        assertEquals(com.example.call.ConnectionQuality.EXCELLENT, com.example.core.NativeCoreBridge.computeCallQuality(65, 0.2))
        assertEquals(com.example.call.ConnectionQuality.GOOD, com.example.core.NativeCoreBridge.computeCallQuality(190, 2.0))
        assertEquals(com.example.call.ConnectionQuality.WEAK, com.example.core.NativeCoreBridge.computeCallQuality(450, 8.0))
        assertEquals(com.example.call.ConnectionQuality.RECONNECTING, com.example.core.NativeCoreBridge.computeCallQuality(-1, 0.0))
        assertEquals(
            "سلام چطوری کابوس",
            com.example.core.NativeCoreBridge.normalizePersianArabic("  سَلام   چطوري كابوس  ")
        )
        // Regression checks matching C++17 core fixes
        assertEquals("موسی", com.example.core.NativeCoreBridge.normalizePersianArabic("موسى"))
        assertTrue(com.example.core.NativeCoreBridge.computeRelayScore(100, 1_000_000_000, 0, true) > 0)
        assertEquals(com.example.call.ConnectionQuality.EXCELLENT, com.example.core.NativeCoreBridge.computeCallQuality(50, -3.0))
        assertEquals(com.example.call.ConnectionQuality.RECONNECTING, com.example.core.NativeCoreBridge.computeCallQuality(50, Double.NaN))
        assertTrue(com.example.core.NativeCoreBridge.validateIceUrl("turns:[2001:db8::1]:443?transport=tcp"))
        assertTrue(com.example.core.NativeCoreBridge.validateIceUrl("stun:[::1]:3478"))
        assertFalse(com.example.core.NativeCoreBridge.validateIceUrl("turn:turn.example.com:"))
        assertFalse(com.example.core.NativeCoreBridge.validateIceUrl("turn:a..b:3478"))
        assertFalse(com.example.core.NativeCoreBridge.validateIceUrl("turn:.example.com:3478"))
        // ResilientDns strict IPv4 check + RelayHealthRecord overflow safety
        assertTrue(com.example.mesh.ResilientDns.isIpLiteral("192.168.1.5"))
        assertFalse(com.example.mesh.ResilientDns.isIpLiteral("999.999.999.999"))
        assertTrue(
            com.example.nostr.RelayHealthRecord(
                url = "wss://nos.lol",
                successCount = Int.MAX_VALUE,
                failureCount = 10
            ).reliabilityScore() > 0.9
        )
        // Host header injection sanitized in embedded web server
        val injectedHtml = com.example.mesh.MeshMicroRelayServer.resolveHttpResponse(
            path = "/",
            queryParams = emptyMap(),
            hostHeader = "evil.com\"><script>alert(1)</script>",
            acceptHeader = "text/html",
            capsulesCount = 0,
            bridgeEnabled = false
        ).body
        assertFalse(injectedHtml.contains("evil.com\"></script>"))
        assertFalse(injectedHtml.contains("alert(1)"))
    }

    @Test
    fun appSelfTestEngineProducesSafeReport() = kotlinx.coroutines.runBlocking {
        val validPk = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        val snap = com.example.diagnostics.SelfTestSnapshot(
            selfPubkey = validPk,
            appLanguage = "fa",
            darkTheme = true,
            dialogsCount = 4,
            profilesCount = 12,
            contactsCount = 3,
            botsCount = 1,
            strictMariagramOnly = false,
            relayFailoverStatus = com.example.nostr.RelayFailoverStatus(connectedCount = 3, activeCount = 5, candidatePoolSize = 9),
            meshServerStats = com.example.mesh.MeshServerStats(running = false, port = 0),
            turnConfig = com.example.call.TurnConfig(useBuiltInPublicTurn = true)
        )
        val report = com.example.diagnostics.AppSelfTestEngine.runFullSelfTest(context = null, snapshot = snap)
        assertEquals(20, report.checks.size)
        assertEquals(0, report.failCount)
        assertTrue(report.passCount >= 17)
        val text = report.formatForSharing()
        assertTrue(text.contains("Mariagram Live Self-Test Report"))
        assertTrue(text.contains("[PASS]"))
        assertFalse(text.contains("nsec1"))
    }

    @Test
    fun aegisProtocolEngineWorks() {
        val engine = com.example.security.AegisProtocolEngine
        val aliceKp = engine.generateEphemeralKeyPair()
        val bobKp = engine.generateEphemeralKeyPair()
        val secretA = engine.computeEcdhSharedSecret(aliceKp.private, bobKp.public)
        val secretB = engine.computeEcdhSharedSecret(bobKp.private, aliceKp.public)
        assertTrue(secretA.contentEquals(secretB))

        val alice = com.example.security.AegisProtocolEngine.AegisRatchetSession.fromSharedRoot(secretA, aliceKp, isInitiator = true)
        val bob = com.example.security.AegisProtocolEngine.AegisRatchetSession.fromSharedRoot(secretB, bobKp, isInitiator = false)

        val msg1 = "hello aegis".toByteArray(Charsets.UTF_8)
        val env1 = alice.encrypt(msg1, stealthPadding = true)
        assertEquals(256, env1.paddedBucketBytes)
        assertTrue(env1.jitterMs in 120L..1599L)
        assertEquals(0L, engine.computeCoverJitterMs(false))
        assertTrue(engine.padToUniformBucket(ByteArray(300)).size >= 512)

        val dec1 = bob.decrypt(env1, stealthPadding = true)
        assertEquals("hello aegis", String(dec1, Charsets.UTF_8))

        // Replay must fail
        assertTrue(runCatching { bob.decrypt(env1, stealthPadding = true) }.isFailure)

        // Tampered ciphertext must fail AES-GCM verification AND must NOT desync/brick the session!
        val env2 = alice.encrypt("secret two".toByteArray(Charsets.UTF_8), stealthPadding = true)
        val tampered = env2.copy(
            ciphertextB64 = java.util.Base64.getEncoder().encodeToString(
                java.util.Base64.getDecoder().decode(env2.ciphertextB64).apply { this[0] = (this[0].toInt() xor 0xFF).toByte() }
            )
        )
        assertTrue(runCatching { bob.decrypt(tampered, stealthPadding = true) }.isFailure)
        // Authentic packet with same counter must still decrypt cleanly after forged packet rejection
        val dec2 = bob.decrypt(env2, stealthPadding = true)
        assertEquals("secret two", String(dec2, Charsets.UTF_8))
        // Stale/wrong epoch must be rejected
        assertTrue(runCatching { bob.decrypt(env2.copy(epoch = 99), stealthPadding = true) }.isFailure)

        // PCS epoch rekey advances epoch and allows fresh encrypted exchange
        val aliceNewKp = engine.generateEphemeralKeyPair()
        val bobNewKp = engine.generateEphemeralKeyPair()
        alice.rekeyEpoch(engine.encodePublicKey(bobNewKp.public), aliceNewKp)
        bob.rekeyEpoch(engine.encodePublicKey(aliceNewKp.public), bobNewKp)
        assertEquals(2, alice.currentEpoch)
        assertEquals(2, bob.currentEpoch)
        val envEpoch2 = alice.encrypt("post-compromise healed".toByteArray(Charsets.UTF_8), stealthPadding = true)
        val decEpoch2 = bob.decrypt(envEpoch2, stealthPadding = true)
        assertEquals("post-compromise healed", String(decEpoch2, Charsets.UTF_8))

        // Decentralized dual-signed KeyRotationProof round-trip & tamper detection
        val proof = engine.createKeyRotationProof(
            oldKeyPair = aliceKp,
            newKeyPair = aliceNewKp,
            reason = "scheduled_rotation",
            epoch = 2,
            issuedAtSec = 1_760_000_000L
        )
        assertTrue(proof.verify())
        val parsed = com.example.security.AegisProtocolEngine.KeyRotationProof.fromJsonString(proof.toJsonString())
        assertNotNull(parsed)
        assertTrue(parsed!!.verify())
        assertFalse(parsed.copy(reason = "forged_reason").verify())

        // Symmetric anti-MITM Safety Fingerprint
        val pkA = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        val pkB = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        assertEquals(
            engine.computeSafetyFingerprint(pkA, pkB),
            engine.computeSafetyFingerprint(pkB, pkA)
        )

        alice.wipe()
        bob.wipe()
    }

    @Test
    fun privacyAccessEngineWorks() {
        val self = "self_pk"
        val alice = "alice_pk"
        val bob = "bob_pk"
        val carol = "carol_pk"
        val contacts = setOf(alice, bob)

        var policy = com.example.privacy.PrivacyPolicy()

        // Self always allowed even when mode is NOBODY
        policy = policy.withRule(
            com.example.privacy.PrivacyResource.TAGS_CHANNELS,
            com.example.privacy.ResourceRule(mode = com.example.privacy.AudienceMode.NOBODY)
        )
        assertTrue(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.TAGS_CHANNELS, self, self))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.TAGS_CHANNELS, alice, self))

        // CONTACTS mode allows contacts and denies strangers
        policy = policy.withRule(
            com.example.privacy.PrivacyResource.PROFILE_PHOTO,
            com.example.privacy.ResourceRule(mode = com.example.privacy.AudienceMode.CONTACTS, excludedPubkeys = setOf(bob))
        )
        assertTrue(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.PROFILE_PHOTO, alice, self, contacts))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.PROFILE_PHOTO, bob, self, contacts))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.PROFILE_PHOTO, carol, self, contacts))

        // SPECIFIC_GROUPS + allow-list + explicit exclusion override
        policy = policy.withRule(
            com.example.privacy.PrivacyResource.CALLS_CONFERENCE,
            com.example.privacy.ResourceRule(
                mode = com.example.privacy.AudienceMode.SPECIFIC_GROUPS,
                allowedGroupIds = setOf("grp_vip"),
                includedPubkeys = setOf(carol),
                excludedPubkeys = setOf(bob)
            )
        )
        assertTrue(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.CALLS_CONFERENCE, alice, self, viewerGroupIds = setOf("grp_vip")))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.CALLS_CONFERENCE, alice, self, viewerGroupIds = setOf("grp_other")))
        assertTrue(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.CALLS_CONFERENCE, carol, self))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.CALLS_CONFERENCE, bob, self, viewerGroupIds = setOf("grp_vip")))

        // EXCEPT_LIST mode allows everyone except excluded pubkey
        policy = policy.withRule(
            com.example.privacy.PrivacyResource.STORIES,
            com.example.privacy.ResourceRule(mode = com.example.privacy.AudienceMode.EXCEPT_LIST, excludedPubkeys = setOf(bob))
        )
        assertTrue(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.STORIES, carol, self))
        assertFalse(com.example.privacy.PrivacyAccessEngine.canView(policy, com.example.privacy.PrivacyResource.STORIES, bob, self))

        // JSON round-trip preserves rules faithfully
        val decoded = com.example.privacy.PrivacyPolicy.fromJsonString(policy.toJsonString())
        assertEquals(policy.ruleFor(com.example.privacy.PrivacyResource.CALLS_CONFERENCE), decoded.ruleFor(com.example.privacy.PrivacyResource.CALLS_CONFERENCE))
        assertEquals(policy.ruleFor(com.example.privacy.PrivacyResource.STORIES), decoded.ruleFor(com.example.privacy.PrivacyResource.STORIES))
    }

    @Test
    fun entryQuizEngineWorks() {
        val qSingle = com.example.privacy.QuizQuestion(
            id = "q1",
            type = com.example.privacy.QuizQuestionType.SINGLE_CHOICE,
            prompt = "2 + 2 = ?",
            options = listOf("3", "4", "5"),
            correctIndices = setOf(1)
        )
        val qMulti = com.example.privacy.QuizQuestion(
            id = "q2",
            type = com.example.privacy.QuizQuestionType.MULTI_SELECT,
            prompt = "Pick primes",
            options = listOf("2", "3", "4"),
            correctIndices = setOf(0, 1)
        )
        val qText = com.example.privacy.QuizQuestion(
            id = "q3",
            type = com.example.privacy.QuizQuestionType.TEXT_SHORT,
            prompt = "Enter city",
            acceptedTextAnswers = listOf("کتاب")
        )
        val quiz = com.example.privacy.EntranceQuiz(
            id = "quiz_alpha",
            title = "Conference Gate",
            scope = com.example.privacy.QuizTargetScope.CONFERENCE,
            targetId = "conf_1",
            timeLimitSec = 60,
            passingScorePct = 100,
            cooldownSec = 30,
            questions = listOf(qSingle, qMulti, qText)
        )

        // Passing attempt (Arabic kaf/yeh normalized to Persian)
        val passRes = com.example.privacy.EntryQuizEngine.evaluateAttempt(
            quiz = quiz,
            responses = mapOf(
                "q1" to com.example.privacy.QuizResponse(selectedIndices = setOf(1)),
                "q2" to com.example.privacy.QuizResponse(selectedIndices = setOf(0, 1)),
                "q3" to com.example.privacy.QuizResponse(textAnswer = "كـتاب")
            ),
            timedOut = false,
            nowMs = 1_000L
        )
        assertTrue(passRes.passed)
        assertEquals(3, passRes.correctCount)
        assertEquals(100, passRes.scorePct)
        assertEquals(0L, passRes.retryAvailableAtMs)

        // Timeout fails even with correct answers and sets cooldown
        val timeoutRes = com.example.privacy.EntryQuizEngine.evaluateAttempt(
            quiz = quiz,
            responses = mapOf(
                "q1" to com.example.privacy.QuizResponse(selectedIndices = setOf(1)),
                "q2" to com.example.privacy.QuizResponse(selectedIndices = setOf(0, 1)),
                "q3" to com.example.privacy.QuizResponse(textAnswer = "کتاب")
            ),
            timedOut = true,
            nowMs = 10_000L
        )
        assertFalse(timeoutRes.passed)
        assertTrue(timeoutRes.timedOut)
        assertTrue(com.example.privacy.EntryQuizEngine.isCoolingDown(timeoutRes.retryAvailableAtMs, nowMs = 20_000L))
        assertFalse(com.example.privacy.EntryQuizEngine.isCoolingDown(timeoutRes.retryAvailableAtMs, nowMs = 45_000L))

        // JSON round-trip preserves quiz structure
        val parsed = com.example.privacy.EntranceQuiz.fromJsonString(quiz.toJsonString())
        assertNotNull(parsed)
        assertEquals(quiz.title, parsed!!.title)
        assertEquals(quiz.questions.size, parsed.questions.size)
        assertEquals(quiz.scope, parsed.scope)
    }

    @Test
    fun notificationPrefsAndBadgesWork() {
        val now = 1_700_000_000_000L
        var prefs = com.example.notify.NotificationPreferences()

        // Default unmuted
        assertFalse(prefs.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM).isMutedNow(now))

        // Mute 1 hour expires after 1 hour
        prefs = prefs.withMute(com.example.notify.NotifyCategory.GROUP_CHAT, com.example.notify.MuteMode.MUTE_1H, now)
        assertTrue(prefs.forCategory(com.example.notify.NotifyCategory.GROUP_CHAT).isMutedNow(now + 60_000L))
        assertFalse(prefs.forCategory(com.example.notify.NotifyCategory.GROUP_CHAT).isMutedNow(now + 3_700_000L))

        // Mute forever stays muted
        prefs = prefs.withMute(com.example.notify.NotifyCategory.NEW_TAG, com.example.notify.MuteMode.MUTE_FOREVER, now)
        assertTrue(prefs.forCategory(com.example.notify.NotifyCategory.NEW_TAG).isMutedNow(now + 10_000_000_000L))

        // Distinct channel IDs & JSON round-trip
        prefs = prefs.withCategory(
            com.example.notify.NotifyCategory.PRIVATE_DM,
            prefs.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM).copy(
                sound = com.example.notify.SoundPreset.URGENT_RING,
                vibration = com.example.notify.VibrationPreset.PULSE,
                badgeColor = com.example.notify.BadgeColor.MAGENTA
            )
        )
        val cid1 = com.example.notify.MariagramNotificationManager.channelId(
            com.example.notify.NotifyCategory.PRIVATE_DM,
            prefs.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM)
        )
        val cid2 = com.example.notify.MariagramNotificationManager.channelId(
            com.example.notify.NotifyCategory.GROUP_CHAT,
            prefs.forCategory(com.example.notify.NotifyCategory.GROUP_CHAT)
        )
        assertTrue(cid1 != cid2)

        val decoded = com.example.notify.NotificationPreferences.fromJsonString(prefs.toJsonString())
        assertEquals(com.example.notify.SoundPreset.URGENT_RING, decoded.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM).sound)
        assertEquals(com.example.notify.BadgeColor.MAGENTA, decoded.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM).badgeColor)
        assertEquals(com.example.notify.VibrationPreset.PULSE, decoded.forCategory(com.example.notify.NotifyCategory.PRIVATE_DM).vibration)

        // Badge summary aggregation
        val badges = com.example.notify.BadgeSummary(dmCount = 2, groupCount = 3, tagCount = 1, callCount = 0, quizCount = 1)
        assertEquals(7, badges.totalActive)
        assertTrue(badges.hasAnyAlert)
        assertFalse(com.example.notify.BadgeSummary().hasAnyAlert)
    }

    @Test
    fun sandboxSelfTestAndMultiAccountVaultWork() = runBlocking {
        // 1. Multi-account vault codec supports unlimited accounts, upsert, switching, and safe removal
        val s1 = com.example.nostr.NostrCrypto.generateSecretKeyHex()
        val p1 = com.example.nostr.NostrCrypto.derivePublicKeyHex(s1)!!
        val s2 = com.example.nostr.NostrCrypto.generateSecretKeyHex()
        val p2 = com.example.nostr.NostrCrypto.derivePublicKeyHex(s2)!!
        val s3 = com.example.nostr.NostrCrypto.generateSecretKeyHex()
        val p3 = com.example.nostr.NostrCrypto.derivePublicKeyHex(s3)!!

        var vault = emptyList<com.example.nostr.SavedAccount>()
        vault = com.example.nostr.AccountVaultCodec.upsert(vault, com.example.nostr.SavedAccount(p1, s1, "First", "first_id"))
        vault = com.example.nostr.AccountVaultCodec.upsert(vault, com.example.nostr.SavedAccount(p2, s2, "Second", "second_id"))
        vault = com.example.nostr.AccountVaultCodec.upsert(vault, com.example.nostr.SavedAccount(p3, s3, "Third", "third_id"))
        // Upsert updates metadata without duplicating
        vault = com.example.nostr.AccountVaultCodec.upsert(vault, com.example.nostr.SavedAccount(p2, s2, "Second Updated", ""))
        val decoded = com.example.nostr.AccountVaultCodec.decode(com.example.nostr.AccountVaultCodec.encode(vault))
        assertEquals(3, decoded.size)
        assertEquals("Second Updated", decoded.first { it.pubkey == p2 }.displayName)
        assertEquals("second_id", decoded.first { it.pubkey == p2 }.username)
        val afterDrop = com.example.nostr.AccountVaultCodec.remove(decoded, p1)
        assertEquals(2, afterDrop.size)
        assertTrue(afterDrop.none { it.pubkey == p1 })

        // 2. Full AppSelfTestEngine sandbox lifecycle finishes with zero failures and zero residue
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val report = com.example.diagnostics.AppSelfTestEngine.runFullSelfTest(
            context = ctx,
            snapshot = com.example.diagnostics.SelfTestSnapshot(
                selfPubkey = p1,
                appLanguage = "fa",
                darkTheme = true,
                dialogsCount = 0,
                profilesCount = 0,
                contactsCount = 0,
                botsCount = 0,
                strictMariagramOnly = true
            )
        )
        val nonPermFailures = report.checks.filter { it.id != "permissions" && it.status == com.example.diagnostics.DiagStatus.FAIL }
        assertEquals("Sandbox checks had failures: ${report.formatForSharing()}", 0, nonPermFailures.size)
        assertTrue(report.checks.any { it.id == "sandbox_ids" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_accounts" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_groups_privacy" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_audio_first_call" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_quiz_live" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_notifications" && it.status == com.example.diagnostics.DiagStatus.PASS })
        assertTrue(report.checks.any { it.id == "sandbox_cleanup" && it.status == com.example.diagnostics.DiagStatus.PASS })
    }

    @Test
    fun expandedAvatarStudioSerializationPresetsAndPosesWork() {
        // 1. Backward compatibility with legacy avatar JSON (no vehicle/vColor/backdrop)
        val legacyJson = """{"sex":"MALE","h":1.05,"w":1.12,"skin":2,"hair":"SPIKY","hairColor":0,"eyes":"NORMAL","brows":"NORMAL","nose":"BUTTON","mouth":"GRIN","beard":"HANDLEBAR","top":"HOODIE","bottom":"JEANS","shoes":"SNEAKERS","oc1":0,"oc2":4,"eyewear":"NONE","hat":"NONE","prop":"NONE","pose":"CHILL"}"""
        val legacy = com.example.avatar.AvatarConfig.fromJsonString(legacyJson)
        assertNotNull(legacy)
        assertEquals(com.example.avatar.VehicleStyle.NONE, legacy!!.vehicle)
        assertEquals(com.example.avatar.AvatarBackdrop.NONE, legacy.backdrop)
        assertEquals(0, legacy.vehicleColorIndex)
        assertEquals(com.example.avatar.FacialHairStyle.HANDLEBAR, legacy.facialHair)

        // 2. Full round-trip of all new classic/nostalgic Iranian fields
        val rich = com.example.avatar.AvatarConfig(
            sex = com.example.avatar.AvatarSex.MALE,
            hairStyle = com.example.avatar.HairStyle.DISCO_AFRO,
            hairColorIndex = 6,
            eyeStyle = com.example.avatar.EyeStyle.SMUG_HALF,
            eyebrowStyle = com.example.avatar.EyebrowStyle.CLASSIC_THICK,
            noseStyle = com.example.avatar.NoseStyle.AQUILINE,
            mouthStyle = com.example.avatar.MouthStyle.LAUGH_WIDE,
            facialHair = com.example.avatar.FacialHairStyle.CHAHO_CURL,
            topStyle = com.example.avatar.TopStyle.EMBROIDERED_SHIRT,
            bottomStyle = com.example.avatar.BottomStyle.BELL_BOTTOMS,
            shoeStyle = com.example.avatar.ShoeStyle.LOAFERS,
            eyewear = com.example.avatar.EyewearStyle.AVIATOR_CLASSIC,
            hat = com.example.avatar.HatStyle.FLAT_CAP,
            handProp = com.example.avatar.HandPropStyle.TEA_GLASS,
            pose = com.example.avatar.AvatarPose.LEAN_CAR,
            vehicle = com.example.avatar.VehicleStyle.PEYKAN_CLASSIC,
            vehicleColorIndex = 3,
            backdrop = com.example.avatar.AvatarBackdrop.SUNSET_STREET
        )
        val roundTripped = com.example.avatar.AvatarConfig.fromJsonString(rich.toJsonString())
        assertEquals(rich, roundTripped)

        // 3. Every preset round-trips cleanly and stays within palette bounds
        assertTrue(com.example.avatar.AvatarConfig.presets.size >= 8)
        com.example.avatar.AvatarConfig.presets.forEach { preset ->
            val p = preset.config
            assertTrue(p.skinIndex in com.example.avatar.AvatarPalettes.skinTones.indices)
            assertTrue(p.hairColorIndex in com.example.avatar.AvatarPalettes.hairColors.indices)
            assertTrue(p.outfitPrimaryIndex in com.example.avatar.AvatarPalettes.outfitColors.indices)
            assertTrue(p.outfitAccentIndex in com.example.avatar.AvatarPalettes.outfitColors.indices)
            assertTrue(p.vehicleColorIndex in com.example.avatar.AvatarPalettes.vehicleColors.indices)
            assertEquals(p, com.example.avatar.AvatarConfig.fromJsonString(p.toJsonString()))
        }

        // 4. Every AvatarPose maps cleanly to an AnimatedStickerId
        com.example.avatar.AvatarPose.entries.forEach { pose ->
            assertNotNull(com.example.avatar.AnimatedStickerId.fromName(null, pose))
        }

        // 5. Randomizer keeps female configs free of mustaches/beards
        repeat(40) {
            val r = com.example.avatar.AvatarConfig.randomize()
            if (r.sex == com.example.avatar.AvatarSex.FEMALE) {
                assertEquals(com.example.avatar.FacialHairStyle.NONE, r.facialHair)
            }
            assertTrue(r.vehicleColorIndex in com.example.avatar.AvatarPalettes.vehicleColors.indices)
        }

        // 6. Sticker pack includes new Rides & Classic categories, round-trips every sticker, and matches smart search
        assertTrue(com.example.avatar.AnimatedStickerId.entries.size >= 46)
        assertTrue(com.example.avatar.AnimatedStickerId.entries.any { it.category == com.example.avatar.StickerCategory.RIDES })
        assertTrue(com.example.avatar.AnimatedStickerId.entries.any { it.category == com.example.avatar.StickerCategory.CLASSIC })
        com.example.avatar.AnimatedStickerId.entries.forEach { stk ->
            assertEquals(stk, com.example.avatar.AnimatedStickerId.fromName(stk.name))
        }
        assertTrue(com.example.avatar.SmartEmojiStickerEngine.suggest("پیکان کلاسیک").suggestedStickers.contains(com.example.avatar.AnimatedStickerId.PEYKAN_CHILL))
        assertTrue(com.example.avatar.SmartEmojiStickerEngine.suggest("نیسان آبی").suggestedStickers.contains(com.example.avatar.AnimatedStickerId.ZAMYAD_BOSS))
        assertTrue(com.example.avatar.SmartEmojiStickerEngine.suggest("استکان چای").suggestedStickers.contains(com.example.avatar.AnimatedStickerId.TEA_TIME))
        assertTrue(com.example.avatar.SmartEmojiStickerEngine.suggest("تخته نرد").suggestedStickers.contains(com.example.avatar.AnimatedStickerId.BACKGAMMON_GG))
        assertTrue(com.example.avatar.SmartEmojiStickerEngine.suggest("وسپا").suggestedStickers.contains(com.example.avatar.AnimatedStickerId.VESPA_CHIC))
        assertTrue(com.example.avatar.AvatarEmojiTwinEngine.curatedEntries.any { it.category == com.example.avatar.EmojiTwinCategory.CLASSIC && it.emoji == "🍵" })
        assertTrue(com.example.avatar.AvatarEmojiTwinEngine.curatedEntries.any { it.category == com.example.avatar.EmojiTwinCategory.CLASSIC && it.emoji == "🚗" })
    }

    @Test
    fun realStickerAnimationAndFaceEffectsWork() {
        // 1. Legacy JSON without faceFx defaults cleanly to FaceEffectStyle.NONE
        val legacyJson = """{"sex":"MALE","hair":"CLASSIC","hairC":0,"eye":"NORMAL","brow":"NORMAL","nose":"CLASSIC","mouth":"GRIN","facial":"HANDLEBAR"}"""
        val legacy = com.example.avatar.AvatarConfig.fromJsonString(legacyJson)
        assertNotNull(legacy)
        assertEquals(com.example.avatar.FaceEffectStyle.NONE, legacy!!.faceEffect)

        // 2. Every FaceEffectStyle round-trips through JSON cleanly (19 objects including NONE)
        assertEquals(19, com.example.avatar.FaceEffectStyle.entries.size)
        com.example.avatar.FaceEffectStyle.entries.forEach { fx ->
            val cfg = com.example.avatar.AvatarConfig(faceEffect = fx)
            val parsed = com.example.avatar.AvatarConfig.fromJsonString(cfg.toJsonString())
            assertEquals(fx, parsed?.faceEffect)
        }

        // 3. Wave animates elbow/shoulder/head dynamically across phases
        val wave0 = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.WAVE, 0.0f)
        val wave25 = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.WAVE, 0.25f)
        val wave62 = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.WAVE, 0.625f)
        assertTrue(wave25.leftArmUpperDelta != wave0.leftArmUpperDelta)
        assertTrue(wave62.leftArmLowerDelta != wave0.leftArmLowerDelta)
        assertTrue(wave25.headTiltDelta != wave0.headTiltDelta)
        assertEquals(com.example.avatar.MouthStyle.LAUGH_WIDE, wave25.mouthOverride)

        // 4. Laugh drives tears + sleepy eyes + shaking torso/head + squash-stretch & blush
        val laugh = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.LAUGH, 0.125f)
        assertEquals(com.example.avatar.FaceEffectStyle.LAUGH_TEARS, laugh.fxOverlay)
        assertEquals(com.example.avatar.EyeStyle.SLEEPY, laugh.eyeOverride)
        assertTrue(laugh.torsoTiltDelta != 0f && laugh.headTiltDelta != 0f)
        assertTrue(laugh.squashX > 1f && laugh.squashY < 1f && laugh.blushBoost > 0f)

        val hypeAir = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.HYPE, 0.25f)
        assertTrue(hypeAir.squashY > 1f && hypeAir.squashX < 1f)

        // 5. Tea sipping lifts right arm toward mouth with steam
        val teaSip = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.TEA_TIME, 0.25f)
        assertTrue(teaSip.rightArmUpperDelta < -20f)
        assertTrue(teaSip.rightArmLowerDelta < -20f)
        assertEquals(com.example.avatar.FaceEffectStyle.STEAM_PUFF, teaSip.fxOverlay)

        // 6. Kick party bends and raises right leg
        val kick = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.KICK_PARTY, 0.25f)
        assertTrue(kick.rightLegUpperDelta < -20f)
        assertTrue(kick.rightLegLowerDelta < -10f)

        // 7. Freeze renders snow frost and shiver motion
        val freeze = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.FREEZE, 0.05f)
        assertEquals(com.example.avatar.FaceEffectStyle.SNOW_FROST, freeze.fxOverlay)
        assertTrue(freeze.bodyBobX != 0f)

        // 8. Vehicles spin wheels, bounce suspension, and emit exhaust (except bicycle)
        val peykan = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.PEYKAN_CHILL, 0.25f)
        assertTrue(peykan.wheelSpinRad > 0f)
        assertTrue(peykan.showExhaustPuff)
        assertTrue(peykan.vehicleBounceY < 0f)
        val bike = com.example.avatar.computeStickerAnimFrame(com.example.avatar.AnimatedStickerId.BIKE_RIDE, 0.25f)
        assertTrue(bike.wheelSpinRad > 0f)
        assertFalse(bike.showExhaustPuff)

        // 9. Every single sticker drives genuine internal joint/head/expression motion across phase
        val samplePhases = listOf(0.0f, 0.125f, 0.25f, 0.375f, 0.625f, 0.86f)
        com.example.avatar.AnimatedStickerId.entries.forEach { sticker ->
            val frames = samplePhases.map { com.example.avatar.computeStickerAnimFrame(sticker, it) }
            val hasInternalMotion = frames.any { f ->
                f.leftArmUpperDelta != 0f ||
                    f.leftArmLowerDelta != 0f ||
                    f.rightArmUpperDelta != 0f ||
                    f.rightArmLowerDelta != 0f ||
                    f.leftLegUpperDelta != 0f ||
                    f.rightLegUpperDelta != 0f ||
                    f.torsoTiltDelta != 0f ||
                    f.headTiltDelta != 0f ||
                    f.headNodY != 0f ||
                    f.eyeBlink > 0f ||
                    f.wheelSpinRad != 0f
            }
            assertTrue("Expected real skeletal/facial motion for $sticker", hasInternalMotion)
        }
    }

    @Test
    fun auraEngineProgressionAndAntiSpam() {
        // 1. Fresh inactive user starts completely invisible (NONE belt, 0 XP)
        val fresh = com.example.aura.AuraEngine.compute(
            pubkey = "a".repeat(64),
            input = com.example.aura.AuraInput()
        )
        assertEquals(0, fresh.totalXp)
        assertEquals(com.example.aura.AuraBelt.NONE, fresh.belt)
        assertTrue(fresh.completedQuestIds.isEmpty())

        // 2. Belt thresholds climb strictly from NONE to COSMIC_PRISM
        val thresholds = com.example.aura.AuraBelt.entries.map { it.minXp }
        for (i in 1 until thresholds.size) {
            assertTrue("Belt threshold must strictly increase", thresholds[i] > thresholds[i - 1])
        }
        assertEquals(com.example.aura.AuraBelt.WHITE, com.example.aura.AuraBelt.forXp(10))
        assertEquals(com.example.aura.AuraBelt.WHITE, com.example.aura.AuraBelt.forXp(399))
        assertEquals(com.example.aura.AuraBelt.YELLOW, com.example.aura.AuraBelt.forXp(400))
        assertEquals(com.example.aura.AuraBelt.GREEN, com.example.aura.AuraBelt.forXp(1000))
        assertEquals(com.example.aura.AuraBelt.BLUE, com.example.aura.AuraBelt.forXp(1900))
        assertEquals(com.example.aura.AuraBelt.RED, com.example.aura.AuraBelt.forXp(3100))
        assertEquals(com.example.aura.AuraBelt.BLACK_DAN_1, com.example.aura.AuraBelt.forXp(4600))
        assertEquals(com.example.aura.AuraBelt.BLACK_DAN_5, com.example.aura.AuraBelt.forXp(8800))
        assertEquals(com.example.aura.AuraBelt.GOLDEN_GRANDMASTER, com.example.aura.AuraBelt.forXp(11500))
        assertEquals(com.example.aura.AuraBelt.COSMIC_PRISM, com.example.aura.AuraBelt.forXp(15000))

        // 2a. Day-1 onboarding user completing name, bio, handle, avatar, backup, 1st message, contact & group stays in WHITE belt
        val dayOneUser = com.example.aura.AuraEngine.compute(
            pubkey = "d".repeat(64),
            input = com.example.aura.AuraInput(
                hasName = true,
                hasBio = true,
                hasUsername = true,
                hasCustomAvatar = true,
                nsecBackedUp = true,
                messagesSent = 1,
                contactsCount = 1,
                groupsJoined = 1
            )
        )
        assertEquals(
            "Day-1 onboarding (${dayOneUser.totalXp} XP) must remain in White Belt so users see and linger in it",
            com.example.aura.AuraBelt.WHITE,
            dayOneUser.belt
        )

        // 2b. Verify top legendary rank (Cosmic Prism) is mathematically reachable with generous headroom
        assertTrue(
            "TOTAL_MAX_XP (${com.example.aura.AuraEngine.TOTAL_MAX_XP}) must exceed COSMIC_PRISM (${com.example.aura.AuraBelt.COSMIC_PRISM.minXp})",
            com.example.aura.AuraEngine.TOTAL_MAX_XP > com.example.aura.AuraBelt.COSMIC_PRISM.minXp
        )
        val recommended = com.example.aura.AuraEngine.nextRecommendedQuest(emptySet())
        assertEquals(com.example.aura.AuraQuest.COMPLETE_NAME_BIO, recommended)

        // 3. Anti-spam: spamming 500 messages alone cannot even reach Red Belt or outscore a trusted active member
        val spammer = com.example.aura.AuraEngine.compute(
            pubkey = "b".repeat(64),
            input = com.example.aura.AuraInput(messagesSent = 500)
        )
        assertTrue(
            "Pure spammer (${spammer.belt}) must stay below Red Belt",
            spammer.belt.ordinal < com.example.aura.AuraBelt.RED.ordinal
        )
        val trustedMember = com.example.aura.AuraEngine.compute(
            pubkey = "c".repeat(64),
            input = com.example.aura.AuraInput(
                hasName = true,
                hasBio = true,
                hasUsername = true,
                hasCustomAvatar = true,
                messagesSent = 30,
                profileLikesReceived = 15,
                storyLikesReceived = 10,
                storiesPosted = 5,
                groupsJoined = 2,
                contactsCount = 4,
                accountAgeDays = 30,
                streakDays = 7,
                nsecBackedUp = true
            )
        )
        assertTrue(
            "Trusted active member (${trustedMember.totalXp}) must outscore spammer (${spammer.totalXp})",
            trustedMember.totalXp > spammer.totalXp * 2
        )
        assertTrue(trustedMember.completedQuestIds.contains(com.example.aura.AuraQuest.BACKUP_NSEC.id))
        assertTrue(trustedMember.completedQuestIds.contains(com.example.aura.AuraQuest.SOCIAL_STAR.id))
        assertTrue(trustedMember.completedQuestIds.contains(com.example.aura.AuraQuest.CONVERSATION_PRO.id))
        assertTrue(trustedMember.completedQuestIds.contains(com.example.aura.AuraQuest.KEEP_STREAK_7.id))
    }

    @Test
    fun brandNewSignupStartsAtStrictZeroXp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(context)
        db.profileDao().deleteAll()
        db.groupDao().deleteAll()
        db.messageDao().deleteAll()
        db.storyDao().deleteAll()
        db.botAppDao().deleteAll()
        db.kvDao().deleteAll()

        val repo = NostrRepository(context)
        val selfPub = "1".repeat(64)
        val defaultAvatar = com.example.avatar.AvatarConfig.fromSeed(selfPub).toJsonString()
        // Mirror exact defaults created during a fresh signup
        db.profileDao().upsert(
            com.example.data.ProfileEntity(
                pubkey = selfPub,
                avatarJson = defaultAvatar,
                inboxRelaysJson = "[\"wss://relay.damus.io\"]",
                isMariagramUser = true
            )
        )
        repo.ensureStarterBots()
        assertTrue(db.botAppDao().getAll().any { it.botId.startsWith("preset_") })

        val selfField = NostrRepository::class.java.getDeclaredField("_selfPubkey")
        selfField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (selfField.get(repo) as kotlinx.coroutines.flow.MutableStateFlow<String?>).value = selfPub
        val nsecField = NostrRepository::class.java.getDeclaredField("_nsecBackedUp")
        nsecField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (nsecField.get(repo) as kotlinx.coroutines.flow.MutableStateFlow<Boolean>).value = false

        val now = com.example.nostr.NostrEvent.unixNow()
        com.example.aura.AuraStore.init(context)
        com.example.aura.AuraStore.recordAppActive(selfPub, now, context)
        repo.refreshAuraSnapshots()

        val snap = com.example.aura.AuraStore.snapshotFor(selfPub)
        assertNotNull(snap)
        assertEquals(0, snap!!.breakdown.communityXp)
        assertEquals(0, snap.breakdown.identityXp)
        assertEquals(0, snap.breakdown.streakXp)
        assertEquals(0, snap.breakdown.securityXp)
        assertEquals(0, snap.breakdown.questsXp)
        assertEquals(0, snap.totalXp)
        assertEquals(com.example.aura.AuraBelt.NONE, snap.belt)
        assertTrue(snap.completedQuestIds.isEmpty())

        // Returning the NEXT day activates streak = 2 (earned!)
        com.example.aura.AuraStore.recordAppActive(selfPub, now + 86_400L, context)
        assertEquals(2, com.example.aura.AuraStore.getStreakDays(selfPub))
        com.example.aura.AuraStore.clearSession()
    }

    @Test
    fun clearingProfileAndGroupTagsRemovesStoredTags() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(context)
        db.profileDao().deleteAll()
        db.groupDao().deleteAll()

        val repo = NostrRepository(context)
        val selfPub = "a".repeat(64)
        val selfField = NostrRepository::class.java.getDeclaredField("_selfPubkey")
        selfField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (selfField.get(repo) as kotlinx.coroutines.flow.MutableStateFlow<String?>).value = selfPub

        // 1) Profile has tags -> Kind 0 with explicit empty mariagram_tags clears them
        db.profileDao().upsert(
            com.example.data.ProfileEntity(
                pubkey = selfPub,
                name = "Ali",
                tags = "nostr,bitcoin",
                updatedAt = 100L,
                isMariagramUser = true
            )
        )
        val clearedContent = """{"name":"Ali","about":"bio","mariagram_tags":[],"mariagram_network":true}"""
        val clearedProfileEvt = NostrEvent(
            id = "prof_clear_tags",
            pubkey = selfPub,
            createdAt = 200L,
            kind = 0,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)),
                pubkey = selfPub,
                kind = 0,
                createdAt = 200L,
                scopeKey = "",
                content = clearedContent
            ),
            content = clearedContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("self", clearedProfileEvt)
        assertEquals("", db.profileDao().getByPubkey(selfPub)?.tags)

        // 2) Group updateGroupMetadata with empty tagsRaw clears existing tags
        val relay = "wss://groups.0xchat.com"
        val groupId = "clear_tags_grp"
        val chatKey = NostrRepository.groupChatKey(relay, groupId)
        db.groupDao().upsert(
            GroupEntity(
                chatKey = chatKey,
                relay = relay,
                groupId = groupId,
                name = "Test Group",
                ownerPubkey = selfPub,
                isJoined = true,
                tags = "tech,nostr",
                isMariagramGroup = true
            )
        )
        repo.updateGroupSettings(
            chatKey = chatKey,
            name = "Test Group",
            about = "Updated",
            isBroadcastOnly = false,
            slowModeSec = 0,
            canSendMedia = true,
            canSendLinks = true,
            canAddMembers = true,
            antiSpamEnabled = true,
            blockedWords = "",
            tagsRaw = ""
        )
        assertEquals("", db.groupDao().getByKey(chatKey)?.tags)

        // 3) Incoming Kind 39000 with explicit empty mariagram_tags clears stored group tags
        db.groupDao().upsert(db.groupDao().getByKey(chatKey)!!.copy(tags = "oldtag,secondtag"))
        val clearedGroupEvt = NostrEvent(
            id = "grp_clear_tags_39000",
            pubkey = selfPub,
            createdAt = 300L,
            kind = 39000,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("d", groupId),
                    listOf("name", "Test Group"),
                    listOf("mariagram_tags", "[]"),
                    listOf("t", NostrRepository.MARIAGRAM_NETWORK_TAG)
                ),
                pubkey = selfPub,
                kind = 39000,
                createdAt = 300L,
                scopeKey = groupId,
                content = ""
            ),
            content = "",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("groups:$relay", clearedGroupEvt)
        assertEquals("", db.groupDao().getByKey(chatKey)?.tags)

        // 4) Incoming directory card Kind 30078 with explicit empty tags array clears stored group tags
        db.groupDao().upsert(db.groupDao().getByKey(chatKey)!!.copy(tags = "dirtag"))
        val dirContent = """{"name":"Test Group","about":"Updated","relay":"$relay","groupId":"$groupId","tags":[]}"""
        val clearedDirEvt = NostrEvent(
            id = "grp_clear_tags_dir",
            pubkey = selfPub,
            createdAt = 400L,
            kind = NostrRepository.DIRECTORY_KIND,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("d", "mariagram:dir:$groupId"),
                    listOf("t", NostrRepository.DIRECTORY_TAG)
                ),
                pubkey = selfPub,
                kind = NostrRepository.DIRECTORY_KIND,
                createdAt = 400L,
                scopeKey = "mariagram:dir:$groupId",
                content = dirContent
            ),
            content = dirContent,
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("directory:global", clearedDirEvt)
        assertEquals("", db.groupDao().getByKey(chatKey)?.tags)
    }

    @Test
    fun relayBackoffCapGroupFallbackAndCallIceSpecsAreValid() {
        // Capped backoff never reaches 32s-64s dead zones on flaky links
        for (attempt in 1..10) {
            val delayMs = com.example.nostr.RelayPool.computeReconnectDelayMs(attempt, jitterMs = 0L)
            assertTrue("Backoff exceeded cap at attempt $attempt: $delayMs", delayMs in 2000L..12_000L)
        }
        assertEquals(12_000L, com.example.nostr.RelayPool.computeReconnectDelayMs(8, jitterMs = 0L))

        // Group target relays include the primary group relay first plus deduplicated fallbacks
        val targets = NostrRepository.resolveGroupTargetRelays(
            groupRelay = "wss://groups.0xchat.com/",
            activeRelays = listOf("wss://nos.lol", "wss://groups.0xchat.com", "wss://relay.damus.io")
        )
        assertEquals(
            listOf("wss://groups.0xchat.com", "wss://nos.lol", "wss://relay.damus.io"),
            targets
        )

        // ICE specs prioritize TLS/TCP port 443 TURN relays and every URL passes validation
        val specs = com.example.call.IceServerProvider.buildIceServerSpecs(com.example.call.TurnConfig())
        assertTrue(specs.isNotEmpty())
        assertTrue(specs.first().isTurn)
        assertTrue(specs.first().url.startsWith("turns:") && specs.first().url.contains(":443"))
        assertTrue(specs.all { com.example.call.IceServerProvider.sanitizeIceServerUrl(it.url) != null })
        assertTrue(specs.count { it.isTurn } >= 5)
        assertTrue(specs.count { !it.isTurn } >= 8)

        // CallSignal supports OFFER round-trip for mid-call renegotiation & ICE restarts
        val offerSig = com.example.call.CallSignal(
            callId = "call_42",
            type = com.example.call.CallSignalType.OFFER,
            sdp = "v=0\r\no=- 123 2 IN IP4 127.0.0.1",
            isVideo = true
        )
        val parsed = com.example.call.CallSignal.fromJsonString(offerSig.toJsonString())
        assertNotNull(parsed)
        assertEquals(com.example.call.CallSignalType.OFFER, parsed!!.type)
        assertEquals("call_42", parsed.callId)
        assertEquals(true, parsed.isVideo)
        assertEquals("v=0\r\no=- 123 2 IN IP4 127.0.0.1", parsed.sdp)
    }

    @Test
    fun notificationGatingAndDeterministicIds() {
        val now = 1_750_000_000L
        val dmKey = "dm:alice"
        val otherKey = "dm:bob"

        assertFalse(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = true, isQuarantined = false, isMuted = false,
                isForeground = false, activeDialogKey = null, dialogKey = dmKey,
                eventTimestampSec = now, nowSec = now
            )
        )
        assertFalse(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = true, isMuted = false,
                isForeground = false, activeDialogKey = null, dialogKey = dmKey,
                eventTimestampSec = now, nowSec = now
            )
        )
        assertFalse(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = false, isMuted = true,
                isForeground = false, activeDialogKey = null, dialogKey = dmKey,
                eventTimestampSec = now, nowSec = now
            )
        )
        assertFalse(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = false, isMuted = false,
                isForeground = true, activeDialogKey = dmKey, dialogKey = dmKey,
                eventTimestampSec = now, nowSec = now
            )
        )
        assertFalse(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = false, isMuted = false,
                isForeground = false, activeDialogKey = null, dialogKey = dmKey,
                eventTimestampSec = now - (6L * 3600L) - 1L, nowSec = now
            )
        )

        assertTrue(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = false, isMuted = false,
                isForeground = false, activeDialogKey = dmKey, dialogKey = dmKey,
                eventTimestampSec = now - 60L, nowSec = now
            )
        )
        assertTrue(
            com.example.notify.MariagramNotificationManager.shouldNotifyIncomingEvent(
                isOutgoing = false, isQuarantined = false, isMuted = false,
                isForeground = true, activeDialogKey = otherKey, dialogKey = dmKey,
                eventTimestampSec = now, nowSec = now
            )
        )

        val id1 = com.example.notify.MariagramNotificationManager.dialogNotificationId(dmKey)
        val id2 = com.example.notify.MariagramNotificationManager.dialogNotificationId(dmKey)
        val rxnId = com.example.notify.MariagramNotificationManager.dialogNotificationId("rxn:$dmKey")
        assertEquals(id1, id2)
        assertTrue(id1 >= 3000)
        assertTrue(rxnId >= 3000)
        assertTrue(id1 != rxnId)
    }

    @Test
    fun reactionMutationDeduplicatesAndRemovesAndSyncsGroupEdits() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MariagramDatabase.getInstance(context)
        db.profileDao().deleteAll()
        db.groupDao().deleteAll()
        db.messageDao().deleteAll()
        db.kvDao().put(com.example.data.KvEntity("rxn_ledger_v1", "{}"))

        val repo = NostrRepository(context)
        val selfPub = "c".repeat(64)
        val selfField = NostrRepository::class.java.getDeclaredField("_selfPubkey")
        selfField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (selfField.get(repo) as kotlinx.coroutines.flow.MutableStateFlow<String?>).value = selfPub

        val targetId = "msg_rxn_target_1"
        val relay = "wss://groups.0xchat.com"
        val groupId = "rxn_sync_grp"
        val chatKey = NostrRepository.groupChatKey(relay, groupId)
        val alice = "a".repeat(64)
        val bob = "b".repeat(64)

        db.groupDao().upsert(
            GroupEntity(
                chatKey = chatKey,
                relay = relay,
                groupId = groupId,
                name = "Sync Group",
                ownerPubkey = selfPub,
                isJoined = true,
                isMariagramGroup = true
            )
        )
        db.messageDao().insertIgnore(
            MessageEntity(
                eventId = targetId,
                dialogKey = chatKey,
                senderPubkey = alice,
                isOutgoing = false,
                dateSec = 1_750_000_000L,
                text = "Original text"
            )
        )

        // First add mutates and sets count to 1
        assertTrue(repo.applyReactionMutation(targetId, alice, "❤️", add = true))
        assertEquals(1, org.json.JSONObject(db.messageDao().getByEventId(targetId)!!.reactionsJson!!).getInt("❤️"))

        // Replaying the exact same (target, sender, emoji) is a no-op
        assertFalse(repo.applyReactionMutation(targetId, alice, "❤️", add = true))
        assertEquals(1, org.json.JSONObject(db.messageDao().getByEventId(targetId)!!.reactionsJson!!).getInt("❤️"))

        // Distinct sender raises count to 2
        assertTrue(repo.applyReactionMutation(targetId, bob, "❤️", add = true))
        assertEquals(2, org.json.JSONObject(db.messageDao().getByEventId(targetId)!!.reactionsJson!!).getInt("❤️"))

        // Removing alice drops count to 1; removing again is a no-op
        assertTrue(repo.applyReactionMutation(targetId, alice, "❤️", add = false))
        assertFalse(repo.applyReactionMutation(targetId, alice, "❤️", add = false))
        assertEquals(1, org.json.JSONObject(db.messageDao().getByEventId(targetId)!!.reactionsJson!!).getInt("❤️"))

        // Removing last sender clears reactionsJson to null
        assertTrue(repo.applyReactionMutation(targetId, bob, "❤️", add = false))
        assertNull(db.messageDao().getByEventId(targetId)!!.reactionsJson)

        // Re-adding after full removal works cleanly
        assertTrue(repo.applyReactionMutation(targetId, alice, "🔥", add = true))
        assertEquals(1, org.json.JSONObject(db.messageDao().getByEventId(targetId)!!.reactionsJson!!).getInt("🔥"))

        // Group edit event updates the original message instead of inserting a duplicate
        val editEvt = NostrEvent(
            id = "grp_edit_evt_1",
            pubkey = alice,
            createdAt = 1_750_000_010L,
            kind = 9,
            tags = MariagramEnvelope.attachPublicProof(
                tags = listOf(
                    listOf("h", groupId),
                    listOf("e", targetId, relay, "edit")
                ),
                pubkey = alice,
                kind = 9,
                createdAt = 1_750_000_010L,
                scopeKey = groupId,
                content = "Edited text"
            ),
            content = "Edited text",
            sig = "0".repeat(128)
        )
        repo.processIncomingEvent("groups:$relay", editEvt)
        assertEquals("Edited text", db.messageDao().getByEventId(targetId)?.text)
        assertNull(db.messageDao().getByEventId("grp_edit_evt_1"))
    }
}



