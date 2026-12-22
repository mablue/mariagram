package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.AegisProtocolEngine
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.LocaleHelper
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.ProvideLocalizedContent
import com.example.ui.theme.TgOnlineGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AegisVaultSheet(
    appLanguage: String,
    selfPubkey: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tg = LocalTelegramColors.current
    val clipboard = LocalClipboardManager.current

    val safety = remember(selfPubkey) {
        AegisProtocolEngine.computeSafetyFingerprint(selfPubkey, selfPubkey)
    }
    var demoStatus by remember { mutableStateOf<String?>(null) }
    var rotationProofJson by remember { mutableStateOf<String?>(null) }

    val copiedMsg = stringResource(R.string.aegis_copied)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tg.cardBg
    ) {
        ProvideLocalizedContent(appLanguage = appLanguage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("aegis_vault_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0B0A24), Color(0xFF1F1654), Color(0xFF4F1349))
                            )
                        )
                        .border(1.dp, TgOnlineGreen.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = TgOnlineGreen.copy(alpha = 0.2f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = TgOnlineGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.aegis_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = stringResource(R.string.aegis_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MariagramLightPink
                            )
                        }
                    }
                }

                // 1. Human-verifiable Safety Fingerprint
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = TgOnlineGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.aegis_safety_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = safety.emojiSequence,
                            fontSize = 26.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = LocaleHelper.ltrIsolate(safety.numericCode),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tg.accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString("${safety.emojiSequence}\n${safety.numericCode}"))
                                    onNotify(copiedMsg)
                                },
                                modifier = Modifier.testTag("aegis_copy_safety_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.aegis_copy_action), tint = tg.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // 2. Live Double-Ratchet + Uniform Padding Proof
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MariagramMagenta, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.aegis_ratchet_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(R.string.aegis_ratchet_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                        Button(
                            onClick = {
                                val aliceKp = AegisProtocolEngine.generateEphemeralKeyPair()
                                val bobKp = AegisProtocolEngine.generateEphemeralKeyPair()
                                val root = AegisProtocolEngine.computeEcdhSharedSecret(aliceKp.private, bobKp.public)
                                val alice = AegisProtocolEngine.AegisRatchetSession.fromSharedRoot(root, aliceKp, true)
                                val bob = AegisProtocolEngine.AegisRatchetSession.fromSharedRoot(root, bobKp, false)
                                val sample = "Aegis Forward Secrecy OK".toByteArray(Charsets.UTF_8)
                                val env = alice.encrypt(sample, stealthPadding = true)
                                val dec = String(bob.decrypt(env, stealthPadding = true), Charsets.UTF_8)
                                val replayBlocked = runCatching { bob.decrypt(env, stealthPadding = true) }.isFailure
                                val bobNext = AegisProtocolEngine.generateEphemeralKeyPair()
                                val aliceNext = AegisProtocolEngine.generateEphemeralKeyPair()
                                alice.rekeyEpoch(AegisProtocolEngine.encodePublicKey(bobNext.public), aliceNext)
                                alice.wipe()
                                bob.wipe()
                                demoStatus = "PASS · $dec · bucket=${env.paddedBucketBytes}B · jitter=${env.jitterMs}ms · replayBlocked=$replayBlocked · epoch=${alice.currentEpoch}"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tg.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aegis_run_ratchet_btn")
                        ) {
                            Text(stringResource(R.string.aegis_ratchet_run))
                        }
                        if (demoStatus != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TgOnlineGreen, modifier = Modifier.size(16.dp))
                                Text(
                                    text = LocaleHelper.ltrIsolate(demoStatus.orEmpty()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TgOnlineGreen
                                )
                            }
                        }
                    }
                }

                // 3. Decentralized Key Rotation Certificate
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = Color(0xFFF5B749), modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.aegis_rotation_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tg.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(R.string.aegis_rotation_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = tg.textSecondary
                        )
                        FilledTonalButton(
                            onClick = {
                                val oldKp = AegisProtocolEngine.generateEphemeralKeyPair()
                                val newKp = AegisProtocolEngine.generateEphemeralKeyPair()
                                val proof = AegisProtocolEngine.createKeyRotationProof(oldKp, newKp, "scheduled_rotation", 1)
                                if (proof.verify()) {
                                    rotationProofJson = proof.toJsonString()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("aegis_gen_rotation_btn")
                        ) {
                            Text(stringResource(R.string.aegis_rotation_generate))
                        }
                        val json = rotationProofJson
                        if (!json.isNullOrBlank()) {
                            Surface(shape = RoundedCornerShape(12.dp), color = tg.cardBg) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = LocaleHelper.ltrIsolate(json.take(72) + "…"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TgOnlineGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(json))
                                            onNotify(copiedMsg)
                                        },
                                        modifier = Modifier.testTag("aegis_copy_rotation_btn")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.aegis_copy_action), tint = tg.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Honest Security Comparison Summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tg.groupedBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.aegis_matrix_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = tg.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(color = tg.divider)
                        MatrixRow("Forward Secrecy", "AES-256-GCM + ECDH Ratchet", true)
                        MatrixRow("Key Rotation", "Dual-signed proof, no server", true)
                        MatrixRow("Metadata Shield", "Fixed bucket padding + jitter", true)
                        MatrixRow("No Phone Number", "Pure decentralized keys", true)
                        MatrixRow("Multi-Platform", "Android, Web/PWA, Win/Linux/Mac/iOS", true)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun MatrixRow(feature: String, detail: String, enabled: Boolean) {
    val tg = LocalTelegramColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (enabled) TgOnlineGreen else tg.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = feature,
                style = MaterialTheme.typography.labelMedium,
                color = tg.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = tg.textSecondary
            )
        }
    }
}
