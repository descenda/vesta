package org.des.vesta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.des.vesta.crypto.CryptoEngine
import org.des.vesta.data.CANVAS_DEFAULT_NOTE_HEIGHT
import org.des.vesta.data.CANVAS_DEFAULT_NOTE_WIDTH
import org.des.vesta.data.CANVAS_KIND_GIF
import org.des.vesta.data.CANVAS_KIND_IMAGE
import org.des.vesta.data.CANVAS_KIND_TEXT
import org.des.vesta.data.CANVAS_MAX_ITEM_SIZE
import org.des.vesta.data.CANVAS_MIN_ITEM_SIZE
import org.des.vesta.data.CanvasItem
import org.des.vesta.data.CanvasOperation
import org.des.vesta.data.Chat
import org.des.vesta.data.MAX_CANVAS_IMAGE_BASE64_LENGTH
import org.des.vesta.data.MAX_CANVAS_TEXT_LENGTH
import org.des.vesta.data.Message
import org.des.vesta.data.MessageMetadata
import org.des.vesta.data.MessengerDao
import org.des.vesta.data.Setting
import org.des.vesta.data.canvasNoteColorKeys
import org.des.vesta.data.decodeCanvasOperation
import org.des.vesta.data.decodeMessageMetadata
import org.des.vesta.data.encodeCanvasOperation
import org.des.vesta.data.encodeMessageMetadata
import org.des.vesta.data.parseIncomingMetadata
import org.des.vesta.data.putInto
import org.des.vesta.data.resolveCanvasPatch
import org.des.vesta.data.resolveCanvasPut
import org.des.vesta.data.stableId
import org.des.vesta.di.AppGraph
import org.des.vesta.fonts.MAX_PROFILE_BIO_LENGTH
import org.des.vesta.localization.supportedAppLanguageTags
import org.des.vesta.network.AuthApi
import org.des.vesta.network.AuthOutcome
import org.des.vesta.network.Packet
import org.des.vesta.platform.LOCATION_ERROR
import org.des.vesta.platform.LOCATION_UNKNOWN
import org.des.vesta.platform.appSoundEffects
import org.des.vesta.platform.applyAppLocale
import org.des.vesta.platform.getBatteryLevelPercent
import org.des.vesta.platform.getDeviceName
import org.des.vesta.platform.getLocationLabel
import org.des.vesta.platform.ioDispatcher
import org.des.vesta.profile.normalizeProfileColorSeed
import org.des.vesta.resources.Res
import org.des.vesta.resources.authentication_failed
import org.des.vesta.resources.canvas_update_failed
import org.des.vesta.resources.canvas_updated_preview
import org.des.vesta.resources.id_must_be_six_digits
import org.des.vesta.resources.invalid_id_or_password
import org.des.vesta.resources.new_password_assigned
import org.des.vesta.resources.notification_sent_photo
import org.des.vesta.resources.notification_sent_sticker
import org.des.vesta.resources.notification_sent_voice
import org.des.vesta.resources.password_cannot_be_empty
import org.des.vesta.resources.password_rotation_failed
import org.des.vesta.resources.registration_failed
import org.des.vesta.resources.sticker_greeting_hello
import org.des.vesta.resources.sticker_status_secure
import org.des.vesta.resources.sticker_value_error
import org.des.vesta.resources.sticker_value_unknown
import org.des.vesta.service.ConnectionController
import org.des.vesta.ui.theme.SEASONAL_THEME_AUTO
import org.des.vesta.ui.theme.normalizeSeasonalThemePreference
import org.des.vesta.ui.components.markdownToPlainText
import org.des.vesta.util.currentTimeMillis
import org.des.vesta.util.formatStickerDate
import org.des.vesta.util.formatStickerTime
import org.des.vesta.util.randomUuid
import org.jetbrains.compose.resources.getString

private const val MAX_CHUNKS = 1024
private const val CITATION_PREVIEW_LIMIT = 240

/** Settings that belong to the signed-in account and must not leak across logins. */
val accountScopedSettingKeys: List<String> = listOf(
    "my_id",
    "my_password",
    "user_name",
    "user_avatar",
    "user_bio",
    "user_banner",
    "user_font",
    "user_color",
    "private_key_pem",
    "public_key_pem"
)

private class IncomingChunkBuffer(
    val total: Int,
    val msgType: String,
    val senderName: String?,
    val metadata: MessageMetadata,
    val chunks: MutableMap<Int, String> = mutableMapOf()
)

