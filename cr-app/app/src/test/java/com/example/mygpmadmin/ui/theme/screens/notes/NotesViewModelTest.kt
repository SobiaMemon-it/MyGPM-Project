package com.example.mygpmadmin.ui.theme.screens.notes

import com.example.mygpmadmin.data.model.Note
import com.example.mygpmadmin.data.model.NoteDraft
import com.example.mygpmadmin.data.model.NoteShiftOption
import com.example.mygpmadmin.data.model.NoteTarget
import com.example.mygpmadmin.data.model.NoteYearOption
import com.example.mygpmadmin.data.repository.DriveLinks
import com.example.mygpmadmin.data.repository.NotesRepository
import com.example.mygpmadmin.data.repository.NotesResult
import com.example.mygpmadmin.data.repository.OfferingLabels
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
class NotesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -----------------------------------------------------------------------
    // Loading
    // -----------------------------------------------------------------------

    @Test
    fun `targets and notes load on init`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(
            years = listOf(tyYear()),
            notes = listOf(note(id = "n1", title = "Unit 3"))
        )
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.years.size)
        assertEquals(1, state.notes.size)
        assertEquals("Unit 3", state.notes.first().title)
        assertNull(state.error)
    }

    @Test
    fun `target failure surfaces error and leaves no years`() = runTest(dispatcher) {
        val viewModel = NotesViewModel(
            FakeNotesRepository(targetsFailure = "Could not load your subjects.")
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Could not load your subjects.", state.error)
        assertTrue(state.years.isEmpty())
        assertFalse(state.isLoading)
    }

    @Test
    fun `notes failure keeps the pickers usable`() = runTest(dispatcher) {
        val viewModel = NotesViewModel(
            FakeNotesRepository(years = listOf(tyYear()), notesFailure = "Something went wrong.")
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.years.size)
        assertTrue(state.notes.isEmpty())
        assertEquals("Something went wrong.", state.error)
    }

    @Test
    fun `labels are derived from staff assignments so no extra read is needed`() =
        runTest(dispatcher) {
            val repository = FakeNotesRepository(
                years = listOf(tyYear()),
                notes = listOf(note(id = "n1", offeringId = "ty-fs-nis"))
            )
            val viewModel = NotesViewModel(repository)
            advanceUntilIdle()

            assertEquals(
                setOf("ty-fs-nis", "ty-fs-dbms", "ty-ss-nis"),
                repository.labelsSeenByLastLoad?.keys
            )
        }

    // -----------------------------------------------------------------------
    // Cascading pickers
    // -----------------------------------------------------------------------

    @Test
    fun `selecting a year exposes only that year's shifts`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        advanceUntilIdle()

        assertEquals(
            listOf("First Shift", "Second Shift"),
            viewModel.uiState.value.shifts.map { it.label }
        )
    }

    @Test
    fun `selecting a year clears a previously chosen shift and subject`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-fs")
        viewModel.onSubjectSelected("ty-fs-nis")

        viewModel.onYearSelected("class-fy")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("class-fy", state.selectedYearId)
        assertNull(state.selectedShiftId)
        assertNull(state.selectedOfferingId)
        assertTrue(state.subjects.isEmpty())
    }

    @Test
    fun `changing shift clears the stale subject selection`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-fs")
        viewModel.onSubjectSelected("ty-fs-nis")

        viewModel.onShiftSelected("shift-ss")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.selectedOfferingId)
    }

    @Test
    fun `subjects are scoped to the selected shift`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-ss")
        advanceUntilIdle()

        val labels = viewModel.uiState.value.subjects.map { it.offeringId }
        assertEquals(listOf("ty-ss-nis"), labels)
    }

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------

    @Test
    fun `posting without a heading is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        selectFullScope(viewModel)
        viewModel.onTitleChange("   ")

        viewModel.postNote()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.titleError)
        assertTrue(viewModel.uiState.value.notes.isEmpty())
    }

    @Test
    fun `posting without a link is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        selectFullScope(viewModel)
        viewModel.onTitleChange("Unit 3")

        viewModel.postNote()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.linkError)
    }

    @Test
    fun `a non drive link is rejected before any request`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(years = listOf(tyYear()))
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        selectFullScope(viewModel)
        viewModel.onTitleChange("Unit 3")
        viewModel.onDriveUrlChange("https://example.com/notes.pdf")

        viewModel.postNote()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.linkError)
        assertEquals(0, repository.publishCount)
    }

    @Test
    fun `posting without a subject is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.onYearSelected("class-ty")
        viewModel.onTitleChange("Unit 3")
        viewModel.onDriveUrlChange("https://drive.google.com/file/d/abc/view")

        viewModel.postNote()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.scopeError)
    }

    // -----------------------------------------------------------------------
    // Publishing
    // -----------------------------------------------------------------------

    @Test
    fun `a valid note is posted, prepended and the form resets`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(years = listOf(tyYear()))
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        viewModel.openForm()
        selectFullScope(viewModel)
        viewModel.onTitleChange("  Unit 3 – Normalisation  ")
        viewModel.onDescriptionChange("  read chapters 3 and 4  ")
        viewModel.onDriveUrlChange("  https://drive.google.com/file/d/abc/view  ")

        viewModel.postNote()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, repository.publishCount)
        assertEquals("Unit 3 – Normalisation", state.notes.single().title)
        assertEquals("Unit 3 – Normalisation", repository.publishedDraft?.title)
        assertEquals("read chapters 3 and 4", repository.publishedDraft?.description)
        assertEquals("https://drive.google.com/file/d/abc/view", repository.publishedDraft?.driveUrl)
        assertEquals("ty-fs-nis", repository.publishedDraft?.target?.offeringId)
        assertFalse(state.isFormOpen)
        assertEquals("", state.title)
        assertEquals("", state.driveUrl)
        assertNull(state.selectedOfferingId)
        assertEquals("Note posted.", state.notice)
    }

    @Test
    fun `a blank description is stored as null rather than an empty string`() =
        runTest(dispatcher) {
            val repository = FakeNotesRepository(years = listOf(tyYear()))
            val viewModel = NotesViewModel(repository)
            advanceUntilIdle()
            selectFullScope(viewModel)
            viewModel.onTitleChange("Unit 3")
            viewModel.onDescriptionChange("   ")
            viewModel.onDriveUrlChange("https://drive.google.com/file/d/abc/view")

            viewModel.postNote()
            advanceUntilIdle()

            assertNull(repository.publishedDraft?.description)
        }

    @Test
    fun `a rejected publish keeps the form open and shows the reason`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(
            years = listOf(tyYear()),
            publishFailure = "You are not assigned to that class and shift."
        )
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        viewModel.openForm()
        selectFullScope(viewModel)
        viewModel.onTitleChange("Unit 3")
        viewModel.onDriveUrlChange("https://drive.google.com/file/d/abc/view")

        viewModel.postNote()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFormOpen)
        assertFalse(state.isPosting)
        assertEquals("You are not assigned to that class and shift.", state.error)
        assertEquals("Unit 3", state.title)
    }

    @Test
    fun `publish is blocked while another post is in flight`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(years = listOf(tyYear()))
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        selectFullScope(viewModel)
        viewModel.onTitleChange("Unit 3")
        viewModel.onDriveUrlChange("https://drive.google.com/file/d/abc/view")

        viewModel.postNote()
        viewModel.postNote()
        advanceUntilIdle()

        assertEquals(1, repository.publishCount)
    }

    @Test
    fun `an over long heading is rejected`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        selectFullScope(viewModel)
        viewModel.onTitleChange("x".repeat(200))

        viewModel.postNote()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.titleError)
    }

    @Test
    fun `refresh reloads the list and replaces what was shown`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(years = listOf(tyYear()))
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.notes.isEmpty())

        repository.notes = listOf(note(id = "n1", title = "Unit 3"))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.notes.size)
        assertEquals(2, repository.loadCount)
    }

    @Test
    fun `a refresh that fails keeps the notes already on screen`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(
            years = listOf(tyYear()),
            notes = listOf(note(id = "n1", title = "Unit 3"))
        )
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()

        repository.notesFailure = "Cannot reach the server."
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.notes.size)
        assertEquals("Cannot reach the server.", state.error)
    }

    @Test
    fun `opening the form clears a previous error`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(notesFailure = "boom")
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)

        viewModel.openForm()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.isFormOpen)
    }

    @Test
    fun `dismissing the form closes it without discarding the typed values`() = runTest(dispatcher) {
        val viewModel = loadedViewModel()
        viewModel.openForm()
        viewModel.onTitleChange("Unit 3")

        viewModel.dismissForm()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isFormOpen)
        assertEquals("Unit 3", viewModel.uiState.value.title)
    }

    @Test
    fun `a notice is consumed once`() = runTest(dispatcher) {
        val repository = FakeNotesRepository(years = listOf(tyYear()))
        val viewModel = NotesViewModel(repository)
        advanceUntilIdle()
        selectFullScope(viewModel)
        viewModel.onTitleChange("Unit 3")
        viewModel.onDriveUrlChange("https://drive.google.com/file/d/abc/view")
        viewModel.postNote()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.notice)

        viewModel.consumeNotice()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.notice)
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private suspend fun TestScope.loadedViewModel(): NotesViewModel =
        NotesViewModel(FakeNotesRepository(years = listOf(tyYear(), fyYear())))
            .also { advanceUntilIdle() }

    private fun selectFullScope(viewModel: NotesViewModel) {
        viewModel.onYearSelected("class-ty")
        viewModel.onShiftSelected("shift-fs")
        viewModel.onSubjectSelected("ty-fs-nis")
    }

    private fun tyYear() = NoteYearOption(
        classId = "class-ty",
        label = "Third Year · TY - Information Technology",
        shifts = listOf(
            NoteShiftOption(
                shiftId = "shift-fs",
                label = "First Shift",
                targets = listOf(
                    target("ty-fs-nis", "class-ty", "shift-fs", "sub-nis", "IT23109"),
                    target("ty-fs-dbms", "class-ty", "shift-fs", "sub-dbms", "IT23110")
                )
            ),
            NoteShiftOption(
                shiftId = "shift-ss",
                label = "Second Shift",
                targets = listOf(target("ty-ss-nis", "class-ty", "shift-ss", "sub-nis", "IT23109"))
            )
        )
    )

    private fun fyYear() = NoteYearOption(
        classId = "class-fy",
        label = "First Year · FY - Information Technology",
        shifts = listOf(
            NoteShiftOption(
                shiftId = "shift-fs",
                label = "First Shift",
                targets = listOf(target("fy-fs-nis", "class-fy", "shift-fs", "sub-nis", "IT23109"))
            )
        )
    )

    private fun target(
        offeringId: String,
        classId: String,
        shiftId: String,
        subjectId: String,
        subjectCode: String
    ) = NoteTarget(
        offeringId = offeringId,
        classId = classId,
        classLabel = "Third Year · TY - Information Technology",
        shiftId = shiftId,
        shiftLabel = "First Shift",
        subjectId = subjectId,
        subjectCode = subjectCode,
        subjectLabel = "$subjectCode · Database Management"
    )

    private fun note(
        id: String,
        title: String = "Unit $id",
        offeringId: String? = null
    ) = Note(
        id = id,
        title = title,
        description = null,
        driveUrl = "https://drive.google.com/file/d/$id/view",
        yearLabel = "Third Year · TY - Information Technology",
        shiftLabel = "First Shift",
        subjectLabel = "IT23109 · Network Information & Security",
        isPinned = false,
        createdAt = "2026-10-01T09:00:00Z"
    )
}

private class FakeNotesRepository(
    private val years: List<NoteYearOption> = emptyList(),
    var notes: List<Note> = emptyList(),
    private val targetsFailure: String? = null,
    var notesFailure: String? = null,
    private val publishFailure: String? = null
) : NotesRepository {

    var publishCount = 0
    var loadCount = 0
    var publishedDraft: NoteDraft? = null
    var labelsSeenByLastLoad: OfferingLabels? = null

    override suspend fun loadPublishTargets(): NotesResult<List<NoteYearOption>> =
        targetsFailure?.let { NotesResult.Failure(it) }
            ?: NotesResult.Success(years)

    override suspend fun loadNotes(labels: OfferingLabels): NotesResult<List<Note>> {
        loadCount++
        labelsSeenByLastLoad = labels
        return notesFailure?.let { NotesResult.Failure(it) } ?: NotesResult.Success(notes)
    }

    override suspend fun publishNote(draft: NoteDraft): NotesResult<Note> {
        publishCount++
        publishedDraft = draft
        return publishFailure?.let { NotesResult.Failure(it) }
            ?: NotesResult.Success(
                Note(
                    id = "posted-${publishCount}",
                    title = draft.title,
                    description = draft.description,
                    driveUrl = draft.driveUrl,
                    yearLabel = draft.target.classLabel,
                    shiftLabel = draft.target.shiftLabel,
                    subjectLabel = draft.target.subjectLabel,
                    isPinned = false,
                    createdAt = "2026-10-01T10:00:00Z"
                )
            )
    }
}

class DriveLinksTest {
    @Test
    fun `drive file links are accepted`() {
        assertTrue(DriveLinks.isValid("https://drive.google.com/file/d/1Ab_cD/view"))
    }

    @Test
    fun `docs links are accepted`() {
        assertTrue(DriveLinks.isValid("https://docs.google.com/document/d/1Ab_cD/edit"))
    }

    @Test
    fun `surrounding whitespace is tolerated like the sql btrim`() {
        assertTrue(DriveLinks.isValid("   https://drive.google.com/file/d/1Ab_cD/view  "))
    }

    @Test
    fun `other hosts are rejected`() {
        assertFalse(DriveLinks.isValid("https://example.com/notes.pdf"))
        assertFalse(DriveLinks.isValid("https://evil-drive.google.com.attacker.io/x"))
    }

    @Test
    fun `http and bare hostnames are rejected`() {
        assertFalse(DriveLinks.isValid("http://drive.google.com/file/d/1Ab_cD/view"))
        assertFalse(DriveLinks.isValid("drive.google.com/file/d/1Ab_cD/view"))
    }

    @Test
    fun `normalize trims the stored url`() {
        assertEquals(
            "https://drive.google.com/file/d/1Ab_cD/view",
            DriveLinks.normalize("  https://drive.google.com/file/d/1Ab_cD/view\n")
        )
    }
}