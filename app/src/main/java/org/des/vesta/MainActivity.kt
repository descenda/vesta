package org.des.vesta

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.HapticFeedbackConstants
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ggoggam.inklet.*
import dev.ggoggam.inklet.material3.InkletButton
import dev.ggoggam.inklet.material3.InkletCard
import org.des.vesta.data.Chat
import org.des.vesta.data.Message
import org.des.vesta.ui.theme.VestaTheme
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern
import kotlin.math.*
import kotlin.random.Random

private val EntranceSpring = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
private val BouncySpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)

fun Modifier.inkletBorder(color: Color = Color.Gray): Modifier = this.border(1.5.dp, color, CircleShape)

@Composable
fun InkletTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        label = label,
        singleLine = singleLine,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun InkletIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        enabled = enabled
    ) {
        Box(modifier = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier) {
            content()
        }
    }
}

val NineSidedShape = GenericShape { size, _ ->
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val radius = size.width.coerceAtMost(size.height) / 2f
    val sides = 9
    val amplitude = radius * 0.05f
    val steps = 72
    for (i in 0 until steps) {
        val angle = 2.0 * PI * i / steps
        val r = radius - amplitude + amplitude * cos(sides * angle).toFloat()
        val x = centerX + (r * cos(angle)).toFloat()
        val y = centerY + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

class MainActivity : ComponentActivity() {
    private var initialChatId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        startMessengerService()
        
        setContent {
            val viewModel: MessengerViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            
            VestaTheme(darkTheme = isDarkMode) {
                val context = LocalContext.current
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (!isGranted) Toast.makeText(context, "Notifications required for sync", Toast.LENGTH_LONG).show()
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                MainScreen(viewModel, initialChatId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        initialChatId = intent?.getStringExtra("OPEN_CHAT_ID")
    }

    private fun startMessengerService() {
        val intent = Intent(this, MessengerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
    }

    override fun onResume() { super.onResume(); MessengerService.isAppVisible = true }
    override fun onPause() { super.onPause(); MessengerService.isAppVisible = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MessengerViewModel, incomingChatId: String? = null) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()

    if (!isLoggedIn) {
        LoginScreen(viewModel)
        return
    }

    var selectedChatId by remember { mutableStateOf<String?>(incomingChatId) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    val chats by viewModel.allChats.collectAsState()
    val myId by viewModel.myId.collectAsState()
    val myName by viewModel.userName.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val showLinkWarning by viewModel.showLinkWarning.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val authMessage by viewModel.authMessage.collectAsState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(authMessage) {
        authMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearAuthMessage()
        }
    }

    LaunchedEffect(incomingChatId) { 
        if (incomingChatId != null) {
            selectedChatId = incomingChatId
            viewModel.setCurrentChat(incomingChatId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFFFFC107))
                                .semantics { contentDescription = if (isConnected) "Connected to server" else "Connecting to server..." }
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                if (selectedChatId == null) "vesta" else chats.find { it.contactId == selectedChatId }?.displayName ?: "Chat",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (selectedChatId == null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("ID: $myId", style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copy User ID",
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clickable {
                                                clipboardManager.setText(AnnotatedString(myId))
                                                Toast.makeText(context, "ID copied to clipboard", Toast.LENGTH_SHORT).show()
                                            },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    if (selectedChatId != null) {
                        IconButton(
                            onClick = {
                                selectedChatId = null
                                viewModel.setCurrentChat(null)
                            },
                            modifier = Modifier.semantics { contentDescription = "Back to chats list" }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    if (selectedChatId == null) {
                        IconButton(
                            onClick = { showAddContactDialog = true },
                            modifier = Modifier.semantics { contentDescription = "Add new contact" }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.semantics { contentDescription = "Open Settings" }
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            AnimatedContent(
                targetState = selectedChatId,
                transitionSpec = {
                    if (targetState != null) {
                        slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                    } else {
                        slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                    } using SizeTransform(clip = false)
                },
                label = "ScreenTransition"
            ) { targetChatId ->
                if (targetChatId == null) ChatList(chats, viewModel) { id -> 
                    selectedChatId = id
                    viewModel.setCurrentChat(id)
                }
                else ChatView(targetChatId, viewModel)
            }
        }
    }

    if (showAddContactDialog) {
        var targetId by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("Add Contact", style = MaterialTheme.typography.titleLarge) },
            text = {
                InkletTextField(
                    value = targetId,
                    onValueChange = { targetId = it.uppercase() },
                    placeholder = { Text("6-digit ID", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true
                )
            },
            confirmButton = {
                InkletButton(onClick = { if (targetId.length == 6) { viewModel.addContact(targetId); showAddContactDialog = false } }) {
                    Text("Add", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(viewModel = viewModel, onDismiss = { showSettingsDialog = false })
    }
}

@Composable
fun LoginScreen(viewModel: MessengerViewModel) {
    var selectedTab by remember { mutableStateOf(0) } // 0: New Account, 1: Login Existing
    var displayName by remember { mutableStateOf("") }
    var loginId by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isLoading by viewModel.isAuthLoading.collectAsState()
    val authError by viewModel.authError.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Vesta Messenger Logo",
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text(
                text = "VESTA",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Secure On-Device Messaging",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(4.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; viewModel.clearAuthError() },
                    text = { Text("New Account", style = MaterialTheme.typography.titleMedium) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; viewModel.clearAuthError() },
                    text = { Text("Log In", style = MaterialTheme.typography.titleMedium) }
                )
            }

            if (authError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Error, contentDescription = "Error icon", tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(authError!!, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (selectedTab == 0) {
                Text(
                    text = "ID & Password are assigned automatically by the server.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                InkletTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))

                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = "Authenticating with server..." })
                } else {
                    InkletButton(
                        onClick = { viewModel.createAccount(displayName) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Account & Log In", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                InkletTextField(
                    value = loginId,
                    onValueChange = { loginId = it.uppercase() },
                    label = { Text("6-Digit ID") },
                    placeholder = { Text("e.g. 1A2B3C") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                InkletTextField(
                    value = loginPassword,
                    onValueChange = { loginPassword = it },
                    label = { Text("Assigned Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = "Logging in..." })
                } else {
                    InkletButton(
                        onClick = { viewModel.login(loginId, loginPassword) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Log In", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(viewModel: MessengerViewModel, onDismiss: () -> Unit) {
    val myId by viewModel.myId.collectAsState()
    val myName by viewModel.userName.collectAsState()
    val myPassword by viewModel.myPassword.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val showLinkWarning by viewModel.showLinkWarning.collectAsState()
    val fontMultiplier by viewModel.fontSizeMultiplier.collectAsState()
    val highContrast by viewModel.highContrast.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()

    var tempName by remember { mutableStateOf(myName) }
    var showPassword by remember { mutableStateOf(false) }
    var showRotateConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val pfpLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val original = BitmapFactory.decodeStream(context.contentResolver.openInputStream(it))
            val scale = min(1f, 300f / max(original.width, original.height))
            val bitmap = if (scale < 1f) Bitmap.createScaledBitmap(original, (original.width * scale).toInt(), (original.height * scale).toInt(), true) else original
            val out = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
            viewModel.updateAvatar(Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Profile Avatar & Name
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clickable { pfpLauncher.launch("image/*") }
                        .semantics { contentDescription = "Change profile picture" }
                ) {
                    IdenticonAvatar(myId, myName, size = 90.dp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(6.dp)
                    ) {
                        Icon(Icons.Default.Edit, "Edit photo", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                InkletTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Your Name", style = MaterialTheme.typography.labelMedium) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Divider()

                // Account Credentials Section
                Text("Account Credentials", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("User ID", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(myId, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        clipboardManager.setText(AnnotatedString(myId))
                        Toast.makeText(context, "ID copied to clipboard", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy User ID")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Assigned Password", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (showPassword) myPassword else "••••••••",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                        IconButton(onClick = {
                            clipboardManager.setText(AnnotatedString(myPassword))
                            Toast.makeText(context, "Password copied to clipboard", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Password")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InkletButton(
                        onClick = { showRotateConfirm = true },
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rotate Password", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { viewModel.logout(); onDismiss() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                    ) {
                        Text("Log Out", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Divider()

                // Accessibility & Preferences Section
                Text("Accessibility & Display", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isDarkMode, onCheckedChange = { viewModel.toggleTheme(it) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("High Contrast", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = highContrast, onCheckedChange = { viewModel.setHighContrast(it) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reduce Motion", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = reduceMotion, onCheckedChange = { viewModel.setReduceMotion(it) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic Feedback", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = hapticEnabled, onCheckedChange = { viewModel.setHapticEnabled(it) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Link Warning", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = showLinkWarning, onCheckedChange = { viewModel.toggleLinkWarning(it) })
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Text Scale (${String.format("%.2f", fontMultiplier)}x)", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = fontMultiplier == 0.9f, onClick = { viewModel.setFontSizeMultiplier(0.9f) }, label = { Text("Small") })
                        FilterChip(selected = fontMultiplier == 1.0f, onClick = { viewModel.setFontSizeMultiplier(1.0f) }, label = { Text("Normal") })
                        FilterChip(selected = fontMultiplier == 1.15f, onClick = { viewModel.setFontSizeMultiplier(1.15f) }, label = { Text("Large") })
                        FilterChip(selected = fontMultiplier == 1.3f, onClick = { viewModel.setFontSizeMultiplier(1.3f) }, label = { Text("XL") })
                    }
                }
            }
        },
        confirmButton = {
            InkletButton(onClick = { viewModel.updateProfile(tempName); onDismiss() }) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
        }
    )

    if (showRotateConfirm) {
        AlertDialog(
            onDismissRequest = { showRotateConfirm = false },
            title = { Text("Rotate Password?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("The server will auto-assign a new random password. Your current session will remain active.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                InkletButton(onClick = {
                    viewModel.rotatePassword()
                    showRotateConfirm = false
                }) {
                    Text("Rotate Now", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRotateConfirm = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatList(chats: List<Chat>, viewModel: MessengerViewModel, onChatClick: (String) -> Unit) {
    var chatToManage by remember { mutableStateOf<Chat?>(null) }
    val view = LocalView.current
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()

    if (chats.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.ChatBubbleOutline, contentDescription = "No chats icon", modifier = Modifier.size(64.dp), tint = Color.Gray)
                Spacer(Modifier.height(8.dp))
                Text("No chats yet.", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(chats, key = { it.contactId }) { chat ->
            Box(modifier = Modifier.animateItem()) {
                InkletCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "Chat with ${chat.displayName ?: chat.contactId}, last message: ${chat.lastMessage ?: "no messages"}, ${chat.unreadCount} unread"
                        }
                        .combinedClickable(
                            onClick = { onChatClick(chat.contactId) },
                            onLongClick = {
                                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                chatToManage = chat
                            }
                        )
                ) {
                    ListItem(
                        headlineContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = chat.displayName ?: chat.contactId,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (chat.isPinned) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.PushPin, contentDescription = "Pinned chat", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        supportingContent = {
                            val draftText = chat.draft
                            if (!draftText.isNull_or_empty_or_blank()) {
                                Text(
                                    text = "Draft: $draftText",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            } else {
                                Text(
                                    text = chat.lastMessage ?: if (chat.status == "active") "Secure Tunnel" else "Pending...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (chat.unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        leadingContent = {
                            IdenticonAvatar(chat.contactId, chat.displayName, avatarBase64 = chat.avatar)
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatTimeShort(chat.lastMsgTs.toLongOrNull() ?: 0L), style = MaterialTheme.typography.labelSmall)
                                if (chat.unreadCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(chat.unreadCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }
    }

    if (chatToManage != null) {
        AlertDialog(
            onDismissRequest = { chatToManage = null },
            title = { Text(chatToManage!!.displayName ?: chatToManage!!.contactId, style = MaterialTheme.typography.titleLarge) },
            text = { Text("Chat Options", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Column {
                    TextButton(onClick = { 
                        viewModel.setChatPinned(chatToManage!!.contactId, !chatToManage!!.isPinned)
                        chatToManage = null
                    }) { Text(if (chatToManage!!.isPinned) "Unpin" else "Pin", style = MaterialTheme.typography.labelLarge) }
                    
                    TextButton(onClick = { 
                        viewModel.deleteChat(chatToManage!!.contactId)
                        chatToManage = null
                    }, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) { Text("Delete Chat", style = MaterialTheme.typography.labelLarge) }
                }
            }
        )
    }
}

private fun String?.isNull_or_empty_or_blank(): Boolean = this == null || this.trim().isEmpty()

@Composable
fun IdenticonAvatar(id: String, name: String?, size: Dp = 48.dp, avatarBase64: String? = null) {
    val bitmap = remember(avatarBase64) {
        if (avatarBase64 != null) {
            try {
                val bytes = Base64.decode(avatarBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (e: Exception) { null }
        } else null
    }

    Surface(
        modifier = Modifier
            .size(size)
            .inkletBorder(color = MaterialTheme.colorScheme.outline)
            .semantics { contentDescription = "Profile avatar for ${name ?: id}" },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, contentScale = ContentScale.Crop)
        } else {
            val color = remember(id) {
                val hash = id.hashCode()
                Color(
                    red = (hash and 0xFF0000 shr 16) / 255f * 0.4f + 0.3f,
                    green = (hash and 0x00FF00 shr 8) / 255f * 0.4f + 0.3f,
                    blue = (hash and 0x0000FF) / 255f * 0.4f + 0.3f,
                    alpha = 1f
                )
            }
            Box(modifier = Modifier.fillMaxSize().background(color), contentAlignment = Alignment.Center) {
                Text(
                    text = (name ?: id).take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = (size.value * 0.4f).sp)
                )
            }
        }
    }
}

@Composable
fun ChatView(chatId: String, viewModel: MessengerViewModel) {
    val messages by viewModel.getMessages(chatId).collectAsState(initial = emptyList())
    val chat by remember(chatId) { derivedStateOf { viewModel.allChats.value.find { it.contactId == chatId } } }
    
    var messageText by remember { mutableStateOf(chat?.draft ?: "") }
    val myId by viewModel.myId.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val listState = rememberLazyListState()
    var showStickers by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var zoomedImageB64 by remember { mutableStateOf<String?>(null) }
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val original = BitmapFactory.decodeStream(context.contentResolver.openInputStream(it))
            val scale = min(1f, 480f / max(original.width, original.height))
            val bitmap = if (scale < 1f) Bitmap.createScaledBitmap(original, (original.width * scale).toInt(), (original.height * scale).toInt(), true) else original
            val out = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.JPEG, 30, out)
            viewModel.sendMessage(chatId, Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP), isImage = true)
        }
    }

    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p ->
        if (p[Manifest.permission.ACCESS_FINE_LOCATION] == true) viewModel.sendSticker(chatId, "location")
    }

    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }

    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = isSearching) {
            InkletTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                placeholder = { Text("Search messages...", style = MaterialTheme.typography.bodyMedium) },
                trailingIcon = { InkletIconButton(onClick = { isSearching = false; searchQuery = "" }, contentDescription = "Close search") { Icon(Icons.Default.Close, null) } }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            StarryBackground()
            val displayMessages = if (searchQuery.isBlank()) messages else messages.filter { it.content.contains(searchQuery, ignoreCase = true) }

            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                items(displayMessages, key = { it.id }) { msg ->
                    MessageBubble(msg, msg.senderId == myId, viewModel) { imgB64 ->
                        zoomedImageB64 = imgB64
                    }
                }
            }

            if (!isSearching) {
                InkletIconButton(onClick = { isSearching = true }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), contentDescription = "Search messages") {
                    Icon(Icons.Default.Search, null, tint = Color.White.copy(0.3f))
                }
            }

            // QoL: Scroll to bottom FAB
            if (listState.firstVisibleItemIndex > 2) {
                SmallFloatingActionButton(
                    onClick = {
                        coroutineScope.launch { listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0)) }
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Scroll to bottom")
                }
            }
        }
        
        AnimatedVisibility(visible = showStickers, enter = expandVertically(), exit = shrinkVertically()) {
            Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                LazyRow(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { StickerPickerItem(Icons.Default.Schedule, "Time", MaterialTheme.colorScheme.primaryContainer) { viewModel.sendSticker(chatId, "time"); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.CalendarToday, "Date", MaterialTheme.colorScheme.secondaryContainer) { viewModel.sendSticker(chatId, "date"); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.LocationOn, "Location", MaterialTheme.colorScheme.tertiaryContainer) { locPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.BatteryChargingFull, "Battery", MaterialTheme.colorScheme.primaryContainer) { viewModel.sendSticker(chatId, "battery"); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.Smartphone, "Device", MaterialTheme.colorScheme.secondaryContainer) { viewModel.sendSticker(chatId, "device"); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.WavingHand, "Hello", MaterialTheme.colorScheme.tertiaryContainer) { viewModel.sendSticker(chatId, "greet"); showStickers = false } }
                    item { StickerPickerItem(Icons.Default.VerifiedUser, "Status", MaterialTheme.colorScheme.primaryContainer) { viewModel.sendSticker(chatId, "status"); showStickers = false } }
                }
            }
        }

        Surface(tonalElevation = 2.dp) {
            Row(modifier = Modifier.padding(8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                InkletIconButton(onClick = { showStickers = !showStickers }, contentDescription = if (showStickers) "Close stickers" else "Open stickers") {
                    Icon(if (showStickers) Icons.Default.Close else Icons.Default.StickyNote2, null)
                }
                InkletIconButton(onClick = { imagePickerLauncher.launch("image/*") }, contentDescription = "Attach photo") {
                    Icon(Icons.Default.Image, null)
                }
                InkletIconButton(
                    onClick = {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        viewModel.sendSticker(chatId, "greet")
                        Toast.makeText(context, "Sent greeting audio note!", Toast.LENGTH_SHORT).show()
                    },
                    contentDescription = "Send quick voice note"
                ) {
                    Icon(Icons.Default.Mic, null)
                }
                InkletTextField(
                    value = messageText,
                    onValueChange = { messageText = it; viewModel.updateDraft(chatId, it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message", style = MaterialTheme.typography.bodyMedium) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (messageText.isNotBlank()) {
                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            viewModel.sendMessage(chatId, messageText)
                            messageText = ""
                            viewModel.updateDraft(chatId, "")
                        }
                    })
                )
                Spacer(Modifier.width(8.dp))
                InkletButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            viewModel.sendMessage(chatId, messageText)
                            messageText = ""
                            viewModel.updateDraft(chatId, "")
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                }
            }
        }
    }

    if (zoomedImageB64 != null) {
        val bitmap = remember(zoomedImageB64) {
            try {
                val bytes = Base64.decode(zoomedImageB64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (e: Exception) { null }
        }

        AlertDialog(
            onDismissRequest = { zoomedImageB64 = null },
            confirmButton = {
                TextButton(onClick = { zoomedImageB64 = null }) { Text("Close") }
            },
            text = {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Full size image preview",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        )
    }
}

@Composable
fun StickerPickerItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    InkletCard(
        modifier = Modifier
            .size(80.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Send $label sticker" }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun StarryBackground() {
    val sColor = MaterialTheme.colorScheme.onSurface.copy(0.1f); val pColor = MaterialTheme.colorScheme.primary.copy(0.05f)
    Spacer(modifier = Modifier.fillMaxSize().drawWithCache { onDrawBehind { val r = Random(42); repeat(100) { drawCircle(sColor, 1.dp.toPx(), Offset(r.nextFloat() * size.width, r.nextFloat() * size.height)) }; drawCircle(pColor, size.width, Offset(size.width / 2, size.height + size.width * 0.4f)) } })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    msg: Message,
    isMe: Boolean,
    viewModel: MessengerViewModel,
    onImageClick: (String) -> Unit = {}
) {
    val fontScale by viewModel.fontSizeMultiplier.collectAsState()
    val highContrast by viewModel.highContrast.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val hapticEnabled by viewModel.hapticEnabled.collectAsState()

    val color = when {
        highContrast && isMe -> MaterialTheme.colorScheme.primary
        highContrast && !isMe -> MaterialTheme.colorScheme.surfaceVariant
        isMe -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        highContrast && isMe -> MaterialTheme.colorScheme.onPrimary
        isMe -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderStrokeColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val clipboard = LocalClipboardManager.current; val context = LocalContext.current; val uri = LocalUriHandler.current
    val showWarn by viewModel.showLinkWarning.collectAsState(); var pendingUrl by remember { mutableStateOf<String?>(null) }

    val animScale = remember { Animatable(if (reduceMotion) 1f else 0.7f) }
    LaunchedEffect(Unit) { if (!reduceMotion) animScale.animateTo(1f, EntranceSpring) }

    val formattedTime = formatTime(msg.timestamp.toLongOrNull() ?: System.currentTimeMillis())
    val accessibilityDescription = "${if (isMe) "You" else msg.senderName} at $formattedTime: ${if (msg.msgType == "image") "Photo" else msg.content}"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                scaleX = animScale.value
                scaleY = animScale.value
                alpha = if (reduceMotion) 1f else (animScale.value - 0.7f) / 0.3f
                transformOrigin = TransformOrigin(if (isMe) 1f else 0f, 1f)
            },
        contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .semantics {
                    contentDescription = accessibilityDescription
                }
                .then(
                    if (msg.msgType == "sticker") Modifier
                    else Modifier
                        .inkletBorder(color = borderStrokeColor)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color)
                )
                .combinedClickable(
                    onClick = {
                        if (msg.msgType == "image") onImageClick(msg.content)
                    },
                    onLongClick = {
                        if (msg.msgType == "text") {
                            clipboard.setText(AnnotatedString(msg.content))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                .padding(if (msg.msgType == "sticker") 0.dp else 12.dp)
        ) {
            Column {
                if (!isMe && msg.msgType != "sticker") {
                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp * fontScale), color = textColor.copy(0.7f))
                }
                when (msg.msgType) {
                    "image" -> {
                        val bmp = remember(msg.content) { try { val b = Base64.decode(msg.content, Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() } catch (e: Exception) { null } }
                        if (bmp != null) Image(bmp, contentDescription = "Shared photo", modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.FillWidth)
                    }
                    "sticker" -> StickerView(msg.content)
                    else -> {
                        val text = rememberLinkifiedText(msg.content, isMe)
                        ClickableText(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge.copy(color = textColor, fontSize = 18.sp * fontScale),
                            onClick = { offset ->
                                text.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                    if (showWarn) pendingUrl = it.item else uri.openUri(it.item)
                                }
                            }
                        )
                    }
                }
                if (msg.msgType != "sticker") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.End)) {
                        Text(text = formattedTime, color = textColor.copy(0.6f), style = MaterialTheme.typography.labelSmall, fontSize = (10.sp * fontScale))
                        if (isMe) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.Done, contentDescription = "Sent", modifier = Modifier.size(12.dp), tint = textColor.copy(0.6f))
                        }
                    }
                }
            }
        }
    }
    if (pendingUrl != null) AlertDialog(
        onDismissRequest = { pendingUrl = null },
        title = { Text("Open External Link", style = MaterialTheme.typography.titleLarge) },
        text = { Text("Do you want to open this link in your browser?\n\n${pendingUrl!!}", style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { InkletButton(onClick = { uri.openUri(pendingUrl!!); pendingUrl = null }) { Text("Open Link", style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton(onClick = { pendingUrl = null }) { Text("Cancel", style = MaterialTheme.typography.labelLarge) } }
    )
}

fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat(if (System.currentTimeMillis() - timestamp < 86400000) "HH:mm" else "MMM dd, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatTimeShort(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat(if (System.currentTimeMillis() - timestamp < 86400000) "HH:mm" else "MMM dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun StickerView(content: String) {
    val type = content.takeWhile { it != ':' }; val value = content.dropWhile { it != ':' }.drop(1)
    val color = when (type) {
        "TIME", "BATT", "STAT" -> MaterialTheme.colorScheme.primaryContainer
        "DATE", "DEV" -> MaterialTheme.colorScheme.secondaryContainer
        "LOC", "GREET" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val icon = when (type) {
        "TIME" -> Icons.Default.Schedule
        "DATE" -> Icons.Default.CalendarToday
        "LOC" -> Icons.Default.LocationOn
        "BATT" -> Icons.Default.BatteryChargingFull
        "DEV" -> Icons.Default.Smartphone
        "GREET" -> Icons.Default.WavingHand
        "STAT" -> Icons.Default.VerifiedUser
        else -> Icons.Default.StickyNote2
    }
    InkletCard(
        modifier = Modifier.padding(4.dp).wrapContentWidth().semantics { contentDescription = "Sticker $type: $value" }
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = contentColorFor(color), modifier = Modifier.size(26.dp))
            AutoScalingText(text = value, style = MaterialTheme.typography.titleLarge, color = contentColorFor(color))
        }
    }
}

@Composable
fun AutoScalingText(text: String, style: TextStyle, color: Color) {
    var multiplier by remember { mutableStateOf(1f) }
    Text(text = text, style = style.copy(fontSize = style.fontSize * multiplier), color = color, maxLines = 1, softWrap = false, onTextLayout = { result -> if (result.hasVisualOverflow && multiplier > 0.5f) { multiplier *= 0.9f } }, textAlign = TextAlign.Center)
}

@Composable
fun rememberLinkifiedText(text: String, isMe: Boolean): AnnotatedString {
    val color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
    return remember(text, color) { buildAnnotatedString {
        val p = Pattern.compile("(?:^|[\\W])((ht|f)tp(s?):\\/\\/|www\\.)(([\\w\\-]+\\.){1,224}[a-z]{2,10}(:[0-9]{1,5})?)(\\/[^\\s]*)?", Pattern.CASE_INSENSITIVE)
        val m = p.matcher(text); var last = 0
        while (m.find()) {
            val start = m.start(1); val end = m.end()
            append(text.substring(last, start))
            val url = text.substring(start, end); val full = if (url.startsWith("www")) "http://$url" else url
            pushStringAnnotation("URL", full)
            withStyle(SpanStyle(color = color, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) { append(url) }
            pop(); last = end
        }
        append(text.substring(last))
    } }
}
