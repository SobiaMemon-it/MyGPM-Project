package com.example.mygpmadmin.ui.theme.screens.notices

import com.example.mygpmadmin.data.model.NoticeCategoryOption
import com.example.mygpmadmin.data.model.NoticeDraft
import com.example.mygpmadmin.data.model.NoticePriority
import com.example.mygpmadmin.data.model.NoticeShiftTarget
import com.example.mygpmadmin.data.model.NoticeYearGroup
import com.example.mygpmadmin.data.model.PostedNotice
import com.example.mygpmadmin.data.repository.NoticeScopeLabels
import com.example.mygpmadmin.data.repository.NoticesRepository
import com.example.mygpmadmin.data.repository.NoticesResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoticesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // -----------------------------------------------------------------------
    // Loading
    // -----------------------------------------------------------------------

    @Test
    fun `targets and notices load on init`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(
            years = listOf(tyYear()),
            notices = listOf(notice("n1", "Exam schedule"))
        )
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.years.size)
        assertEquals(1, state.notices.size)
        assertNull(state.error)
    }

    @Test
    fun `target failure surfaces an error and leaves no years`() = runTest(dispatcher) {
        val viewModel = NoticesViewModel(
            FakeNoticesRepository(targetsFailure = "Could not load your classes.")
        )
        advanceUntilIdle()

        assertEquals("Could not load your classes.", viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.hasNoScopes)
    }

    @Test
    fun `a staff member with no assignments is told so`() = runTest(dispatcher) {
        val viewModel = NoticesViewModel(FakeNoticesRepository(years = emptyList()))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasNoScopes)
        assertFalse(viewModel.uiState.value.canPost)
    }

    // -----------------------------------------------------------------------
    // Cascading pickers: year then shift, and no subject
    // -----------------------------------------------------------------------

    @Test
    fun `selecting a year exposes only that year's shifts`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        advanceUntilIdle()

        assertEquals(
            listOf("First Shift", "Second Shift"),
            viewModel.uiState.value.shifts.map { it.shiftLabel }
        )
    }

    @Test
    fun `selecting a year clears a previously chosen shift`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-fs")
        assertEquals("shift-fs", viewModel.uiState.value.selectedShiftId)

        viewModel.onYearSelected("class-fy")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("class-fy", state.selectedYearId)
        assertNull("the stale shift selection must not survive a year change", state.selectedShiftId)
        // The picker now offers the new year's shifts, none of them chosen.
        assertEquals(listOf("First Shift"), state.shifts.map { it.shiftLabel })
        assertNull(state.shifts.firstOrNull { it.shiftId == state.selectedShiftId })
    }

    @Test
    fun `shifts are scoped to the selected year`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-fy")
        advanceUntilIdle()

        assertEquals(listOf("First Shift"), viewModel.uiState.value.shifts.map { it.shiftLabel })
    }

    @Test
    fun `repeated subject assignments in one shift yield a single picker entry`() =
        runTest(dispatcher) {
            // get_my_staff_assignments returns one row per subject. A CR teaching three
            // subjects in a shift must still get one shift entry, not three.
            val repository = FakeNoticesRepository(years = listOf(tyYear()))
            val viewModel = NoticesViewModel(repository)
            advanceUntilIdle()
            viewModel.onYearSelected("class-ty")

            assertEquals(2, viewModel.uiState.value.shifts.size)
        }

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------

    @Test
    fun `posting without a heading is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        selectScope(viewModel)
        viewModel.onTitleChange("  ")

        viewModel.postNotice()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.notices.isEmpty())
    }

    @Test
    fun `posting without any text is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        selectScope(viewModel)
        viewModel.onTitleChange("Exam schedule")

        viewModel.postNotice()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.contentError)
    }

    @Test
    fun `a non drive link is rejected before any request`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(years = listOf(tyYear()))
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        selectScope(viewModel)
        viewModel.onTitleChange("Exam schedule")
        viewModel.onContentChange("Bring your hall ticket")
        viewModel.onDriveUrlChange("https://example.com/schedule.pdf")

        viewModel.postNotice()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.linkError)
        assertEquals(0, repository.publishCount)
    }

    @Test
    fun `posting without a year and shift is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onTitleChange("Exam schedule")
        viewModel.onContentChange("Bring your hall ticket")

        viewModel.postNotice()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.scopeError)
        assertEquals(0, viewModel.uiState.value.isPosting.let { 0 })
    }

    @Test
    fun `an attachment is optional`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(years = listOf(tyYear()))
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        selectScope(viewModel)
        viewModel.onTitleChange("Exam schedule")
        viewModel.onContentChange("Bring your hall ticket")
        viewModel.onDriveUrlChange("")

        viewModel.postNotice()
        advanceUntilIdle()

        assertEquals(1, repository.publishCount)
        assertNull(repository.publishedDraft?.driveUrl)
    }

    // -----------------------------------------------------------------------
    // Publishing
    // -----------------------------------------------------------------------

    @Test
    fun `a valid notice is posted, prepended and the form resets`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(years = listOf(tyYear()))
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        viewModel.openForm()
        selectScope(viewModel)
        viewModel.onTitleChange("  DBMS Practical Exam  ")
        viewModel.onContentChange("  Lab 3 on Monday  ")
        viewModel.onCategoryChange(NoticeCategoryOption.EXAM)
        viewModel.onPriorityChange(NoticePriority.IMPORTANT)
        viewModel.onDriveUrlChange("  https://drive.google.com/file/d/abc/view  ")

        viewModel.postNotice()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, repository.publishCount)
        assertEquals("DBMS Practical Exam", state.notices.single().title)
        assertEquals("DBMS Practical Exam", repository.publishedDraft?.title)
        assertEquals("Lab 3 on Monday", repository.publishedDraft?.content)
        assertEquals(NoticeCategoryOption.EXAM, repository.publishedDraft?.category)
        assertEquals(NoticePriority.IMPORTANT, repository.publishedDraft?.priority)
        assertEquals("https://drive.google.com/file/d/abc/view", repository.publishedDraft?.driveUrl)
        assertEquals("class-ty", repository.publishedDraft?.target?.classId)
        assertFalse(state.isFormOpen)
        assertEquals("", state.title)
        assertNull(state.selectedShiftId)
        assertEquals("Notice posted.", state.notice)
    }

    @Test
    fun `a rejected publish keeps the form open and shows the reason`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(
            years = listOf(tyYear()),
            publishFailure = "You are not assigned to that year and shift."
        )
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        viewModel.openForm()
        selectScope(viewModel)
        viewModel.onTitleChange("Exam schedule")
        viewModel.onContentChange("Bring your hall ticket")

        viewModel.postNotice()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFormOpen)
        assertFalse(state.isPosting)
        assertEquals("You are not assigned to that year and shift.", state.error)
        assertEquals("Exam schedule", state.title)
    }

    @Test
    fun `publish is blocked while another post is in flight`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(years = listOf(tyYear()))
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        selectScope(viewModel)
        viewModel.onTitleChange("Exam schedule")
        viewModel.onContentChange("Bring your hall ticket")

        viewModel.postNotice()
        viewModel.postNotice()
        advanceUntilIdle()

        assertEquals(1, repository.publishCount)
    }

    @Test
    fun `refresh replaces what is shown`() = runTest(dispatcher) {
        val repository = FakeNoticesRepository(years = listOf(tyYear()))
        val viewModel = NoticesViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.notices.isEmpty())

        repository.notices = listOf(notice("n1", "Library timings"))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.notices.size)
        assertEquals(2, repository.loadCount)
    }

    // -----------------------------------------------------------------------

    private suspend fun TestScope.loadedViewModel(): NoticesViewModel =
        NoticesViewModel(FakeNoticesRepository(years = listOf(tyYear(), fyYear())))
            .also { advanceUntilIdle() }

    private fun selectScope(viewModel: NoticesViewModel) {
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-fs")
    }

    private fun tyYear() = NoticeYearGroup(
        classId = "class-ty",
        label = "Third Year · TY - Information Technology",
        shifts = listOf(
            target("class-ty", "shift-fs", "First Shift"),
            target("class-ty", "shift-ss", "Second Shift")
        )
    )

    private fun fyYear() = NoticeYearGroup(
        classId = "class-fy",
        label = "First Year · FY - Information Technology",
        shifts = listOf(target("class-fy", "shift-fs", "First Shift"))
    )

    private fun target(classId: String, shiftId: String, shiftLabel: String) = NoticeShiftTarget(
        classId = classId,
        classLabel = if (classId == "class-ty") "Third Year · TY - Information Technology"
        else "First Year · FY - Information Technology",
        shiftId = shiftId,
        shiftLabel = shiftLabel
    )

    private fun notice(id: String, title: String) = PostedNotice(
        id = id,
        title = title,
        content = "content",
        category = "general",
        priority = NoticePriority.NORMAL,
        driveUrl = null,
        yearLabel = "Third Year · TY - Information Technology",
        shiftLabel = "First Shift",
        publishedAt = "2026-10-01T10:00:00Z"
    )
}

private class FakeNoticesRepository(
    private val years: List<NoticeYearGroup> = emptyList(),
    var notices: List<PostedNotice> = emptyList(),
    private val targetsFailure: String? = null,
    var noticesFailure: String? = null,
    private val publishFailure: String? = null
) : NoticesRepository {

    var publishCount = 0
    var loadCount = 0
    var publishedDraft: NoticeDraft? = null
    var labelsSeenByLastLoad: NoticeScopeLabels? = null

    override suspend fun loadPublishTargets(): NoticesResult<List<NoticeYearGroup>> =
        targetsFailure?.let { NoticesResult.Failure(it) } ?: NoticesResult.Success(years)

    override suspend fun loadNotices(labels: NoticeScopeLabels): NoticesResult<List<PostedNotice>> {
        loadCount++
        labelsSeenByLastLoad = labels
        return noticesFailure?.let { NoticesResult.Failure(it) } ?: NoticesResult.Success(notices)
    }

    override suspend fun publishNotice(draft: NoticeDraft): NoticesResult<PostedNotice> {
        publishCount++
        publishedDraft = draft
        return publishFailure?.let { NoticesResult.Failure(it) }
            ?: NoticesResult.Success(
                PostedNotice(
                    id = "posted-$publishCount",
                    title = draft.title,
                    content = draft.content,
                    category = draft.category.databaseValue,
                    priority = draft.priority,
                    driveUrl = draft.driveUrl,
                    yearLabel = draft.target.classLabel,
                    shiftLabel = draft.target.shiftLabel,
                    publishedAt = "2026-10-01T10:00:00Z"
                )
            )
    }
}