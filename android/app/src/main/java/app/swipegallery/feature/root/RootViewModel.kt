package app.swipegallery.feature.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.swipegallery.domain.LibraryAccess
import app.swipegallery.domain.LibraryPermissionProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class RootScreen { Onboarding, Denied, Limited, Main }

sealed interface RootAction {
    data object Resumed : RootAction

    data object RequestAccess : RootAction

    data object PermissionResult : RootAction

    data object OpenSettings : RootAction

    data object SelectMorePhotos : RootAction

    data object ContinueWithLimited : RootAction
}

/** One-off events the UI layer performs (it owns the Activity). */
sealed interface RootEffect {
    data class RequestPermissions(
        val permissions: Array<String>
    ) : RootEffect {
        override fun equals(other: Any?) = other is RequestPermissions && permissions.contentEquals(other.permissions)

        override fun hashCode() = permissions.contentHashCode()
    }

    data object OpenAppSettings : RootEffect
}

/** Decides which top-level screen to show based on photo library access. */
class RootViewModel(
    private val permission: LibraryPermissionProvider
) : ViewModel() {
    private var acceptedLimited = false
    private val _screen = MutableStateFlow(screenFor(permission.currentAccess(), acceptedLimited))
    val screen: StateFlow<RootScreen> = _screen.asStateFlow()

    private val _effects = Channel<RootEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onAction(action: RootAction) {
        when (action) {
            RootAction.Resumed, RootAction.PermissionResult -> {
                if (action == RootAction.PermissionResult) permission.onPermissionResult()
                refresh()
            }
            RootAction.RequestAccess, RootAction.SelectMorePhotos ->
                send(RootEffect.RequestPermissions(permission.requiredPermissions))
            RootAction.OpenSettings -> send(RootEffect.OpenAppSettings)
            RootAction.ContinueWithLimited -> {
                acceptedLimited = true
                refresh()
            }
        }
    }

    private fun refresh() {
        _screen.value = screenFor(permission.currentAccess(), acceptedLimited)
    }

    private fun send(effect: RootEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    companion object {
        fun screenFor(access: LibraryAccess, acceptedLimited: Boolean): RootScreen = when (access) {
            LibraryAccess.NotDetermined -> RootScreen.Onboarding
            LibraryAccess.Denied -> RootScreen.Denied
            LibraryAccess.Limited -> if (acceptedLimited) RootScreen.Main else RootScreen.Limited
            LibraryAccess.Full -> RootScreen.Main
        }
    }
}