class MessengerViewModel(
    private val dao: MessengerDao = AppGraph.dao,
    private val connection: ConnectionController = AppGraph.connection,
    private val authApi: AuthApi = AppGraph.authApi
) : ViewModel() {
    private var crypto = CryptoEngine()

    private val _myId = MutableStateFlow("")
    val myId: StateFlow<String> = _myId.asStateFlow()

    private val _userName = MutableStateFlow("User")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userAvatar = MutableStateFlow<String?>(null)
    val userAvatar: StateFlow<String?> = _userAvatar.asStateFlow()

    /** `null` means never set locally; empty string explicitly clears the server field. */
    private val _userBio = MutableStateFlow<String?>(null)
    val userBio: StateFlow<String?> = _userBio.asStateFlow()

    private val _userBanner = MutableStateFlow<String?>(null)
    val userBanner: StateFlow<String?> = _userBanner.asStateFlow()

    private val _userFont = MutableStateFlow<String?>(null)
    val userFont: StateFlow<String?> = _userFont.asStateFlow()

    private val _userColor = MutableStateFlow<String?>(null)
    val userColor: StateFlow<String?> = _userColor.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _showLinkWarning = MutableStateFlow(true)
    val showLinkWarning: StateFlow<Boolean> = _showLinkWarning.asStateFlow()

    /** `auto`, `off`, or a [org.des.vesta.ui.theme.SeasonalTheme.id]. */
    private val _seasonalThemePreference = MutableStateFlow(SEASONAL_THEME_AUTO)
    val seasonalThemePreference: StateFlow<String> = _seasonalThemePreference.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _myPassword = MutableStateFlow("")
    val myPassword: StateFlow<String> = _myPassword.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    // Accessibility settings
    private val _fontSizeMultiplier = MutableStateFlow(1.0f)
    val fontSizeMultiplier: StateFlow<Float> = _fontSizeMultiplier.asStateFlow()

    private val _highContrast = MutableStateFlow(false)
    val highContrast: StateFlow<Boolean> = _highContrast.asStateFlow()

    private val _reduceMotion = MutableStateFlow(false)
    val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    /** In-app UI language (BCP-47 tag), or `null` to follow the system locale. */
    private val _appLanguageTag = MutableStateFlow<String?>(null)
    val appLanguageTag: StateFlow<String?> = _appLanguageTag.asStateFlow()

    val isConnected: StateFlow<Boolean> = connection.isConnected

    // QoL: track currently opened chat to handle unread logic
    private var currentChatId: String? = null

    private val incomingChunks = mutableMapOf<String, IncomingChunkBuffer>()
    private val canvasSendMutex = Mutex()

    val allChats: StateFlow<List<Chat>> = dao.getAllChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadIdentity()
        observeIncomingPackets()
    }

    private fun loadIdentity() {
        viewModelScope.launch {
            val id = dao.getSetting("my_id")
            val password = dao.getSetting("my_password")
            val name = dao.getSetting("user_name") ?: "User"
            val avatar = dao.getSetting("user_avatar")
            val bio = dao.getSetting("user_bio")
            val banner = dao.getSetting("user_banner")
            val font = dao.getSetting("user_font")
            val color = dao.getSetting("user_color")
            val theme = dao.getSetting("theme") ?: "Light"
            val linkWarn = dao.getSetting("link_warning") ?: "True"
            val fontScale = (dao.getSetting("font_size_multiplier")?.toFloatOrNull() ?: 1.0f)
                .coerceIn(0.85f, 1.4f)
            val contrast = dao.getSetting("high_contrast") == "True"
            val redMotion = dao.getSetting("reduce_motion") == "True"
            val haptic = (dao.getSetting("haptic_enabled") ?: "True") == "True"
            val sound = (dao.getSetting("sound_enabled") ?: "True") == "True"
            val language = dao.getSetting("app_language")
                ?.takeIf { tag -> supportedAppLanguageTags.contains(tag) }
            val seasonalTheme = normalizeSeasonalThemePreference(
                dao.getSetting("seasonal_theme")
            )

            // Apply the saved language before any screen recomposes so all
            // resource lookups use the requested locale.
            applyAppLocale(language)

            _fontSizeMultiplier.value = fontScale
            _highContrast.value = contrast
            _reduceMotion.value = redMotion
            _hapticEnabled.value = haptic
            _soundEnabled.value = sound
            _appLanguageTag.value = language
            _seasonalThemePreference.value = seasonalTheme

            val privPem = dao.getSetting("private_key_pem")
            val pubPem = dao.getSetting("public_key_pem")

            val restored = withContext(ioDispatcher) {
                if (privPem != null && pubPem != null) {
                    runCatching { CryptoEngine(privPem, pubPem) }.getOrNull()
                } else {
                    null
                }
            }

            if (restored != null) {
                crypto = restored
            } else {
                crypto = withContext(ioDispatcher) { CryptoEngine() }
                dao.setSetting(Setting("private_key_pem", crypto.getPrivateKeyPem()))
                dao.setSetting(Setting("public_key_pem", crypto.getPublicKeyPem()))
            }

            _userName.value = name
            _userAvatar.value = avatar
            _userBio.value = bio
            _userBanner.value = banner
            _userFont.value = font
            _userColor.value = color
            _isDarkMode.value = theme == "Dark"
            _showLinkWarning.value = linkWarn == "True"

            if (!id.isNullOrBlank() && !password.isNullOrBlank()) {
                _myId.value = id
                _myPassword.value = password
                _isLoggedIn.value = true
                connection.register(
                    id,
                    password,
                    name,
                    crypto.getPublicKeyPem(),
                    avatar,
                    bio,
                    banner,
                    font,
                    color
                )
            } else {
                _isLoggedIn.value = false
            }
        }
    }

    private suspend fun ensureCryptoKeys() {
        val hasPrivate = dao.getSetting("private_key_pem") != null
        val hasPublic = dao.getSetting("public_key_pem") != null
        if (!hasPrivate || !hasPublic) {
            crypto = withContext(ioDispatcher) { CryptoEngine() }
            dao.setSetting(Setting("private_key_pem", crypto.getPrivateKeyPem()))
            dao.setSetting(Setting("public_key_pem", crypto.getPublicKeyPem()))
        }
    }

    fun createAccount(displayName: String = "") {
        viewModelScope.launch {
            if (_myId.value.isNotBlank()) {
                _isLoggedIn.value = false
                _myId.value = ""
                _myPassword.value = ""
                _userAvatar.value = null
                _userBio.value = null
                _userBanner.value = null
                _userFont.value = null
                _userColor.value = null
                clearAccountData()
            }
            _isAuthLoading.value = true
            _authError.value = null
            val nameToUse = if (displayName.isNotBlank()) displayName else "User"
            _userName.value = nameToUse

            ensureCryptoKeys()

            val sent = connection.sendPacket(
                Packet(
                    action = "create_account",
                    name = nameToUse,
                    pub_key = crypto.getPublicKeyPem()
                )
            )

            if (!sent) {
                when (val outcome = authApi.createAccount(nameToUse)) {
                    is AuthOutcome.Credentials ->
                        handleAuthSuccess(outcome.id, outcome.password, nameToUse)

                    is AuthOutcome.Failure -> {
                        _authError.value = outcome.message
                        _isAuthLoading.value = false
                    }

                    is AuthOutcome.Password -> {
                        _authError.value = getString(Res.string.registration_failed)
                        _isAuthLoading.value = false
                    }
                }
            }
        }
    }

    fun login(id: String, password: String) {
        val cleanId = id.trim().uppercase()
        val cleanPassword = password.trim()

        viewModelScope.launch {
            if (_myId.value.isNotBlank()) {
                _isLoggedIn.value = false
                _myId.value = ""
                _myPassword.value = ""
                _userName.value = "User"
                _userAvatar.value = null
                _userBio.value = null
                _userBanner.value = null
                _userFont.value = null
                _userColor.value = null
                clearAccountData()
            }
            if (cleanId.length != 6) {
                _authError.value = getString(Res.string.id_must_be_six_digits)
                return@launch
            }
            if (cleanPassword.isBlank()) {
                _authError.value = getString(Res.string.password_cannot_be_empty)
                return@launch
            }

            _isAuthLoading.value = true
            _authError.value = null

            ensureCryptoKeys()

            val sent = connection.sendPacket(
                Packet(
                    action = "register",
                    id = cleanId,
                    password = cleanPassword,
                    name = _userName.value,
                    pub_key = crypto.getPublicKeyPem(),
                    avatar = _userAvatar.value,
                    bio = _userBio.value,
                    banner = _userBanner.value,
                    font = _userFont.value,
                    color = _userColor.value
                )
            )

            if (sent) {
                _myId.value = cleanId
                _myPassword.value = cleanPassword
            } else {
                when (val outcome = authApi.login(cleanId, cleanPassword)) {
                    is AuthOutcome.Credentials ->
                        handleAuthSuccess(cleanId, cleanPassword, _userName.value)

                    is AuthOutcome.Failure -> {
                        _authError.value = outcome.message
                        _isAuthLoading.value = false
                    }

                    is AuthOutcome.Password -> {
                        _authError.value = getString(Res.string.invalid_id_or_password)
                        _isAuthLoading.value = false
                    }
                }
            }
        }
    }

    fun rotatePassword() {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            _authMessage.value = null

            val sent = connection.sendPacket(
                Packet(
                    action = "rotate_password",
                    id = _myId.value,
                    password = _myPassword.value
                )
            )

            if (!sent) {
                when (val outcome = authApi.rotatePassword(_myId.value, _myPassword.value)) {
                    is AuthOutcome.Password -> handlePasswordRotated(outcome.newPassword)

                    is AuthOutcome.Failure -> {
                        _authError.value = outcome.message
                        _isAuthLoading.value = false
                    }

                    is AuthOutcome.Credentials -> {
                        _authError.value = getString(Res.string.password_rotation_failed)
                        _isAuthLoading.value = false
                    }
                }
            }
        }
    }

    private suspend fun handleAuthSuccess(id: String, pwd: String, name: String) {
        val previousId = _myId.value
        if (previousId.isNotBlank() && previousId != id) {
            // Switching accounts directly (without an explicit logout) must
            // drop the previous mailbox and avatar before adopting the new one.
            _isLoggedIn.value = false
            _userAvatar.value = null
            _userBio.value = null
            _userBanner.value = null
            _userFont.value = null
            _userColor.value = null
            clearAccountData()
        }
        ensureCryptoKeys()
        dao.setSetting(Setting("my_id", id))
        dao.setSetting(Setting("my_password", pwd))
        dao.setSetting(Setting("user_name", name))
        val avatar = _userAvatar.value
        if (avatar != null) {
            dao.setSetting(Setting("user_avatar", avatar))
        } else {
            dao.deleteSetting("user_avatar")
        }
        _userBio.value?.let { dao.setSetting(Setting("user_bio", it)) }
            ?: dao.deleteSetting("user_bio")
        _userBanner.value?.let { dao.setSetting(Setting("user_banner", it)) }
            ?: dao.deleteSetting("user_banner")
        _userFont.value?.let { dao.setSetting(Setting("user_font", it)) }
            ?: dao.deleteSetting("user_font")
        _userColor.value?.let { dao.setSetting(Setting("user_color", it)) }
            ?: dao.deleteSetting("user_color")
        _myId.value = id
        _myPassword.value = pwd
        _userName.value = name
        _isLoggedIn.value = true
        _isAuthLoading.value = false
        _authError.value = null
        connection.register(
            id,
            pwd,
            name,
            crypto.getPublicKeyPem(),
            _userAvatar.value,
            _userBio.value,
            _userBanner.value,
            _userFont.value,
            _userColor.value
        )
    }

    private suspend fun handlePasswordRotated(newPwd: String) {
        dao.setSetting(Setting("my_password", newPwd))
        _myPassword.value = newPwd
        _isAuthLoading.value = false
        _authMessage.value = getString(Res.string.new_password_assigned, newPwd)
        connection.register(
            _myId.value,
            newPwd,
            _userName.value,
            crypto.getPublicKeyPem(),
            _userAvatar.value,
            _userBio.value,
            _userBanner.value,
            _userFont.value,
            _userColor.value
        )
    }

    /**
     * Clears every local artifact tied to the signed-in account: chats,
     * messages, credentials, profile and encryption keys. Preferences (theme,
     * language, accessibility) live in separate settings and are preserved.
     */
    private suspend fun clearAccountData() {
        currentChatId = null
        incomingChunks.clear()
        connection.clearRegistration()
        dao.deleteAllMessages()
        dao.deleteAllChats()
        dao.deleteAllCanvasItems()
        accountScopedSettingKeys.forEach { key -> dao.deleteSetting(key) }
    }

    fun logout() {
        viewModelScope.launch {
            // Flip the auth state first so no late packet can repopulate the
            // mailbox while the account-scoped data is being removed. Keep the
            // loading flag raised until the wipe finishes so a new sign-in
            // cannot race the deletes.
            _isLoggedIn.value = false
            _isAuthLoading.value = true
            _myId.value = ""
            _myPassword.value = ""
            _userName.value = "User"
            _userAvatar.value = null
            _userBio.value = null
            _userBanner.value = null
            _userFont.value = null
            _userColor.value = null
            _authError.value = null
            _authMessage.value = null
            clearAccountData()
            _isAuthLoading.value = false
        }
    }

    fun setFontSizeMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(0.85f, 1.4f)
        viewModelScope.launch {
            _fontSizeMultiplier.value = clamped
            dao.setSetting(Setting("font_size_multiplier", clamped.toString()))
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            _highContrast.value = enabled
            dao.setSetting(Setting("high_contrast", if (enabled) "True" else "False"))
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            _reduceMotion.value = enabled
            dao.setSetting(Setting("reduce_motion", if (enabled) "True" else "False"))
        }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _hapticEnabled.value = enabled
            dao.setSetting(Setting("haptic_enabled", if (enabled) "True" else "False"))
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _soundEnabled.value = enabled
            dao.setSetting(Setting("sound_enabled", if (enabled) "True" else "False"))
        }
    }

    /**
     * Switches the in-app UI language. The platform locale is applied before
     * publishing the new value so the recomposed screens resolve strings and
     * date/number formats in the selected language on their first frame.
     */
    fun setAppLanguage(languageTag: String?) {
        val normalized = languageTag?.takeIf { tag -> supportedAppLanguageTags.contains(tag) }
        applyAppLocale(normalized)
        _appLanguageTag.value = normalized
        viewModelScope.launch {
            dao.setSetting(Setting("app_language", normalized.orEmpty()))
        }
    }

    fun setSeasonalThemePreference(preference: String) {
        val normalized = normalizeSeasonalThemePreference(preference)
        _seasonalThemePreference.value = normalized
        viewModelScope.launch {
            dao.setSetting(Setting("seasonal_theme", normalized))
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearAuthMessage() {
        _authMessage.value = null
    }

    /** Surface a one-shot user-facing notice through the shared snackbar. */
    fun showNotice(message: String) {
        _authMessage.value = message
    }

    fun deleteChat(contactId: String) {
        viewModelScope.launch {
            dao.deleteCanvasItemsForChat(contactId)
            dao.deleteMessagesForChat(contactId)
            dao.deleteChat(contactId)
        }
    }

    fun setChatPinned(contactId: String, pinned: Boolean) {
        viewModelScope.launch {
            dao.setChatPinned(contactId, pinned)
        }
    }

    fun setCurrentChat(contactId: String?) {
        currentChatId = contactId
        if (contactId != null) {
            clearUnreadCount(contactId)
        }
    }

    fun clearUnreadCount(contactId: String) {
        viewModelScope.launch {
            dao.clearUnreadCount(contactId)
            dao.markChatAsRead(contactId)
        }
    }

    fun updateDraft(contactId: String, draft: String?) {
        viewModelScope.launch {
            dao.updateDraft(contactId, draft)
        }
    }

    private fun syncProfileWithServer() {
        val id = _myId.value
        val password = _myPassword.value
        if (id.isBlank() || password.isBlank()) return
        // Re-registering updates the controller's cached profile too, so the
        // latest profile fields are sent again after a reconnect.
        connection.register(
            id,
            password,
            _userName.value,
            crypto.getPublicKeyPem(),
            _userAvatar.value,
            _userBio.value,
            _userBanner.value,
            _userFont.value,
            _userColor.value
        )
    }

    fun updateProfile(
        newName: String,
        newBio: String = _userBio.value.orEmpty(),
        newBanner: String? = _userBanner.value,
        newFont: String? = _userFont.value,
        newColor: String? = _userColor.value
    ) {
        viewModelScope.launch {
            _userName.value = newName
            dao.setSetting(Setting("user_name", newName))
            val bioValue = newBio.take(MAX_PROFILE_BIO_LENGTH)
            _userBio.value = bioValue
            dao.setSetting(Setting("user_bio", bioValue))
            // Empty strings (not null) are sent so the server clears the field.
            val bannerValue = newBanner.orEmpty()
            _userBanner.value = bannerValue
            dao.setSetting(Setting("user_banner", bannerValue))
            val fontValue = newFont.orEmpty()
            _userFont.value = fontValue
            dao.setSetting(Setting("user_font", fontValue))
            val colorValue = normalizeProfileColorSeed(newColor).orEmpty()
            _userColor.value = colorValue
            dao.setSetting(Setting("user_color", colorValue))
            syncProfileWithServer()
        }
    }

    fun updateAvatar(base64: String) {
        viewModelScope.launch {
            _userAvatar.value = base64
            dao.setSetting(Setting("user_avatar", base64))
            syncProfileWithServer()
        }
    }

    fun toggleTheme(isDark: Boolean) {
        viewModelScope.launch {
            _isDarkMode.value = isDark
            dao.setSetting(Setting("theme", if (isDark) "Dark" else "Light"))
        }
    }

    fun toggleLinkWarning(enabled: Boolean) {
        viewModelScope.launch {
            _showLinkWarning.value = enabled
            dao.setSetting(Setting("link_warning", if (enabled) "True" else "False"))
        }
    }

    private fun observeIncomingPackets() {
        viewModelScope.launch {
            connection.incomingPackets.collect { packet ->
                when (packet.action) {
                    "account_created" -> {
                        val assignedId = packet.id
                        val assignedPwd = packet.password
                        if (assignedId != null && assignedPwd != null) {
                            handleAuthSuccess(assignedId, assignedPwd, _userName.value)
                        }
                    }

                    "register_success" -> {
                        if (_myId.value.isNotBlank() && _myPassword.value.isNotBlank()) {
                            dao.setSetting(Setting("my_id", _myId.value))
                            dao.setSetting(Setting("my_password", _myPassword.value))
                            adoptServerProfileIfUnset(packet)
                            _isLoggedIn.value = true
                            _isAuthLoading.value = false
                            _authError.value = null
                        }
                    }

                    "auth_error" -> {
                        _isAuthLoading.value = false
                        _authError.value = packet.message
                            ?: getString(Res.string.authentication_failed)
                    }

                    "password_rotated" -> {
                        val newPwd = packet.new_password
                        if (newPwd != null) {
                            handlePasswordRotated(newPwd)
                        }
                    }

                    "incoming" -> handleIncomingPacket(packet)
                    "pub_key_response" -> handlePubKeyResponse(packet)
                    "profile_updated" -> handleProfileUpdated(packet)
                }
            }
        }
    }

    /**
     * On a fresh login the local database has no profile fields yet. Adopt the
     * values returned by the server without overwriting fields explicitly set
     * (including deliberately cleared) on this device.
     */
    private suspend fun adoptServerProfileIfUnset(packet: Packet) {
        if (_userBio.value == null && packet.bio != null) {
            _userBio.value = packet.bio
            dao.setSetting(Setting("user_bio", packet.bio))
        }
        if (_userBanner.value == null && packet.banner != null) {
            _userBanner.value = packet.banner
            dao.setSetting(Setting("user_banner", packet.banner))
        }
        if (_userFont.value == null && packet.font != null) {
            _userFont.value = packet.font
            dao.setSetting(Setting("user_font", packet.font))
        }
        if (_userColor.value == null && packet.color != null) {
            _userColor.value = packet.color
            dao.setSetting(Setting("user_color", packet.color))
        }
    }

    private suspend fun handleProfileUpdated(packet: Packet) {
        val contactId = packet.id ?: return
        val name = packet.name
        val avatar = packet.avatar?.takeIf { it.isNotBlank() }
        val bio = packet.bio?.takeIf { it.isNotBlank() }
        val banner = packet.banner?.takeIf { it.isNotBlank() }
        val font = packet.font?.takeIf { it.isNotBlank() }
        val color = normalizeProfileColorSeed(packet.color)
        val chat = dao.getChat(contactId)
        if (chat != null) {
            dao.insertChat(
                chat.copy(
                    displayName = name ?: chat.displayName,
                    avatar = avatar ?: chat.avatar,
                    bio = bio,
                    banner = banner,
                    font = font,
                    color = color
                )
            )
        }
    }

    private suspend fun handleIncomingPacket(packet: Packet) {
        if (!_isLoggedIn.value) return
        val from = packet.from ?: return
        val data = packet.data ?: return
        val type = data["type"]?.jsonPrimitive?.contentOrNull ?: return

        when (type) {
            "msg", "sticker" -> {
                val chat = dao.getChat(from) ?: return
                val contentEncrypted = data["content"]?.jsonPrimitive?.contentOrNull ?: return
                val fernetKey = chat.fernetKey ?: return
                val msgType = if (type == "sticker") {
                    "sticker"
                } else {
                    data["msg_type"]?.jsonPrimitive?.contentOrNull ?: "text"
                }
                val metadata = parseIncomingMetadata(data)

                try {
                    val decrypted = withContext(ioDispatcher) {
                        crypto.decryptFernet(contentEncrypted, fernetKey)
                    }
                    if (msgType == "canvas") {
                        handleIncomingCanvasOperation(from, decrypted)
                        return
                    }
                    val timestamp = currentTimeMillis().toString()
                    val msg = Message(
                        contactId = from,
                        senderId = from,
                        senderName = chat.displayName ?: from,
                        msgType = msgType,
                        content = decrypted,
                        timestamp = timestamp,
                        metadata = encodeMessageMetadata(metadata)
                    )
                    dao.insertMessage(msg)

                    // QoL fix: only increment unread count if the user is not in this chat.
                    val unreadIncrement = if (currentChatId == from) 0 else 1
                    val preview = when (msgType) {
                        "text" -> markdownToPlainText(decrypted).ifBlank { decrypted }
                        "image" -> getString(Res.string.notification_sent_photo)
                        "voice" -> getString(Res.string.notification_sent_voice)
                        else -> getString(Res.string.notification_sent_sticker)
                    }
                    dao.updateLastMessage(from, preview, msg.timestamp, unreadIncrement)
                    if (_soundEnabled.value) {
                        appSoundEffects.playMessageIncoming()
                    }
                } catch (e: Exception) {
                    println("Vesta: failed to handle incoming message: ${e.message}")
                }
            }

            "chunk" -> {
                val msgId = data["msg_id"]?.jsonPrimitive?.contentOrNull ?: return
                val index = data["index"]?.jsonPrimitive?.int ?: return
                val total = data["total"]?.jsonPrimitive?.int ?: return
                val chunkContent = data["content"]?.jsonPrimitive?.contentOrNull ?: return
                if (total <= 0 || total > MAX_CHUNKS || index !in 0 until total) return

                val key = "$from:$msgId"
                val buffer = incomingChunks.getOrPut(key) {
                    IncomingChunkBuffer(
                        total = total,
                        msgType = data["msg_type"]?.jsonPrimitive?.contentOrNull ?: "text",
                        senderName = data["sender_name"]?.jsonPrimitive?.contentOrNull,
                        metadata = parseIncomingMetadata(data)
                    )
                }
                buffer.chunks[index] = chunkContent

                if (buffer.chunks.size == buffer.total) {
                    incomingChunks.remove(key)
                    val fullEncrypted = (0 until buffer.total).joinToString("") { buffer.chunks[it]!! }
                    val chat = dao.getChat(from) ?: return
                    val fernetKey = chat.fernetKey ?: return

                    try {
                        val decrypted = withContext(ioDispatcher) {
                            crypto.decryptFernet(fullEncrypted, fernetKey)
                        }
                        if (buffer.msgType == "canvas") {
                            handleIncomingCanvasOperation(from, decrypted)
                            return
                        }
                        val timestamp = currentTimeMillis().toString()
                        val msg = Message(
                            contactId = from,
                            senderId = from,
                            senderName = buffer.senderName ?: chat.displayName ?: from,
                            msgType = buffer.msgType,
                            content = decrypted,
                            timestamp = timestamp,
                            metadata = encodeMessageMetadata(buffer.metadata)
                        )
                        dao.insertMessage(msg)

                        val unreadIncrement = if (currentChatId == from) 0 else 1
                        val preview = when (buffer.msgType) {
                            "text" -> markdownToPlainText(decrypted).ifBlank { decrypted }
                            "image" -> getString(Res.string.notification_sent_photo)
                            "voice" -> getString(Res.string.notification_sent_voice)
                            else -> getString(Res.string.notification_sent_sticker)
                        }
                        dao.updateLastMessage(from, preview, timestamp, unreadIncrement)
                        if (_soundEnabled.value) {
                            appSoundEffects.playMessageIncoming()
                        }
                    } catch (e: Exception) {
                        println("Vesta: failed to handle chunked message: ${e.message}")
                    }
                }
            }

            "handshake" -> {
                val encryptedKey = data["key"]?.jsonPrimitive?.contentOrNull ?: return
                val peerName = data["name"]?.jsonPrimitive?.contentOrNull ?: from

                try {
                    val decryptedKey = withContext(ioDispatcher) {
                        crypto.decryptFernetKey(encryptedKey)
                    }
                    val chat = Chat(
                        contactId = from,
                        fernetKey = decryptedKey,
                        status = "active",
                        displayName = peerName,
                        lastMsgTs = currentTimeMillis().toString()
                    )
                    dao.insertChat(chat)

                    connection.sendPacket(
                        Packet(
                            action = "route",
                            to = from,
                            data = buildJsonObject {
                                put("type", "handshake_ok")
                                put("name", _userName.value)
                            }
                        )
                    )
                } catch (e: Exception) {
                    println("Vesta: handshake failed: ${e.message}")
                }
            }

            "handshake_ok" -> {
                val peerName = data["name"]?.jsonPrimitive?.contentOrNull ?: from
                val chat = dao.getChat(from)
                if (chat != null) {
                    dao.insertChat(chat.copy(displayName = peerName, status = "active"))
                }
            }
        }
    }

    private suspend fun handlePubKeyResponse(packet: Packet) {
        val target = packet.target ?: return
        val peerPubKey = packet.pub_key ?: return

        try {
            val (sessionKey, encryptedKey) = withContext(ioDispatcher) {
                val sKey = crypto.generateFernetKey()
                val eKey = crypto.encryptFernetKey(sKey, peerPubKey)
                sKey to eKey
            }

            val existingChat = dao.getChat(target)
            val peerAvatar = packet.avatar?.takeIf { it.isNotBlank() }
            val peerBio = packet.bio?.takeIf { it.isNotBlank() }
            val peerBanner = packet.banner?.takeIf { it.isNotBlank() }
            val peerFont = packet.font?.takeIf { it.isNotBlank() }
            val peerColor = normalizeProfileColorSeed(packet.color)
            val chat = existingChat?.copy(
                fernetKey = sessionKey,
                status = "pending",
                displayName = packet.name ?: existingChat.displayName,
                avatar = peerAvatar ?: existingChat.avatar,
                bio = peerBio,
                banner = peerBanner,
                font = peerFont,
                color = peerColor,
                lastMsgTs = currentTimeMillis().toString()
            ) ?: Chat(
                contactId = target,
                fernetKey = sessionKey,
                status = "pending",
                displayName = packet.name ?: target,
                avatar = peerAvatar,
                bio = peerBio,
                banner = peerBanner,
                font = peerFont,
                color = peerColor,
                lastMsgTs = currentTimeMillis().toString()
            )
            dao.insertChat(chat)

            connection.sendPacket(
                Packet(
                    action = "route",
                    to = target,
                    data = buildJsonObject {
                        put("type", "handshake")
                        put("key", encryptedKey)
                        put("name", _userName.value)
                    }
                )
            )
        } catch (e: Exception) {
            println("Vesta: key exchange failed: ${e.message}")
        }
    }

    fun sendMessage(
        contactId: String,
        content: String,
        isImage: Boolean = false,
        isVoice: Boolean = false,
        voiceDurationMs: Long? = null,
        replyTo: Message? = null
    ) {
        viewModelScope.launch {
            val chat = dao.getChat(contactId) ?: return@launch
            val fernetKey = chat.fernetKey ?: return@launch
            val metadata = buildOutgoingMetadata(replyTo, voiceDurationMs)
            val timestamp = currentTimeMillis().toString()

            try {
                val encrypted = withContext(ioDispatcher) {
                    crypto.encryptFernet(content, fernetKey)
                }

                val msgType = when {
                    isImage -> "image"
                    isVoice -> "voice"
                    else -> "text"
                }
                val maxChunkSize = 12000 // 12 KB

                if (encrypted.length <= maxChunkSize) {
                    val success = connection.sendPacket(
                        Packet(
                            action = "route",
                            to = contactId,
                            data = buildJsonObject {
                                put("type", "msg")
                                put("msg_type", msgType)
                                put("content", encrypted)
                                put("sender_name", _userName.value)
                                metadata.putInto(this)
                            }
                        )
                    )
                    if (success) {
                        insertLocalMessage(contactId, content, msgType, metadata, timestamp)
                        val preview = previewFor(content, msgType)
                        dao.updateLastMessage(contactId, preview, timestamp, 0)
                    }
                } else {
                    val msgId = randomUuid()
                    val chunks = encrypted.chunked(maxChunkSize)
                    val total = chunks.size
                    var allSuccess = true

                    for ((index, chunkContent) in chunks.withIndex()) {
                        val success = connection.sendPacket(
                            Packet(
                                action = "route",
                                to = contactId,
                                data = buildJsonObject {
                                    put("type", "chunk")
                                    put("msg_id", msgId)
                                    put("index", index)
                                    put("total", total)
                                    put("msg_type", msgType)
                                    put("content", chunkContent)
                                    put("sender_name", _userName.value)
                                    metadata.putInto(this)
                                }
                            )
                        )
                        if (!success) {
                            allSuccess = false
                            break
                        }
                    }

                    if (allSuccess) {
                        insertLocalMessage(contactId, content, msgType, metadata, timestamp)
                        val preview = previewFor(content, msgType)
                        dao.updateLastMessage(contactId, preview, timestamp, 0)
                    }
                }
            } catch (e: Exception) {
                println("Vesta: failed to send message: ${e.message}")
            }
        }
    }

    fun sendSticker(contactId: String, stickerType: String, replyTo: Message? = null) {
        viewModelScope.launch {
            val chat = dao.getChat(contactId) ?: return@launch
            val fernetKey = chat.fernetKey ?: return@launch
            val metadata = buildOutgoingMetadata(replyTo)
            val timestamp = currentTimeMillis().toString()

            val stickerContent = when (stickerType) {
                "time" -> "TIME:${formatStickerTime()}"
                "date" -> "DATE:${formatStickerDate()}"
                "location" -> {
                    val raw = runCatching { getLocationLabel() }.getOrNull()
                    val label = when {
                        raw == null || raw == LOCATION_ERROR ->
                            getString(Res.string.sticker_value_error)
                        raw.isBlank() || raw == LOCATION_UNKNOWN ->
                            getString(Res.string.sticker_value_unknown)
                        else -> raw
                    }
                    "LOC:$label"
                }
                "battery" -> {
                    val level = runCatching { getBatteryLevelPercent() }.getOrDefault(-1)
                    if (level >= 0) {
                        "BATT:$level%"
                    } else {
                        "BATT:${getString(Res.string.sticker_value_unknown)}"
                    }
                }
                "device" -> "DEV:${getDeviceName()}"
                "greet" -> "GREET:${getString(Res.string.sticker_greeting_hello)}"
                "status" -> "STAT:${getString(Res.string.sticker_status_secure)}"
                else -> return@launch
            }

            try {
                val encrypted = withContext(ioDispatcher) {
                    crypto.encryptFernet(stickerContent, fernetKey)
                }

                val success = connection.sendPacket(
                    Packet(
                        action = "route",
                        to = contactId,
                        data = buildJsonObject {
                            put("type", "sticker")
                            put("content", encrypted)
                            put("sender_name", _userName.value)
                            metadata.putInto(this)
                        }
                    )
                )

                if (success) {
                    insertLocalMessage(contactId, stickerContent, "sticker", metadata, timestamp)
                    dao.updateLastMessage(
                        contactId,
                        getString(Res.string.notification_sent_sticker),
                        timestamp,
                        0
                    )
                }
            } catch (e: Exception) {
                println("Vesta: failed to send sticker: ${e.message}")
            }
        }
    }

    private suspend fun insertLocalMessage(
        contactId: String,
        content: String,
        msgType: String,
        metadata: MessageMetadata,
        timestamp: String
    ) {
        val msg = Message(
            contactId = contactId,
            senderId = _myId.value,
            senderName = _userName.value,
            msgType = msgType,
            content = content,
            timestamp = timestamp,
            metadata = encodeMessageMetadata(metadata)
        )
        dao.insertMessage(msg)
    }

    private fun buildOutgoingMetadata(
        replyTo: Message?,
        voiceDurationMs: Long? = null
    ): MessageMetadata {
        val uid = randomUuid()
        if (replyTo == null) {
            return MessageMetadata(uid = uid, voiceDurationMs = voiceDurationMs)
        }

        val targetMeta = decodeMessageMetadata(replyTo.metadata)
        val targetUid = replyTo.stableId()
        val rootUid = targetMeta?.threadRoot?.takeIf { it.isNotBlank() } ?: targetUid
        val preview = if (replyTo.msgType == "text") {
            markdownToPlainText(replyTo.content)
                .ifBlank { replyTo.content }
                .take(CITATION_PREVIEW_LIMIT)
        } else {
            null
        }
        val senderName = if (replyTo.senderId == _myId.value) {
            _userName.value
        } else {
            replyTo.senderName
        }

        return MessageMetadata(
            uid = uid,
            replyTo = targetUid,
            replySenderId = replyTo.senderId,
            replySender = senderName,
            replyPreview = preview,
            replyType = replyTo.msgType,
            threadRoot = rootUid,
            voiceDurationMs = voiceDurationMs
        )
    }

    private suspend fun previewFor(content: String, msgType: String): String =
        when (msgType) {
            "text" -> markdownToPlainText(content).ifBlank { content }
            "image" -> getString(Res.string.notification_sent_photo)
            "voice" -> getString(Res.string.notification_sent_voice)
            else -> getString(Res.string.notification_sent_sticker)
        }

    fun getCanvasItems(contactId: String) = dao.getCanvasItems(contactId)

    private suspend fun applyCanvasOperation(contactId: String, operation: CanvasOperation): Boolean {
        return when (operation.op) {
            "put" -> {
                val existing = dao.getCanvasItem(contactId, operation.uid)
                val fallbackZ = (dao.maxCanvasZIndex(contactId) ?: 0) + 1
                val item = operation.resolveCanvasPut(
                    contactId = contactId,
                    existing = existing,
                    fallbackZIndex = fallbackZ,
                    now = currentTimeMillis()
                ) ?: return false
                dao.upsertCanvasItem(item)
                true
            }

            "patch" -> {
                val existing = dao.getCanvasItem(contactId, operation.uid) ?: return false
                val updated = operation.resolveCanvasPatch(existing, currentTimeMillis()) ?: return false
                dao.upsertCanvasItem(updated)
                true
            }

            "delete" -> {
                dao.getCanvasItem(contactId, operation.uid) ?: return false
                dao.deleteCanvasItem(contactId, operation.uid)
                true
            }

            else -> false
        }
    }

    private suspend fun handleIncomingCanvasOperation(contactId: String, payload: String) {
        val operation = decodeCanvasOperation(payload) ?: return
        if (!applyCanvasOperation(contactId, operation)) return
        val unreadIncrement = if (currentChatId == contactId) {
            0
        } else if (operation.op == "put") {
            1
        } else {
            0
        }
        dao.updateLastMessage(
            contactId,
            getString(Res.string.canvas_updated_preview),
            currentTimeMillis().toString(),
            unreadIncrement
        )
        if (operation.op == "put" && _soundEnabled.value) {
            appSoundEffects.playMessageIncoming()
        }
    }

    private suspend fun notifyCanvasFailure() {
        showNotice(getString(Res.string.canvas_update_failed))
    }

    private suspend fun sendCanvasOperationLocked(
        contactId: String,
        operation: CanvasOperation
    ): Boolean {
        val chat = dao.getChat(contactId) ?: return false
        val fernetKey = chat.fernetKey ?: return false
        return try {
            val payload = encodeCanvasOperation(operation)
            val encrypted = withContext(ioDispatcher) {
                crypto.encryptFernet(payload, fernetKey)
            }
            val myName = _userName.value
            val maxChunkSize = 12000
            if (encrypted.length <= maxChunkSize) {
                connection.sendPacket(
                    Packet(
                        action = "route",
                        to = contactId,
                        data = buildJsonObject {
                            put("type", "msg")
                            put("msg_type", "canvas")
                            put("content", encrypted)
                            put("sender_name", myName)
                        }
                    )
                )
            } else {
                val msgId = randomUuid()
                val chunks = encrypted.chunked(maxChunkSize)
                var allSuccess = true
                for ((index, chunk) in chunks.withIndex()) {
                    val success = connection.sendPacket(
                        Packet(
                            action = "route",
                            to = contactId,
                            data = buildJsonObject {
                                put("type", "chunk")
                                put("msg_id", msgId)
                                put("index", index)
                                put("total", chunks.size)
                                put("msg_type", "canvas")
                                put("content", chunk)
                                put("sender_name", myName)
                            }
                        )
                    )
                    if (!success) {
                        allSuccess = false
                        break
                    }
                }
                allSuccess
            }
        } catch (e: Exception) {
            println("Vesta: failed to send canvas operation: ${e.message}")
            false
        }
    }

    private suspend fun updateCanvasPreview(contactId: String) {
        dao.updateLastMessage(
            contactId,
            getString(Res.string.canvas_updated_preview),
            currentTimeMillis().toString(),
            0
        )
    }

    fun addCanvasNote(contactId: String, text: String, x: Float, y: Float, color: String) {
        val noteText = text.trim().take(MAX_CANVAS_TEXT_LENGTH)
        if (noteText.isEmpty()) return
        viewModelScope.launch {
            canvasSendMutex.withLock {
                val now = currentTimeMillis()
                val zIndex = (dao.maxCanvasZIndex(contactId) ?: 0) + 1
                val operation = CanvasOperation(
                    op = "put",
                    uid = randomUuid(),
                    kind = CANVAS_KIND_TEXT,
                    text = noteText,
                    x = x,
                    y = y,
                    width = CANVAS_DEFAULT_NOTE_WIDTH,
                    height = CANVAS_DEFAULT_NOTE_HEIGHT,
                    zIndex = zIndex,
                    color = color.takeIf { it in canvasNoteColorKeys } ?: canvasNoteColorKeys.first(),
                    authorId = _myId.value,
                    authorName = _userName.value,
                    createdAt = now,
                    updatedAt = now
                )
                if (!applyCanvasOperation(contactId, operation)) return@withLock
                if (sendCanvasOperationLocked(contactId, operation)) {
                    updateCanvasPreview(contactId)
                } else {
                    dao.deleteCanvasItem(contactId, operation.uid)
                    notifyCanvasFailure()
                }
            }
        }
    }

    fun addCanvasImage(
        contactId: String,
        kind: String,
        imageBase64: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        if (kind != CANVAS_KIND_IMAGE && kind != CANVAS_KIND_GIF) return
        if (imageBase64.isBlank() || imageBase64.length > MAX_CANVAS_IMAGE_BASE64_LENGTH) return
        viewModelScope.launch {
            canvasSendMutex.withLock {
                val now = currentTimeMillis()
                val zIndex = (dao.maxCanvasZIndex(contactId) ?: 0) + 1
                val operation = CanvasOperation(
                    op = "put",
                    uid = randomUuid(),
                    kind = kind,
                    image = imageBase64,
                    x = x,
                    y = y,
                    width = width.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE),
                    height = height.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE),
                    zIndex = zIndex,
                    authorId = _myId.value,
                    authorName = _userName.value,
                    createdAt = now,
                    updatedAt = now
                )
                if (!applyCanvasOperation(contactId, operation)) return@withLock
                if (sendCanvasOperationLocked(contactId, operation)) {
                    updateCanvasPreview(contactId)
                } else {
                    dao.deleteCanvasItem(contactId, operation.uid)
                    notifyCanvasFailure()
                }
            }
        }
    }

    fun updateCanvasItem(contactId: String, item: CanvasItem) {
        viewModelScope.launch {
            canvasSendMutex.withLock {
                val existing = dao.getCanvasItem(contactId, item.uid) ?: return@withLock
                val now = currentTimeMillis()
                val nextX = item.x.takeIf { it.isFinite() } ?: existing.x
                val nextY = item.y.takeIf { it.isFinite() } ?: existing.y
                val nextWidth = item.width
                    .takeIf { it.isFinite() && it > 0f }
                    ?.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
                    ?: existing.width
                val nextHeight = item.height
                    .takeIf { it.isFinite() && it > 0f }
                    ?.coerceIn(CANVAS_MIN_ITEM_SIZE, CANVAS_MAX_ITEM_SIZE)
                    ?: existing.height
                val nextText = if (existing.kind == CANVAS_KIND_TEXT) {
                    item.text?.trim()?.take(MAX_CANVAS_TEXT_LENGTH)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val nextColor = item.color?.takeIf { it in canvasNoteColorKeys }
                val operation = CanvasOperation(
                    op = "patch",
                    uid = existing.uid,
                    x = nextX.takeIf { it != existing.x },
                    y = nextY.takeIf { it != existing.y },
                    width = nextWidth.takeIf { it != existing.width },
                    height = nextHeight.takeIf { it != existing.height },
                    text = nextText?.takeIf { it != existing.text },
                    color = nextColor?.takeIf { it != existing.color },
                    updatedAt = now
                )
                val updated = operation.resolveCanvasPatch(existing, now) ?: return@withLock
                if (updated.copy(updatedAt = existing.updatedAt) == existing) return@withLock
                dao.upsertCanvasItem(updated)
                if (sendCanvasOperationLocked(contactId, operation)) {
                    updateCanvasPreview(contactId)
                } else {
                    dao.upsertCanvasItem(existing)
                    notifyCanvasFailure()
                }
            }
        }
    }

    fun deleteCanvasItem(contactId: String, uid: String) {
        viewModelScope.launch {
            canvasSendMutex.withLock {
                val existing = dao.getCanvasItem(contactId, uid) ?: return@withLock
                dao.deleteCanvasItem(contactId, uid)
                if (sendCanvasOperationLocked(contactId, CanvasOperation(op = "delete", uid = uid))) {
                    updateCanvasPreview(contactId)
                } else {
                    dao.upsertCanvasItem(existing)
                    notifyCanvasFailure()
                }
            }
        }
    }

    fun addContact(targetId: String) {
        viewModelScope.launch {
            connection.sendPacket(
                Packet(
                    action = "get_pub_key",
                    target = targetId.uppercase()
                )
            )
        }
    }

    fun getMessages(contactId: String) = dao.getMessages(contactId)
}
