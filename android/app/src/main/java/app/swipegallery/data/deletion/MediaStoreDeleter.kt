package app.swipegallery.data.deletion

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import androidx.annotation.RequiresApi
import app.swipegallery.domain.MediaDeleter
import app.swipegallery.domain.model.DeletionResult
import app.swipegallery.domain.model.MediaItem
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Deletes through MediaStore:
 * - Android 11+: one system dialog, items go to the trash for 30 days (`createTrashRequest`);
 * - Android 10: a system dialog per item the app did not create (`RecoverableSecurityException`), deleted for good;
 * - Android 8–9: deleted for good with the storage permission, no system dialog.
 *
 * [DeletionResult.Deleted] lists every requested id that is no longer in the library, including ones that were already gone.
 */
class MediaStoreDeleter(
    private val resolver: ContentResolver,
    private val consent: UserConsentBridge,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : MediaDeleter {
    override val systemConfirms: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    override suspend fun delete(items: List<MediaItem>): DeletionResult = try {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> moveToTrash(items)
            else -> deleteOneByOne(items)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Exception
    ) {
        DeletionResult.Failed
    }

    /** One system dialog per [TRASH_BATCH] items (the platform's request limit); finished batches count even if a later one is declined. */
    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun moveToTrash(items: List<MediaItem>): DeletionResult {
        val existing = existingIds(items.map(MediaItem::id))
        // Requested but already gone: counts as deleted.
        val done = items.map(MediaItem::id).filterNot { it in existing }.toMutableList()
        val batches = items.filter { it.id in existing }.chunked(TRASH_BATCH)
        var confirmedAny = batches.isEmpty()
        var failed = false
        for (batch in batches) {
            val confirmed =
                try {
                    val request = MediaStore.createTrashRequest(resolver, batch.map { Uri.parse(it.uri) }, true)
                    consent.ask(request.intentSender)
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception
                ) {
                    failed = true
                    false
                }
            if (!confirmed) break
            confirmedAny = true
            // Confirmed: whatever is no longer visible (trashed or gone) counts as deleted.
            val left = existingIds(batch.map(MediaItem::id))
            done += batch.map(MediaItem::id).filterNot { it in left }
        }
        return when {
            confirmedAny -> DeletionResult.Deleted(done, movedToTrash = true)
            failed -> DeletionResult.Failed
            else -> DeletionResult.Cancelled
        }
    }

    /** Stops at the first declined dialog or error; whatever was deleted before that still counts. */
    private suspend fun deleteOneByOne(items: List<MediaItem>): DeletionResult {
        val done = mutableListOf<Long>()
        var failed = false
        for (item in items) {
            val deleted =
                try {
                    deleteItem(Uri.parse(item.uri))
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception
                ) {
                    failed = true
                    false
                }
            if (!deleted) break
            done += item.id
        }
        return when {
            done.isNotEmpty() -> DeletionResult.Deleted(done, movedToTrash = false)
            failed -> DeletionResult.Failed
            else -> DeletionResult.Cancelled
        }
    }

    /** False when the user declined the system dialog. A missing item counts as deleted. */
    private suspend fun deleteItem(uri: Uri): Boolean {
        try {
            withContext(io) { resolver.delete(uri, null, null) }
            return true
        } catch (e: SecurityException) {
            val recoverable = (e as? RecoverableSecurityException).takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q } ?: throw e
            if (!consent.ask(recoverable.userAction.actionIntent.intentSender)) return false
            withContext(io) { resolver.delete(uri, null, null) }
            return true
        }
    }

    private suspend fun existingIds(ids: List<Long>): Set<Long> = withContext(io) {
        val found = HashSet<Long>()
        ids.chunked(QUERY_CHUNK).forEach { chunk ->
            val selection = "${FileColumns._ID} IN (${chunk.joinToString(",") { "?" }})"
            val args = chunk.map(Long::toString).toTypedArray()
            resolver.query(MediaStore.Files.getContentUri("external"), arrayOf(FileColumns._ID), selection, args, null)?.use { cursor ->
                while (cursor.moveToNext()) found += cursor.getLong(0)
            }
        }
        found
    }

    private companion object {
        const val QUERY_CHUNK = 500

        /** `createTrashRequest` refuses more than 2 000 uris on Android 16+. */
        const val TRASH_BATCH = 2_000
    }
}
