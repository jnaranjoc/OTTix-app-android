package com.ottix.app.feature.live

import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.TenantBundle
import com.ottix.app.domain.model.TenantSummary
import com.ottix.app.domain.model.VideoGuide
import com.ottix.app.domain.model.VideoGuideChannel
import com.ottix.app.domain.model.VideoGuideProgramme
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoGuideViewModelTest {
    @Test
    fun load_setsEmptyWhenNoProgrammes() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm = VideoGuideViewModel(FakeTenantRepository(VideoGuide(emptyList())), FakeUserLibraryRepository())
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.state.value is VideoGuideUiState.Empty)
        Dispatchers.resetMain()
    }

    @Test
    fun onChannelFocused_updatesFocusedId() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val p1 = VideoGuideProgramme(
            id = "p1",
            title = "A",
            description = null,
            category = null,
            iconUrl = null,
            startTime = "10:00",
            endTime = "11:00",
            startMs = 1_000L,
            endMs = 2_000L,
        )
        val c1 = VideoGuideChannel("c1", "Canal 1", "c1", null, null, listOf(p1))
        val c2 = VideoGuideChannel("c2", "Canal 2", "c2", null, null, listOf(p1))
        val vm = VideoGuideViewModel(FakeTenantRepository(VideoGuide(listOf(c1, c2))), FakeUserLibraryRepository())
        vm.load()
        advanceUntilIdle()
        val before = vm.state.value as VideoGuideUiState.Content
        assertEquals("c1", before.focusedChannelId)
        assertEquals(null, before.selectedChannelId)
        vm.onChannelFocused("c2")
        val after = vm.state.value as VideoGuideUiState.Content
        assertEquals("c2", after.focusedChannelId)
        assertEquals(null, after.selectedChannelId)
        Dispatchers.resetMain()
    }

    @Test
    fun onPlaybackConfirmed_setsSelectedWithoutMovingFocus() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val p1 = VideoGuideProgramme(
            id = "p1",
            title = "A",
            description = null,
            category = null,
            iconUrl = null,
            startTime = "10:00",
            endTime = "11:00",
            startMs = 1_000L,
            endMs = 2_000L,
        )
        val c1 = VideoGuideChannel("c1", "Canal 1", "c1", null, null, listOf(p1))
        val c2 = VideoGuideChannel("c2", "Canal 2", "c2", null, null, listOf(p1))
        val vm = VideoGuideViewModel(FakeTenantRepository(VideoGuide(listOf(c1, c2))), FakeUserLibraryRepository())
        vm.load()
        advanceUntilIdle()
        vm.onChannelFocused("c2")
        vm.onPlaybackConfirmed("c1")
        val s = vm.state.value as VideoGuideUiState.Content
        assertEquals("c2", s.focusedChannelId)
        assertEquals("c1", s.selectedChannelId)
        Dispatchers.resetMain()
    }
}

private class FakeUserLibraryRepository : UserLibraryRepository {
    override suspend fun getFavoriteChannelIds(tenantSlug: String): List<String> = emptyList()
    override suspend fun getFavorites(tenantSlug: String) = emptyList<Channel>()
    override suspend fun addFavorite(channelId: String, tenantSlug: String) = Result.success(Unit)
    override suspend fun removeFavorite(channelId: String, tenantSlug: String) = Result.success(Unit)
    override suspend fun getRecents(tenantSlug: String) = emptyList<Channel>()
    override suspend fun addRecent(channelId: String, tenantSlug: String) = Unit
}

private class FakeTenantRepository(
    private val guide: VideoGuide,
) : TenantRepository {
    override suspend fun getTenants(): List<TenantSummary> = emptyList()
    override suspend fun getTenantBySlug(slug: String): TenantBundle = throw UnsupportedOperationException()
    override suspend fun applyTenantBundle(slug: String, bundle: TenantBundle): TenantBundle = bundle
    override suspend fun getTenantEpg(slug: String): Map<String, Any> = emptyMap()
    override suspend fun getTenantEpgByDate(slug: String, date: String): VideoGuide = guide
    override suspend fun setActiveTenant(slug: String) = Unit
    override suspend fun getActiveTenantSlug(): String? = "demo"
}
