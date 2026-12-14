package com.teragram.core.telegram

import com.teragram.core.auth.AuthError
import com.teragram.core.auth.AuthState
import com.teragram.core.media.VideoItem
import com.teragram.core.stream.FileState
import com.teragram.core.stream.RemoteFiles
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.AuthenticationCodeTypeSms
import dev.g000sha256.tdl.dto.AuthenticationCodeTypeTelegramMessage
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateClosing
import dev.g000sha256.tdl.dto.AuthorizationStateLoggingOut
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.AuthorizationStateWaitCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailAddress
import dev.g000sha256.tdl.dto.AuthorizationStateWaitEmailCode
import dev.g000sha256.tdl.dto.AuthorizationStateWaitOtherDeviceConfirmation
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPassword
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPhoneNumber
import dev.g000sha256.tdl.dto.AuthorizationStateWaitPremiumPurchase
import dev.g000sha256.tdl.dto.AuthorizationStateWaitRegistration
import dev.g000sha256.tdl.dto.AuthorizationStateWaitTdlibParameters
import dev.g000sha256.tdl.dto.File
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.SearchMessagesFilter
import dev.g000sha256.tdl.dto.SearchMessagesFilterDocument
import dev.g000sha256.tdl.dto.SearchMessagesFilterVideo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File as JFile

/** Where this account's TDLib data lives, and how the device describes itself to Telegram. */
data class SessionConfig(
    val dataDirectory: JFile,
    /** Encrypts TDLib's database at rest (TG-P0-01). */
    val databaseKey: DatabaseKey,
    val deviceModel: String,
    val systemVersion: String,
    val applicationVersion: String,
    val languageCode: String = "en",
    /** Telegram's test servers. Phase 0 tests use a test account (RULES.md §8). */
    val useTestDc: Boolean = false,
)

/**
 * One signed-in (or signing-in) Telegram account, over TDLib.
 *
 * The only place that talks to `tdl-coroutines` for auth and files (ARCHITECTURE.md §3).
 * Never logs or stores phone numbers, codes or passwords (RULES.md §3).
 */
