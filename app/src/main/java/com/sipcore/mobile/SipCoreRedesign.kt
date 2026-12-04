package com.sipcore.mobile

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay


private val Ink = Color(0xFF050B1A)
private val Navy = Color(0xFF0A1530)
private val DeepBlue = Color(0xFF0B2A6B)
private val Cyan = Color(0xFF22D3EE)
private val Violet = Color(0xFF7C5CFF)
private val Mint = Color(0xFF34D399)
private val Amber = Color(0xFFFBBF24)

private val BrandGradient = Brush.horizontalGradient(listOf(Cyan, Color(0xFF3B82F6), Violet))

/* ------------------------------------------------------------
 * Shared helpers
 * ------------------------------------------------------------ */

@Composable
private fun Modifier.staggerIn(index: Int): Modifier {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 80L)
        shown = true
    }
    val p by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "stagger"
    )
    return this.graphicsLayer {
        alpha = p
        translationY = (1f - p) * 48f
    }
}

@Composable
private fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(120),
        label = "bounce"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
private fun PulseDot(color: Color, size: Int = 10) {
    val t = rememberInfiniteTransition(label = "pulseDot")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "p"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size((size * 2.4f).dp)) {
        Box(
            Modifier
                .size((size + size * 1.4f * p).dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.35f * (1f - p)))
        )
        Box(
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/* ============================================================
 * LOGIN
 * ============================================================ */

@Composable
fun LoginScreen(
    state: SipUiState,
    isLoggingIn: Boolean = false,
    onLogin: (String, String, String) -> Unit
) {
    val domain = "4.206.202.181:5083"

    var extension by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val canSubmit = extension.isNotBlank() && password.isNotBlank() && !isLoggingIn

    fun submit() {
        if (canSubmit) {
            focusManager.clearFocus()
            onLogin(extension.trim(), password.trim(), domain)
        }
    }

    var appear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appear = true }
    val enter by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "enter"
    )

    val infinite = rememberInfiniteTransition(label = "loginBg")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val ring by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "ring"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink, Navy, Color(0xFF0A1F4D))))
            .drawBehind {
                val w = size.width
                val h = size.height

                val c1 = Offset(w * (0.15f + 0.25f * drift), h * (0.12f + 0.06f * drift))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Cyan.copy(alpha = 0.32f), Color.Transparent),
                        center = c1,
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = c1
                )

                val c2 = Offset(w * (0.95f - 0.3f * drift), h * (0.88f - 0.08f * drift))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Violet.copy(alpha = 0.30f), Color.Transparent),
                        center = c2,
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = c2
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * 60f
                },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------- Logo with radar ring ----------
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(
                        color = Cyan.copy(alpha = 0.5f * (1f - ring)),
                        radius = r * (0.62f + 0.38f * ring),
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        color = Violet.copy(alpha = 0.35f * (1f - ring)),
                        radius = r * (0.5f + 0.5f * ring),
                        style = Stroke(width = 2f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(24.dp, CircleShape, ambientColor = Cyan, spotColor = Cyan)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sipcore_logo),
                        contentDescription = "SIPCore Logo",
                        modifier = Modifier.size(66.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "SIPCore",
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Enterprise Secure Communications",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            )

            Spacer(Modifier.height(34.dp))

            // ---------- Glass card ----------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.Transparent)

                    .padding(24.dp)
            ) {
                Text(
                    text = "Welcome back",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Sign in with your extension to register your line.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(24.dp))

                AuroraField(
                    value = extension,
                    onValueChange = { extension = it },
                    label = "Extension",
                    placeholder = "e.g. 1001",
                    icon = Icons.Default.Person,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    )
                )

                Spacer(Modifier.height(16.dp))

                AuroraField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    placeholder = "Enter your password",
                    icon = Icons.Default.Lock,
                    isPassword = true,
                    passwordVisible = showPassword,
                    onTogglePassword = { showPassword = !showPassword },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )

                Spacer(Modifier.height(28.dp))

                // ---------- Gradient button ----------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .graphicsLayer { alpha = if (canSubmit || isLoggingIn) 1f else 0.45f }
                        .shadow(
                            if (canSubmit) 18.dp else 0.dp,
                            RoundedCornerShape(10.dp),
                            ambientColor = Cyan,
                            spotColor = Violet
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrandGradient)
                        .bounceClick(enabled = canSubmit) { submit() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isLoggingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Registering...",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "Sign in",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (state.status.isNotBlank()) {
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isLoggingIn) Amber else Cyan)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.status,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Secure sign-in",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Powered by Softworks LLC",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun AuroraField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = {
            if (isPassword && onTogglePassword != null) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onTogglePassword() }
                        .padding(8.dp)
                )
            }
        },
        visualTransformation =
            if (isPassword && !passwordVisible) PasswordVisualTransformation()
            else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Cyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
            focusedLabelColor = Cyan,
            unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
            cursorColor = Cyan,
            focusedContainerColor = Color.White.copy(alpha = 0.06f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
            focusedPlaceholderColor = Color.White.copy(alpha = 0.35f),
            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.35f),
            focusedLeadingIconColor = Cyan,
            unfocusedLeadingIconColor = Color.White.copy(alpha = 0.6f),
            focusedTrailingIconColor = Color.White.copy(alpha = 0.8f),
            unfocusedTrailingIconColor = Color.White.copy(alpha = 0.6f)
        )
    )
}


