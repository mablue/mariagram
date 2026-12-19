package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NostrRepository
import com.example.data.UsernameAvailability
import com.example.ui.components.MariagramBrandLogo
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.MariagramLightPink
import com.example.ui.theme.MariagramMagenta
import com.example.ui.theme.MariagramRosePink
import com.example.ui.theme.MariagramRoyalBlue
import com.example.ui.theme.TgAmberConnecting
import com.example.ui.theme.TgOnlineGreen
import com.example.ui.theme.TgRoseError

private data class IntroSlide(
    val title: String,
    val subtitle: String,
    val icon: ImageVector?,
    val gradient: List<Color>,
    val isBrandLogo: Boolean = false
)

@Composable
fun LoginScreen(
    busy: Boolean,
    error: String?,
    darkTheme: Boolean,
    usernameAvailability: UsernameAvailability = UsernameAvailability.Idle,
    onCheckUsername: (String) -> Unit = {},
    onToggleTheme: () -> Unit,
    onLogin: (secret: String, displayName: String, username: String) -> Unit
) {
    val tg = LocalTelegramColors.current
    var authMode by remember { mutableIntStateOf(0) } // 0 = New Identity, 1 = Sign In with nsec
    var secret by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }

    val slides = remember {
        listOf(
            IntroSlide(
                title = "Mariagram",
                subtitle = "Ultra-clean encrypted messaging with unique @usernames, Stories, Maps & zero central servers.",
                icon = null,
                gradient = listOf(MariagramLightPink, MariagramRosePink, MariagramRoyalBlue),
                isBrandLogo = true
            ),
            IntroSlide(
                title = "Private & Uncensorable",
                subtitle = "NIP-17 & NIP-59 gift-wrapped DMs seal both messages and metadata with NIP-44.",
                icon = Icons.Filled.Lock,
                gradient = listOf(MariagramRosePink, MariagramMagenta, Color(0xFF6D28D9))
            ),
            IntroSlide(
                title = "Groups, Channels & Mini-Apps",
                subtitle = "Relay communities, interactive arcade bots, World Map rooms & encrypted Blossom media.",
                icon = Icons.Filled.Groups,
                gradient = listOf(MariagramMagenta, MariagramRosePink, MariagramRoyalBlue)
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    val bgBrush = remember(darkTheme) {
        if (darkTheme) {
            Brush.verticalGradient(
                listOf(Color(0xFF0E0F24), Color(0xFF1A1638), Color(0xFF111229))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFFFFE6F3), Color(0xFFFBF1F8), Color(0xFFFFFFFF))
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .systemBarsPadding()
            .imePadding()
    ) {
        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .testTag("login_theme_toggle")
        ) {
            Icon(
                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = "Toggle theme",
                tint = tg.accent
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (slide.isBrandLogo) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MariagramLightPink.copy(alpha = if (darkTheme) 0.28f else 0.55f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            MariagramBrandLogo(
                                size = 96.dp,
                                showRing = true,
                                modifier = Modifier.testTag("login_brand_logo")
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .shadow(
                                    16.dp,
                                    CircleShape,
                                    ambientColor = slide.gradient.first(),
                                    spotColor = slide.gradient.last()
                                )
                                .clip(CircleShape)
                                .background(Brush.linearGradient(slide.gradient)),
                            contentAlignment = Alignment.Center
                        ) {
                            slide.icon?.let { iconVector ->
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = tg.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tg.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) tg.accent else tg.textSecondary.copy(alpha = 0.32f))
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Surface(
                color = tg.cardBg.copy(alpha = if (darkTheme) 0.94f else 0.97f),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                border = BorderStroke(
                    1.dp,
                    if (darkTheme) MariagramLightPink.copy(alpha = 0.16f) else tg.divider
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Mode switcher pill
                    Surface(
                        color = tg.composerFieldBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf("Create Identity", "Import nsec").forEachIndexed { index, label ->
                                val active = authMode == index
                                Surface(
                                    color = if (active) tg.windowBg else Color.Transparent,
                                    shape = RoundedCornerShape(11.dp),
                                    shadowElevation = if (active) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .clickable { authMode = index }
                                        .testTag("login_mode_$index")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (active) tg.accent else tg.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tg.accent,
                        unfocusedBorderColor = tg.divider,
                        focusedContainerColor = tg.composerFieldBg.copy(alpha = 0.45f),
                        unfocusedContainerColor = tg.composerFieldBg.copy(alpha = 0.30f)
                    )

                    AnimatedVisibility(visible = authMode == 1) {
                        Column {
                            OutlinedTextField(
                                value = secret,
                                onValueChange = { secret = it },
                                label = { Text(stringResource(R.string.login_secret_label)) },
                                placeholder = { Text(stringResource(R.string.login_secret_hint)) },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = tg.accent) },
                                trailingIcon = {
                                    IconButton(onClick = { showSecret = !showSecret }) {
                                        Icon(
                                            imageVector = if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showSecret) "Hide secret key" else "Show secret key"
                                        )
                                    }
                                },
                                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_secret_input")
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = {
                            Text(
                                if (authMode == 0) stringResource(R.string.login_name_label)
                                else "Display name (optional)"
                            )
                        },
                        placeholder = { Text(stringResource(R.string.login_name_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = tg.accent) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = if (authMode == 0) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onLogin(if (authMode == 0) "" else secret, name, if (authMode == 0) username else "") }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_name_input")
                    )

                    AnimatedVisibility(visible = authMode == 0) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = username,
                                onValueChange = { raw ->
                                    val filtered = raw.removePrefix("@").lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)
                                    username = filtered
                                    onCheckUsername(filtered)
                                },
                                label = { Text(stringResource(R.string.username_label)) },
                                placeholder = { Text(stringResource(R.string.username_hint)) },
                                prefix = { Text("@", color = tg.accent, fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null, tint = tg.accent) },
                                trailingIcon = {
                                    when (usernameAvailability) {
                                        is UsernameAvailability.Checking -> CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        is UsernameAvailability.Available -> Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Available",
                                            tint = TgOnlineGreen
                                        )
                                        is UsernameAvailability.Taken, is UsernameAvailability.Invalid -> Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = "Unavailable",
                                            tint = TgRoseError
                                        )
                                        else -> Unit
                                    }
                                },
                                supportingText = {
                                    val (txt, color) = when {
                                        username.isEmpty() -> "Skip to use your npub public key instead — you can claim an @id anytime." to tg.textSecondary
                                        usernameAvailability is UsernameAvailability.Checking -> "Checking uniqueness on Nostr relays…" to tg.accent
                                        usernameAvailability is UsernameAvailability.Available -> "@${usernameAvailability.handle} is available!" to TgOnlineGreen
                                        usernameAvailability is UsernameAvailability.Taken -> "@${usernameAvailability.handle} is already taken. Try another." to TgRoseError
                                        usernameAvailability is UsernameAvailability.Invalid -> usernameAvailability.message to TgRoseError
                                        NostrRepository.isValidUsername(username) -> "Share @$username instead of npub" to TgOnlineGreen
                                        else -> "4–24 characters: a-z, 0-9, _" to tg.textSecondary
                                    }
                                    Text(text = txt, color = color, style = MaterialTheme.typography.labelSmall)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onLogin("", name, username) }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_username_input")
                            )
                        }
                    }

                    AnimatedVisibility(visible = error != null) {
                        Surface(
                            color = TgRoseError.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                text = error.orEmpty(),
                                color = TgRoseError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("login_error_text")
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { onLogin(if (authMode == 0) "" else secret, name, if (authMode == 0) username else "") },
                        enabled = !busy && (authMode == 1 || username.isEmpty() || usernameAvailability !is UsernameAvailability.Taken),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MariagramMagenta,
                            contentColor = Color.White,
                            disabledContainerColor = MariagramMagenta.copy(alpha = 0.4f),
                            disabledContentColor = Color.White.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_continue_button")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.login_continue),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (authMode == 0) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = TgAmberConnecting.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TgAmberConnecting.copy(alpha = 0.32f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = TgAmberConnecting,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Next step: You'll back up your secret nsec key via Copy, File, or Share so you never lose your account.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tg.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Keys are encrypted on-device with Android Keystore AES-256-GCM.",
                style = MaterialTheme.typography.labelSmall,
                color = tg.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
