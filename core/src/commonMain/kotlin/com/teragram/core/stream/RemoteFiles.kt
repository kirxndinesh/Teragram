package com.teragram.core.stream

import kotlinx.coroutines.flow.Flow

/** What TDLib says about one file right now (TDLib's `file` + `localFile`, reduced). */
data class FileState(
    val id: Int,
    /** Size in bytes; 0 while unknown. */
    val size: Long,
    /** Local path of the (partial) file; empty until a download has started. */
    val path: String,
    val downloadOffset: Long,
    val downloadedPrefixSize: Long,
    val complete: Boolean,
    val active: Boolean,
    /** Bytes uploaded so far (uploads only). */
    val uploadedSize: Long = 0,
) {
    fun toWindow() = DownloadWindow(size, downloadOffset, downloadedPrefixSize, complete, active)
}

/**
 * The four TDLib file calls streaming needs. `TelegramSession` implements it; tests use a fake
 * that models TDLib's one-window-per-file download (docs/TESTING.md, seek matrix offline).
 */
interface RemoteFiles {
    suspend fun fileState(fileId: Int): FileState?

    /** Re-aims the file's single download at [offset]; the last request wins. */
    suspend fun downloadFrom(fileId: Int, offset: Long): FileState?

    /** Bytes on disk starting exactly at [offset], wherever the current download is. */
    suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long

    /** Every change to [fileId]'s download. No replay: subscribe before acting. */
    fun fileStates(fileId: Int): Flow<FileState>
}
