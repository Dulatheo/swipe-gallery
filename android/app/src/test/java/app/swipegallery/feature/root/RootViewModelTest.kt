package app.swipegallery.feature.root

import app.swipegallery.domain.LibraryAccess
import app.swipegallery.domain.LibraryPermissionProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {
    private class FakePermission(
        var access: LibraryAccess
    ) : LibraryPermissionProvider {
        var resultCalls = 0
        override val requiredPermissions = arrayOf("perm.A", "perm.B")

        override fun currentAccess() = access

        override fun onPermissionResult() {
            resultCalls++
        }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun notDeterminedShowsOnboarding() {
        assertEquals(RootScreen.Onboarding, RootViewModel(FakePermission(LibraryAccess.NotDetermined)).screen.value)
    }

    @Test fun requestAccessEmitsPermissionRequest() = runTest {
        val vm = RootViewModel(FakePermission(LibraryAccess.NotDetermined))
        vm.onAction(RootAction.RequestAccess)
        val effect = vm.effects.first()
        assertTrue(effect is RootEffect.RequestPermissions)
        assertEquals(listOf("perm.A", "perm.B"), (effect as RootEffect.RequestPermissions).permissions.toList())
    }

    @Test fun grantedResultShowsMain() {
        val permission = FakePermission(LibraryAccess.NotDetermined)
        val vm = RootViewModel(permission)
        permission.access = LibraryAccess.Full
        vm.onAction(RootAction.PermissionResult)
        assertEquals(RootScreen.Main, vm.screen.value)
        assertEquals(1, permission.resultCalls)
    }

    @Test fun deniedResultShowsDenied() {
        val permission = FakePermission(LibraryAccess.NotDetermined)
        val vm = RootViewModel(permission)
        permission.access = LibraryAccess.Denied
        vm.onAction(RootAction.PermissionResult)
        assertEquals(RootScreen.Denied, vm.screen.value)
    }

    @Test fun limitedShowsExplanationUntilAccepted() {
        val vm = RootViewModel(FakePermission(LibraryAccess.Limited))
        assertEquals(RootScreen.Limited, vm.screen.value)
        vm.onAction(RootAction.ContinueWithLimited)
        assertEquals(RootScreen.Main, vm.screen.value)
    }

    @Test fun accessGrantedInSettingsIsPickedUpOnResume() {
        val permission = FakePermission(LibraryAccess.Denied)
        val vm = RootViewModel(permission)
        permission.access = LibraryAccess.Full
        vm.onAction(RootAction.Resumed)
        assertEquals(RootScreen.Main, vm.screen.value)
    }

    @Test fun openSettingsEmitsEffect() = runTest {
        val vm = RootViewModel(FakePermission(LibraryAccess.Denied))
        vm.onAction(RootAction.OpenSettings)
        assertEquals(RootEffect.OpenAppSettings, vm.effects.first())
    }
}
