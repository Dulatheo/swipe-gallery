package app.swipegallery.data.deletion

import android.content.IntentSender
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Passes system confirmation dialogs from the data layer to the visible activity and waits for the answer.
 * Lives in the app container, so an answer still arrives if the activity is recreated while the dialog is open.
 */
class UserConsentBridge {
    private val requests = Channel<IntentSender>(Channel.RENDEZVOUS)
    private val lock = Mutex()

    @Volatile private var answer: CompletableDeferred<Boolean>? = null

    /** Dialogs for the activity to launch with `StartIntentSenderForResult`. */
    val pending: Flow<IntentSender> = requests.receiveAsFlow()

    /** Shows the dialog and suspends until the user answers. One dialog at a time. */
    suspend fun ask(sender: IntentSender): Boolean = lock.withLock {
        val deferred = CompletableDeferred<Boolean>()
        answer = deferred
        try {
            requests.send(sender)
            deferred.await()
        } finally {
            answer = null
        }
    }

    /** Called by the activity with the dialog result (or `false` if it could not be shown). */
    fun onResult(granted: Boolean) {
        answer?.complete(granted)
    }
}