@Composable
fun HomeScreen(
    state: SipUiState,
    onOpenDialer: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    onOpenWorkDesk: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenEmail: () -> Unit = {},
    onOpenMeetings: () -> Unit = {},
    unreadMessages: Int = 0,
    missedCalls: Int = 0
) {
    val greeting = remember {
        when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Hello"
        }
    }

    val name = state.displayName.ifBlank { "SIPCore User" }
    val initials = remember(name) {
        name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.take(1).uppercase() }.ifBlank { "SC" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // ================= HERO =================
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(Brush.linearGradient(listOf(Ink, Navy, DeepBlue)))
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Cyan.copy(alpha = 0.30f), Color.Transparent),
                                    center = Offset(size.width * 0.9f, size.height * 0.05f),
                                    radius = size.width * 0.7f
                                ),
                                radius = size.width * 0.7f,
                                center = Offset(size.width * 0.9f, size.height * 0.05f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Violet.copy(alpha = 0.28f), Color.Transparent),
                                    center = Offset(size.width * 0.05f, size.height * 0.95f),
                                    radius = size.width * 0.6f
                                ),
                                radius = size.width * 0.6f,
                                center = Offset(size.width * 0.05f, size.height * 0.95f)
                            )
                        }
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 14.dp, bottom = 26.dp)
                ) {
                    // top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggerIn(0),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(15.dp))
                                .bounceClick { onOpenDrawer() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Open menu",
                                tint = Color.White
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        Image(
                            painter = painterResource(id = R.drawable.sipcore_logo),
                            contentDescription = "SIPCore",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(4.dp)
                        )

                        Spacer(Modifier.weight(1f))

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(BrandGradient)
                                .bounceClick { onOpenProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(26.dp))

                    Column(Modifier.staggerIn(1)) {
                        Text(
                            text = greeting,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = name,
                            color = Color.White,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HeroChip(text = "Ext. ${state.extension.ifBlank { "-" }}")
                            if (state.companyName.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                HeroChip(text = state.companyName, modifier = Modifier.weight(1f, fill = false))
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // line status card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggerIn(2)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.04f))
                                ),
                                RoundedCornerShape(22.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulseDot(
                            color = if (state.registered) Mint else SIPCoreColors.Danger,
                            size = 10
                        )

                        Spacer(Modifier.width(6.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (state.registered) "Line registered" else "Line not registered",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            val sub = state.status.takeIf {
                                it.isNotBlank() && it != "Registered" && it != "Not Registered"
                            } ?: if (state.registered) "Ready to make and receive calls" else "Check your connection"
                            Text(
                                text = sub,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (state.registered) Mint else Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // stat tiles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggerIn(3),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.CallMissed,
                            value = missedCalls.toString(),
                            label = "Missed calls",
                            accent = if (missedCalls > 0) SIPCoreColors.Danger else Mint,
                            onClick = onOpenHistory
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Chat,
                            value = unreadMessages.toString(),
                            label = "Unread chats",
                            accent = if (unreadMessages > 0) Amber else Cyan,
                            onClick = onOpenMessages
                        )
                    }
                }
            }

            // ================= QUICK ACTIONS =================
            item {
                SectionTitle(
                    title = "Quick actions",
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(top = 26.dp, bottom = 12.dp)
                        .staggerIn(4)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .staggerIn(5),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Dialpad,
                        label = "Dialer",
                        colors = listOf(Color(0xFF3B82F6), Cyan),
                        onClick = onOpenDialer
                    )
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.People,
                        label = "Contacts",
                        colors = listOf(Violet, Color(0xFF3B82F6)),
                        onClick = onOpenContacts
                    )
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Chat,
                        label = "Messages",
                        colors = listOf(Color(0xFF10B981), Cyan),
                        badge = unreadMessages,
                        onClick = onOpenMessages
                    )
                    ActionTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.History,
                        label = "History",
                        colors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444)),
                        badge = missedCalls,
                        onClick = onOpenHistory
                    )
                }
            }

            // ================= WORKSPACE =================
            item {
                SectionTitle(
                    title = "Workspace",
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(top = 28.dp, bottom = 12.dp)
                        .staggerIn(6)
                )

                // WorkDesk feature card
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .staggerIn(7)
                        .shadow(
                            14.dp,
                            RoundedCornerShape(28.dp),
                            ambientColor = SIPCoreColors.Primary,
                            spotColor = SIPCoreColors.Primary
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(SIPCoreColors.Primary, Color(0xFF3B5BFF), Violet)
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.10f),
                                radius = size.height * 0.9f,
                                center = Offset(size.width * 0.95f, size.height * 0.1f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.07f),
                                radius = size.height * 0.5f,
                                center = Offset(size.width * 0.75f, size.height * 1.0f)
                            )
                        }
                        .bounceClick { onOpenWorkDesk() }
                        .padding(22.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Assignment,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "WorkDesk",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Tasks, approvals & team collaboration",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White)
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open workspace",
                                color = SIPCoreColors.Primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = SIPCoreColors.Primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .staggerIn(8),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WorkspaceTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Email,
                        title = "Email",
                        subtitle = "Inbox & AI summaries",
                        accent = Color(0xFF3B82F6),
                        onClick = onOpenEmail
                    )
                    WorkspaceTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.VideoCall,
                        title = "Meetings",
                        subtitle = "Schedule & join",
                        accent = Violet,
                        onClick = onOpenMeetings
                    )
                }
            }

            // ================= FOOTER =================
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 30.dp)
                        .staggerIn(9),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SIPCore  •  Version 1.0.0",
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "sipcore.org",
                        color = SIPCoreColors.Primary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        SIPCoreBottomNav(
            selected = Screen.Home,
            onOpenDialer = onOpenDialer,
            onOpenContacts = onOpenContacts,
            onOpenMessages = onOpenMessages,
            onOpenHistory = onOpenHistory
        )
    }
}

/* ------------------------------------------------------------
 * Dashboard building blocks
 * ------------------------------------------------------------ */

@Composable
private fun HeroChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.9f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(BrandGradient)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = SIPCoreColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
            .bounceClick { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                text = value,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    colors: List<Color>,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = colors.first(), spotColor = colors.first())
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .bounceClick { onClick() }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
            }

            if (badge > 0) {
                Text(
                    text = if (badge > 99) "99+" else badge.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(start = 0.dp)
                        .graphicsLayer { translationX = 10f; translationY = -10f }
                        .clip(CircleShape)
                        .background(SIPCoreColors.Danger)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = label,
            color = SIPCoreColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun WorkspaceTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .shadow(5.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .bounceClick { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        }

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                text = title,
                color = SIPCoreColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = subtitle,
                color = SIPCoreColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