class TelegramSession(
    private val config: SessionConfig,
    private val scope: CoroutineScope,
) : RemoteFiles {
    private var client: TdlClient = TdlClient.create()
    private var updatesJob: Job? = null

    private val _authState = MutableStateFlow<AuthState>(AuthState.Starting)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _authError = MutableStateFlow<AuthError?>(null)
    val authError: StateFlow<AuthError?> = _authError.asStateFlow()

    /** The current TDLib client, for the other Telegram adapters in this module. */
    internal val td: TdlClient get() = client

    /** Every file update TDLib sends, for streaming and transfers. */
    val fileUpdates: Flow<File> get() = client.fileUpdates.map { it.file }

    /** Subscribe before the first request: TDLib's update flows have no replay. */
    fun start() {
        if (BuildCredentials.API_ID == 0 || BuildCredentials.API_HASH.isEmpty()) {
            _authState.value = AuthState.MissingCredentials
            return
        }
        updatesJob?.cancel()
        val c = client
        updatesJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            c.authorizationStateUpdates.collect { onAuthorizationState(it.authorizationState) }
        }
        scope.launch {
            c.setLogVerbosityLevel(newVerbosityLevel = 1)
            when (val r = c.getAuthorizationState()) {
                is TdlResult.Success -> onAuthorizationState(r.result)
                is TdlResult.Failure -> fail(r)
            }
        }
    }

    private suspend fun onAuthorizationState(state: AuthorizationState) {
        _authState.value = when (state) {
            is AuthorizationStateWaitTdlibParameters -> {
                sendParameters()
                AuthState.Starting
            }
            is AuthorizationStateWaitPhoneNumber -> AuthState.WaitPhone
            is AuthorizationStateWaitOtherDeviceConfirmation -> AuthState.WaitQr(state.link)
            is AuthorizationStateWaitCode -> {
                val info = state.codeInfo
                val length = when (val t = info.type) {
                    is AuthenticationCodeTypeTelegramMessage -> t.length
                    is AuthenticationCodeTypeSms -> t.length
                    else -> 0
                }
                AuthState.WaitCode(
                    phoneNumber = info.phoneNumber,
                    codeLength = length,
                    sentToTelegramApp = info.type is AuthenticationCodeTypeTelegramMessage,
                    resendAfterSeconds = info.timeout,
                )
            }
            is AuthorizationStateWaitPassword -> AuthState.WaitPassword(state.passwordHint)
            is AuthorizationStateReady -> AuthState.Ready(displayName())
            is AuthorizationStateWaitEmailAddress, is AuthorizationStateWaitEmailCode ->
                AuthState.Unsupported("email sign-in")
            is AuthorizationStateWaitRegistration -> AuthState.Unsupported("creating a new Telegram account")
            is AuthorizationStateWaitPremiumPurchase -> AuthState.Unsupported("a Telegram Premium purchase")
            is AuthorizationStateLoggingOut, is AuthorizationStateClosing -> AuthState.LoggingOut
            is AuthorizationStateClosed -> {
                // A closed client can't be reused. Start a fresh one so the user can sign in again.
                client = TdlClient.create()
                start()
                AuthState.Starting
            }
            else -> AuthState.Unsupported(state::class.simpleName ?: "unknown step")
        }
    }

    private suspend fun sendParameters() {
        val db = JFile(config.dataDirectory, "td-db")
        if (config.databaseKey.createdNow && db.exists()) {
            // A database from before the key existed (or from a lost key) can't be opened with it.
            // Start a clean session: the user signs in again; nothing in Telegram is affected.
            db.deleteRecursively()
        }
        db.mkdirs()
        val files = JFile(config.dataDirectory, "td-files").apply { mkdirs() }
        val r = client.setTdlibParameters(
            useTestDc = config.useTestDc,
            databaseDirectory = db.absolutePath,
            filesDirectory = files.absolutePath,
            databaseEncryptionKey = config.databaseKey.bytes,
            useFileDatabase = true,
            useChatInfoDatabase = true,
            useMessageDatabase = true,
            useSecretChats = false,
            apiId = BuildCredentials.API_ID,
            apiHash = BuildCredentials.API_HASH,
            systemLanguageCode = config.languageCode,
            deviceModel = config.deviceModel,
            systemVersion = config.systemVersion,
            applicationVersion = config.applicationVersion,
        )
        if (r is TdlResult.Failure) fail(r)
    }

    private suspend fun displayName(): String = when (val r = client.getMe()) {
        is TdlResult.Success -> listOf(r.result.firstName, r.result.lastName).filter { it.isNotBlank() }.joinToString(" ")
        is TdlResult.Failure -> ""
    }

    // ---- Sign-in actions. Each returns true on success; errors land in [authError]. ----

    suspend fun submitPhone(phoneNumber: String): Boolean =
        run { client.setAuthenticationPhoneNumber(phoneNumber = phoneNumber.filter { it.isDigit() || it == '+' }, settings = null) }

    suspend fun requestQr(): Boolean = run { client.requestQrCodeAuthentication(otherUserIds = LongArray(0)) }

    suspend fun submitCode(code: String): Boolean = run { client.checkAuthenticationCode(code = code.trim()) }

    suspend fun submitPassword(password: String): Boolean = run { client.checkAuthenticationPassword(password = password) }

    suspend fun logOut(): Boolean = run { client.logOut() }

    fun clearError() {
        _authError.value = null
    }

    private suspend fun <T> run(block: suspend () -> TdlResult<T>): Boolean {
        _authError.value = null
        return when (val r = block()) {
            is TdlResult.Success -> true
            is TdlResult.Failure -> {
                fail(r)
                false
            }
        }
    }

    private fun fail(r: TdlResult.Failure) {
        _authError.value = AuthError(friendlyError(r.code, r.message))
    }

    // ---- Files ----

    /** Videos in Saved Messages: Telegram videos plus video files sent as documents (e.g. MKV). */
    suspend fun savedMessagesVideos(limit: Int = 100): List<VideoItem> {
        val me = (client.getMe() as? TdlResult.Success)?.result ?: return emptyList()
        val chat = (client.createPrivateChat(userId = me.id, force = false) as? TdlResult.Success)?.result ?: return emptyList()
        val found = search(chat.id, SearchMessagesFilterVideo(), limit) + search(chat.id, SearchMessagesFilterDocument(), limit)
        return found.mapNotNull(::toVideoItem).sortedByDescending { it.messageId }
    }

    private suspend fun search(chatId: Long, filter: SearchMessagesFilter, limit: Int): List<Message> {
        val r = client.searchChatMessages(
            chatId = chatId,
            topicId = null,
            query = "",
            senderId = null,
            fromMessageId = 0,
            offset = 0,
            limit = limit,
            filter = filter,
        )
        return (r as? TdlResult.Success)?.result?.messages?.toList().orEmpty()
    }

    private fun toVideoItem(m: Message): VideoItem? = when (val c = m.content) {
        is MessageVideo -> VideoItem(
            chatId = m.chatId, messageId = m.id, fileId = c.video.video.id,
            name = c.video.fileName.ifBlank { "Video ${m.id}" },
            sizeBytes = c.video.video.size.takeIf { it > 0 } ?: c.video.video.expectedSize,
            mimeType = c.video.mimeType, durationSeconds = c.video.duration,
            width = c.video.width, height = c.video.height,
        )
        is MessageDocument -> {
            val d = c.document
            val looksLikeVideo = d.mimeType.startsWith("video/") ||
                d.fileName.substringAfterLast('.', "").lowercase() in VIDEO_EXTENSIONS
            if (!looksLikeVideo) null else VideoItem(
                chatId = m.chatId, messageId = m.id, fileId = d.document.id,
                name = d.fileName.ifBlank { "File ${m.id}" },
                sizeBytes = d.document.size.takeIf { it > 0 } ?: d.document.expectedSize,
                mimeType = d.mimeType, durationSeconds = 0, width = 0, height = 0,
            )
        }
        else -> null
    }

    override suspend fun fileState(fileId: Int): FileState? =
        (client.getFile(fileId = fileId) as? TdlResult.Success)?.result?.toState()

    /** Points TDLib's download of [fileId] at [offset] (limit 0 = to the end), highest priority. */
    override suspend fun downloadFrom(fileId: Int, offset: Long): FileState? =
        (client.downloadFile(fileId = fileId, priority = 32, offset = offset, limit = 0, synchronous = false) as? TdlResult.Success)
            ?.result?.toState()

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long =
        (client.getFileDownloadedPrefixSize(fileId = fileId, offset = offset) as? TdlResult.Success)?.result?.size ?: 0

    override fun fileStates(fileId: Int): Flow<FileState> = fileUpdates.filter { it.id == fileId }.map { it.toState() }

    private fun File.toState() = FileState(
        id = id,
        size = if (size > 0) size else expectedSize,
        path = local.path,
        downloadOffset = local.downloadOffset,
        downloadedPrefixSize = local.downloadedPrefixSize,
        complete = local.isDownloadingCompleted,
        active = local.isDownloadingActive,
        uploadedSize = remote.uploadedSize,
    )

    private companion object {
        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "avi", "m4v", "ts", "m2ts", "wmv", "flv", "mpg", "mpeg", "3gp")

        fun friendlyError(code: Int, message: String): String = when {
            message.contains("PHONE_NUMBER_INVALID") -> "That phone number doesn't look right. Include the country code, like +91…"
            message.contains("PHONE_CODE_INVALID") -> "That code isn't right. Check it and try again."
            message.contains("PHONE_CODE_EXPIRED") -> "That code has expired. Ask for a new one."
            message.contains("PASSWORD_HASH_INVALID") -> "That password isn't right."
            message.contains("FLOOD_WAIT") || code == 429 -> "Telegram asked us to wait before trying again. ${message.substringAfter("FLOOD_WAIT_", "").takeIf { it.all(Char::isDigit) && it.isNotEmpty() }?.let { "Try again in $it seconds." } ?: ""}".trim()
            message.contains("API_ID_INVALID") -> "This build's Telegram API ID or hash is wrong. Check local.properties."
            else -> "Telegram said: $message"
        }
    }
}
