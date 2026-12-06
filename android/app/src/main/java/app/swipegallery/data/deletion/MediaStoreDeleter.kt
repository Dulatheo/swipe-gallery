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

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun moveToTrash(items: List<MediaItem>): DeletionResult {
        val existing = existingIds(items.map(MediaItem::id))
        val targets = items.filter { it.id in existing }
        if (targets.isEmpty()) return DeletionResult.Deleted(items.map(MediaItem::id), movedToTrash = true)
        val request = MediaStore.createTrashRequest(resolver, targets.map { Uri.parse(it.uri) }, true)
        if (!consent.ask(request.intentSender)) return DeletionResult.Cancelled
        // Confirmed: whatever is no longer visible (trashed or gone) counts as deleted.
        val left = existingIds(targets.map(MediaItem::id))
        return DeletionResult.Deleted(items.map(MediaItem::id).filterNot { it in left }, movedToTrash = true)
    }

    private suspend fun deleteOneByOne(items: List<MediaItem>): DeletionResult {
        val done = mutableListOf<Long>()
        for (item in items) {
            if (!deleteItem(Uri.parse(item.uri))) {
                return if (done.isEmpty()) DeletionResult.Cancelled else DeletionResult.Deleted(done, movedToTrash = false)
            }
            done += item.id
        }
        return DeletionResult.Deleted(done, movedToTrash = false)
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
    }
}
