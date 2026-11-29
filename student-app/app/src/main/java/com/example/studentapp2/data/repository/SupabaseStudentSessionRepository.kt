package com.example.studentapp2.data.repository

import com.example.studentapp2.data.model.AuthenticatedUser
import com.example.studentapp2.data.model.AcademicOption
import com.example.studentapp2.data.model.AcademicContext
import com.example.studentapp2.data.model.DepartmentContext
import com.example.studentapp2.data.model.ShiftContext
import com.example.studentapp2.data.model.StudentContext
import com.example.studentapp2.data.model.StudentProfileInput
import com.example.studentapp2.data.model.StudentProfileSetup
import com.example.studentapp2.data.model.UserRole
import com.example.studentapp2.data.remote.ClassRow
import com.example.studentapp2.data.remote.AcademicOptionRow
import com.example.studentapp2.data.remote.DepartmentRow
import com.example.studentapp2.data.remote.ProfileRow
import com.example.studentapp2.data.remote.ShiftRow
import com.example.studentapp2.data.remote.StudentRow
import com.example.studentapp2.data.remote.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.AuthWeakPasswordException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

class SupabaseStudentSessionRepository(
    private val client: SupabaseClient
) : StudentSessionRepository {

    override suspend fun signIn(
        email: String,
        password: String
    ): StudentSessionResult = try {
        val normalizedEmail = email
        client.auth.signInWith(Email) {
            this.email = normalizedEmail
            this.password = password
        }
        loadSessionResult()
    } catch (throwable: Throwable) {
        throwable.toSessionFailure()
    }

    override suspend fun signUp(
        enrollmentNumber: String,
        email: String,
        password: String
    ): StudentSignUpResult = try {
        val normalizedEmail = email
        client.auth.signUpWith(
            Email,
            redirectUrl = SupabaseProvider.AUTH_CALLBACK_URI
        ) {
            this.email = normalizedEmail
            this.password = password
            data = buildJsonObject {
                put("enrollment_number", enrollmentNumber)
            }
        }

        val emailConfirmationRequired = client.auth.currentSessionOrNull() == null
        if (!emailConfirmationRequired) {
            client.auth.signOut()
        }
        StudentSignUpResult.Complete(emailConfirmationRequired)
    } catch (throwable: Throwable) {
        throwable.toSignUpFailure()
    }

    override suspend fun restoreSession(): StudentSessionResult = try {
        when (val status = client.auth.sessionStatus.first { it != SessionStatus.Initializing }) {
            is SessionStatus.Authenticated -> loadSessionResult()
            is SessionStatus.RefreshFailure -> StudentSessionResult.SessionExpired
            is SessionStatus.NotAuthenticated -> StudentSessionResult.NoSession
            SessionStatus.Initializing -> StudentSessionResult.NoSession
        }
    } catch (throwable: Throwable) {
        throwable.toSessionFailure()
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        client.auth.signOut()
    }

    override suspend fun completeStudentProfile(
        input: StudentProfileInput
    ): StudentProfileCompletionResult = try {
        val session = client.auth.currentSessionOrNull()
            ?: return StudentProfileCompletionResult.SessionExpired
        val email = session.user?.email ?: return StudentProfileCompletionResult.SessionExpired

        client.postgrest.rpc(
            function = "complete_student_profile",
            parameters = buildJsonObject {
                put("p_full_name", input.fullName.trim())
                put("p_department_id", input.departmentId.toString())
                put("p_semester", input.semester)
                put("p_academic_year", input.academicYear)
                put("p_shift_id", input.shiftId.toString())
            }
        )

        when (val result = loadSessionResult()) {
            is StudentSessionResult.Authenticated ->
                StudentProfileCompletionResult.Complete(email, result.context)
            StudentSessionResult.SessionExpired -> StudentProfileCompletionResult.SessionExpired
            StudentSessionResult.NetworkError -> StudentProfileCompletionResult.NetworkError
            else -> StudentProfileCompletionResult.UnexpectedError
        }
    } catch (throwable: Throwable) {
        throwable.toProfileCompletionFailure()
    }

    private suspend fun loadSessionResult(): StudentSessionResult {
        val session = client.auth.currentSessionOrNull()
            ?: return StudentSessionResult.SessionExpired
        val email = session.user?.email ?: ""
        val authUserIdText = session.user?.id
            ?: return StudentSessionResult.SessionExpired

        val profile = client.from("profiles").select {
            filter { eq("id", authUserIdText) }
        }.decodeSingleOrNull<ProfileRow>()
            ?: return StudentSessionResult.MissingProfile

        // Access is decided by the presence of a `students` row, not by profiles.role.
//
// `profiles.role` is a coarse label, and a student who is temporarily acting as a CR
// carries role = 'cr' while still being enrolled. Checking the role first locked those
// students out of the app they are actually enrolled in. Every CR in the seed has a
// `students` row and every teacher does not, so the row is the correct discriminator:
//   * students row present -> student app
//   * no students row      -> staff only
//
// The read is already scoped to the caller's own row by row level security.
        val student = client.from("students").select {
            filter { eq("profile_id", profile.id) }
        }.decodeSingleOrNull<StudentRow>()

        if (student == null) {
            // No enrolment. A genuine student still gets the setup flow; staff are
            // turned away with a message that names the reason.
            return if (profile.role == UserRole.STUDENT.databaseValue) {
                loadProfileSetup(email, profile)
            } else {
                StudentSessionResult.WrongRole(profile.role)
            }
        }

        if (student.status != "active") {
            client.auth.signOut()
            return StudentSessionResult.StudentAccessInactive(student.status)
        }

        val fullName = profile.fullName ?: return StudentSessionResult.InvalidStudentData

        val academicScope = client.from("classes").select {
            filter { eq("id", student.classId) }
        }.decodeSingleOrNull<ClassRow>()
            ?: return StudentSessionResult.InvalidStudentData

        val shift = client.from("shifts").select {
            filter { eq("id", student.shiftId) }
        }.decodeSingleOrNull<ShiftRow>()
            ?: return StudentSessionResult.InvalidStudentData

        val departmentId = profile.departmentId
            ?: return StudentSessionResult.InvalidStudentData
        if (academicScope.departmentId != departmentId || shift.classId != student.classId) {
            return StudentSessionResult.InvalidStudentData
        }

        val department = client.from("departments").select {
            filter { eq("id", departmentId) }
        }.decodeSingleOrNull<DepartmentRow>()
            ?: return StudentSessionResult.InvalidStudentData

        return runCatching {
            StudentSessionResult.Authenticated(
                email = email,
                context = StudentContext(
                    user = AuthenticatedUser(
                        authUserId = UUID.fromString(authUserIdText),
                        profileId = UUID.fromString(profile.id),
                        role = UserRole.STUDENT,
                        fullName = fullName,
                firstName = profile.firstName,
                        enrollmentNumber = profile.enrollmentNumber
                            ?: error("Student enrollment number is missing"),
                        department = DepartmentContext(
                            departmentId = UUID.fromString(department.id),
                            departmentCode = department.code,
                            departmentName = department.name
                        )
                    ),
                    studentId = UUID.fromString(student.id),
                    status = student.status,
                    academics = AcademicContext(
                        academicScopeId = UUID.fromString(academicScope.id),
                        semester = academicScope.semester,
                        academicYear = academicScope.academicYear
                    ),
                    shift = ShiftContext(
                        shiftId = UUID.fromString(shift.id),
                        shiftName = shift.name
                    )
                )
            )
        }.getOrElse { StudentSessionResult.InvalidStudentData }
    }

    private suspend fun loadProfileSetup(
        email: String,
        profile: ProfileRow
    ): StudentSessionResult {
        val enrollmentNumber = profile.enrollmentNumber
            ?: return StudentSessionResult.InvalidStudentData
        val rows = client.postgrest.rpc("get_student_profile_setup_options")
            .decodeList<AcademicOptionRow>()

        return runCatching {
            StudentSessionResult.ProfileSetupRequired(
                StudentProfileSetup(
                    email = email,
                    enrollmentNumber = enrollmentNumber,
                    academicOptions = rows.map { row ->
                        AcademicOption(
                            departmentId = UUID.fromString(row.departmentId),
                            departmentCode = row.departmentCode,
                            departmentName = row.departmentName,
                            semester = row.semester,
                            academicYear = row.academicYear,
                            shiftId = UUID.fromString(row.shiftId),
                            shiftName = row.shiftName
                        )
                    }
                )
            )
        }.getOrElse { StudentSessionResult.InvalidStudentData }
    }

    private fun Throwable.toSessionFailure(): StudentSessionResult {
        val description = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }

        return when {
            description.contains("invalid login credentials", ignoreCase = true) ->
                StudentSessionResult.InvalidCredentials
            description.contains("network", ignoreCase = true) ||
                description.contains("timeout", ignoreCase = true) ||
                description.contains("unable to resolve host", ignoreCase = true) ||
                description.contains("connect", ignoreCase = true) ->
                StudentSessionResult.NetworkError
            description.contains("refresh", ignoreCase = true) &&
                description.contains("session", ignoreCase = true) ->
                StudentSessionResult.SessionExpired
            else -> StudentSessionResult.UnexpectedError
        }
    }

    private fun Throwable.toSignUpFailure(): StudentSignUpResult {
        val description = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }

        return when {
            description.contains("network", ignoreCase = true) ||
                description.contains("timeout", ignoreCase = true) ||
                description.contains("unable to resolve host", ignoreCase = true) ||
                description.contains("connect", ignoreCase = true) ->
                StudentSignUpResult.NetworkError
            this is AuthWeakPasswordException -> StudentSignUpResult.Rejected
            this is AuthRestException && errorCode in setOf(
                AuthErrorCode.EmailExists,
                AuthErrorCode.UserAlreadyExists,
                AuthErrorCode.WeakPassword,
                AuthErrorCode.SignupDisabled,
                AuthErrorCode.EmailAddressInvalid,
                AuthErrorCode.UnexpectedFailure
            ) -> StudentSignUpResult.Rejected
            else -> StudentSignUpResult.UnexpectedError
        }
    }

    private fun Throwable.toProfileCompletionFailure(): StudentProfileCompletionResult {
        val description = generateSequence(this) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }

        return when {
            description.contains("network", ignoreCase = true) ||
                description.contains("timeout", ignoreCase = true) ||
                description.contains("unable to resolve host", ignoreCase = true) ||
                description.contains("connect", ignoreCase = true) ->
                StudentProfileCompletionResult.NetworkError
            description.contains("authentication required", ignoreCase = true) ||
                description.contains("jwt", ignoreCase = true) ->
                StudentProfileCompletionResult.SessionExpired
            description.contains("enrollment", ignoreCase = true) &&
                description.contains("duplicate", ignoreCase = true) ->
                StudentProfileCompletionResult.DuplicateEnrollmentNumber
            description.contains("permission", ignoreCase = true) ||
                description.contains("row-level security", ignoreCase = true) ||
                description.contains("student profile required", ignoreCase = true) ->
                StudentProfileCompletionResult.PermissionDenied
            description.contains("academic data", ignoreCase = true) ->
                StudentProfileCompletionResult.MissingAcademicData
            description.contains("required profile data", ignoreCase = true) ||
                description.contains("constraint", ignoreCase = true) ->
                StudentProfileCompletionResult.InvalidData
            else -> StudentProfileCompletionResult.UnexpectedError
        }
    }
}
