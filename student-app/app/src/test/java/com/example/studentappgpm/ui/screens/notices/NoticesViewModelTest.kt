package com.example.studentappgpm.ui.screens.notices

import com.example.studentappgpm.data.model.NoticeCategory
import com.example.studentappgpm.data.model.NoticeItem
import com.example.studentappgpm.data.model.NoticeFilterTab
import com.example.studentappgpm.data.model.ResourceResult
import com.example.studentappgpm.data.repository.NoticesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoticesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun notice(id: String, important: Boolean, category: NoticeCategory) = NoticeItem(
        id = id,
        title = "Notice $id",
        category = category,
        date = "2026-10-01",
        time = "10:00",
        uploadedAt = id.hashCode().toLong(),
        isImportant = important
    )

    private fun viewModelOf(vararg notices: NoticeItem) = NoticesViewModel(
        object : NoticesRepository {
            override suspend fun getNotices() = ResourceResult.Success(notices.toList())
            override suspend fun getImportantNotice() =
                ResourceResult.Success(notices.firstOrNull { it.isImportant })
            override suspend fun searchNotices(query: String, category: NoticeCategory?) =
                ResourceResult.Success(notices.toList())
            override suspend fun getNoticeById(id: String) =
                ResourceResult.Success(notices.firstOrNull { it.id == id })
        }
    )

    @Test
    fun bannerNoticeIsNotRepeatedInTheCollapsedAllList() = runTest(dispatcher) {
        val vm = viewModelOf(
            notice("1", important = true, category = NoticeCategory.ACADEMIC),
            notice("2", important = false, category = NoticeCategory.GENERAL)
        )
        vm.loadNotices()
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("1", state.featuredImportantNotice?.id)
        assertEquals(listOf("2"), state.displayedNotices.map { it.id })
    }

    @Test
    fun aLoneBannerNoticeIsStillListedSoTheListIsNotEmptyBeneathIt() = runTest(dispatcher) {
        // The banner is dropped from the collapsed list to avoid duplication. When it is
        // the only notice that left the list empty under a visible banner, which reads as
        // a contradiction rather than as a real empty state.
        val vm = viewModelOf(notice("1", important = true, category = NoticeCategory.EXAM))
        vm.loadNotices()
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("1", state.featuredImportantNotice?.id)
        assertEquals(listOf("1"), state.displayedNotices.map { it.id })
    }

    @Test
    fun noNoticesAtAllStillReportsAnEmptyList() = runTest(dispatcher) {
        val vm = viewModelOf()
        vm.loadNotices()
        dispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(emptyList<NoticeItem>(), state.displayedNotices)
        assertNull(state.featuredImportantNotice)
    }

    @Test
    fun importantTabListsOnlyImportantNotices() = runTest(dispatcher) {
        val vm = viewModelOf(
            notice("1", important = true, category = NoticeCategory.ACADEMIC),
            notice("2", important = false, category = NoticeCategory.GENERAL)
        )
        vm.loadNotices()
        vm.selectTab(NoticeFilterTab.IMPORTANT)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("1"), vm.uiState.value.displayedNotices.map { it.id })
    }

    @Test
    fun examsTabListsOnlyExamNotices() = runTest(dispatcher) {
        val vm = viewModelOf(
            notice("1", important = true, category = NoticeCategory.EXAM),
            notice("2", important = false, category = NoticeCategory.EVENT)
        )
        vm.loadNotices()
        vm.selectTab(NoticeFilterTab.EXAMS)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("1"), vm.uiState.value.displayedNotices.map { it.id })
    }

    @Test
    fun searchMatchesTitleAndBodyAcrossEveryNotice() = runTest(dispatcher) {
        val vm = viewModelOf(
            notice("1", important = true, category = NoticeCategory.EXAM),
            notice("2", important = false, category = NoticeCategory.GENERAL)
        )
        vm.loadNotices()
        vm.updateSearchQuery("Notice 2")
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("2"), vm.uiState.value.displayedNotices.map { it.id })
    }

    @Test
    fun reopeningTheScreenRefetchesSoANewlyPostedNoticeAppears() = runTest(dispatcher) {
        // The ViewModel outlives one visit to the screen. It used to load once, from the
        // nav graph, so a notice posted while the app was backgrounded showed on the
        // dashboard, which refetches every visit, but never reached the notices list.
        val posted = ArrayList(listOf(notice("1", important = true, category = NoticeCategory.EXAM)))
        val vm = NoticesViewModel(
            object : NoticesRepository {
                override suspend fun getNotices() = ResourceResult.Success(posted.toList())
                override suspend fun getImportantNotice() =
                    ResourceResult.Success(posted.firstOrNull { it.isImportant })
                override suspend fun searchNotices(query: String, category: NoticeCategory?) =
                    ResourceResult.Success(posted.toList())
                override suspend fun getNoticeById(id: String) =
                    ResourceResult.Success(posted.firstOrNull { it.id == id })
            }
        )

        vm.onScreenEntered()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf("1"), vm.uiState.value.allNotices.map { it.id })

        posted.add(notice("2", important = false, category = NoticeCategory.EVENT))

        vm.onScreenEntered()
        dispatcher.scheduler.advanceUntilIdle()
        // Asserted on allNotices rather than displayedNotices: the collapsed All tab
        // deliberately omits the featured banner while other notices exist, so the
        // displayed list is not the fetched list.
        assertEquals(
            listOf("1", "2"),
            vm.uiState.value.allNotices.map { it.id }
        )
    }
}
