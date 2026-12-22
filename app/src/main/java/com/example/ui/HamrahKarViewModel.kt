package com.example.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkObserver
import com.example.data.ActivityLog
import com.example.data.AiLetterExtraction
import com.example.data.AiMeetingExtraction
import com.example.data.AiRepository
import com.example.data.AppNotification
import com.example.data.Assignment
import com.example.data.CalendarEvent
import com.example.data.Decision
import com.example.data.Employee
import com.example.data.HamrahKarRepository
import com.example.data.Letter
import com.example.data.Meeting
import com.example.data.Mission
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.Referral
import com.example.data.ReferralStatus
import com.example.data.WorkspaceSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class HamrahKarViewModel(
    private val repository: HamrahKarRepository,
    private val aiRepository: AiRepository,
    networkObserver: NetworkObserver,
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _seedingInProgress = MutableStateFlow(false)
    val seedingInProgress: StateFlow<Boolean> = _seedingInProgress.asStateFlow()

    private val _lastSyncError = MutableStateFlow<String?>(null)
    val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkObserver.observeOnlineStatus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkObserver.isCurrentlyOnline())

    private fun friendlyLocalError(error: Throwable): String =
        error.localizedMessage?.takeIf { it.isNotBlank() } ?: "خطایی در ذخیره‌سازی محلی رخ داد."

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        this.catch { error ->
            if (error is CancellationException) throw error
            _lastSyncError.value = friendlyLocalError(error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val units: StateFlow<List<OrgUnit>> = repository.observeUnits()
        .map { list -> list.sortedBy { it.orderIndex } }
        .safeListState()

    val employees: StateFlow<List<Employee>> = repository.observeEmployees()
        .map { list -> list.sortedBy { it.fullName } }
        .safeListState()

    val assignments: StateFlow<List<Assignment>> = repository.observeAssignments()
        .safeListState()

    val missions: StateFlow<List<Mission>> = repository.observeMissions()
        .map { list -> list.sortedByDescending { it.updatedAtMillis } }
        .safeListState()

    val letters: StateFlow<List<Letter>> = repository.observeLetters()
        .map { list -> list.sortedByDescending { it.updatedAtMillis } }
        .safeListState()

    val referrals: StateFlow<List<Referral>> = repository.observeReferrals()
        .map { list -> list.sortedByDescending { it.updatedAtMillis } }
        .safeListState()

    val meetings: StateFlow<List<Meeting>> = repository.observeMeetings()
        .map { list -> list.sortedByDescending { it.dateJalali } }
        .safeListState()

    val decisions: StateFlow<List<Decision>> = repository.observeDecisions()
        .map { list -> list.sortedByDescending { it.updatedAtMillis } }
        .safeListState()

    val events: StateFlow<List<CalendarEvent>> = repository.observeEvents()
        .map { list -> list.sortedBy { it.dateJalali } }
        .safeListState()

    val notifications: StateFlow<List<AppNotification>> = repository.observeNotifications()
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
        .safeListState()

    val activityLogs: StateFlow<List<ActivityLog>> = repository.observeActivityLogs()
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
        .safeListState()

    val settings: StateFlow<WorkspaceSettings> = repository.observeSettings()
        .map { it ?: WorkspaceSettings() }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(WorkspaceSettings())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkspaceSettings())

    // AI states (strictly draft suggestions)
    private val _letterAiState = MutableStateFlow<AiTaskState<AiLetterExtraction>>(AiTaskState.Idle)
    val letterAiState: StateFlow<AiTaskState<AiLetterExtraction>> = _letterAiState.asStateFlow()

    private val _meetingAiState = MutableStateFlow<AiTaskState<AiMeetingExtraction>>(AiTaskState.Idle)
    val meetingAiState: StateFlow<AiTaskState<AiMeetingExtraction>> = _meetingAiState.asStateFlow()

    init {
        ensureInitialOrganizationSeeded()
    }

    fun clearSyncError() {
        _lastSyncError.value = null
    }

    fun ensureInitialOrganizationSeeded() {
        viewModelScope.launch {
            _seedingInProgress.value = true
            repository.seedInitialOrganizationIfNeeded()
                .onSuccess { seeded ->
                    if (seeded) {
                        _toastMessage.tryEmit("ساختار اولیه ۱۱ مدیریت و ۱۵ پرونده نیرو بارگذاری شد.")
                    }
                }
                .onFailure { e ->
                    _lastSyncError.value = friendlyLocalError(e)
                }
            _seedingInProgress.value = false
        }
    }

    // --- Organization CRUD ---
    fun saveUnit(unit: OrgUnit, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUnit(unit, isNew)
                .onSuccess {
                    _toastMessage.tryEmit(if (isNew) "واحد سازمانی ثبت شد." else "واحد سازمانی به‌روزرسانی شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteUnit(unit: OrgUnit) {
        viewModelScope.launch {
            repository.deleteUnit(unit)
                .onSuccess { _toastMessage.tryEmit("واحد حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun saveEmployee(employee: Employee, isNew: Boolean, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveEmployee(employee, isNew)
                .onSuccess { id ->
                    _toastMessage.tryEmit(if (isNew) "پرونده نیرو ایجاد شد." else "پرونده نیرو ویرایش شد.")
                    onSuccess(id)
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.deleteEmployee(employee)
                .onSuccess { _toastMessage.tryEmit("پرونده نیرو حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun saveAssignment(assignment: Assignment, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAssignment(assignment, isNew)
                .onSuccess {
                    _toastMessage.tryEmit("مسئولیت به پروفایل متصل شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteAssignment(assignment: Assignment) {
        viewModelScope.launch {
            repository.deleteAssignment(assignment)
                .onSuccess { _toastMessage.tryEmit("مسئولیت حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- Missions CRUD ---
    fun saveMission(mission: Mission, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMission(mission, isNew)
                .onSuccess {
                    _toastMessage.tryEmit(if (isNew) "مأموریت جدید ثبت شد." else "مأموریت به‌روزرسانی شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteMission(mission: Mission) {
        viewModelScope.launch {
            repository.deleteMission(mission)
                .onSuccess { _toastMessage.tryEmit("مأموریت حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- Correspondence & Indikator ---
    fun saveLetter(letter: Letter, isNew: Boolean, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveLetter(letter, isNew)
                .onSuccess { id ->
                    _toastMessage.tryEmit(if (isNew) "پیش‌نویس نامه ثبت شد." else "تغییرات نامه ذخیره شد.")
                    onSuccess(id)
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun registerIndicator(letter: Letter) {
        viewModelScope.launch {
            repository.registerIndicatorNumber(letter)
                .onSuccess { num ->
                    _toastMessage.tryEmit("شماره اندیکاتور رسمی ثبت و قفل شد: $num")
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteLetter(letter: Letter) {
        viewModelScope.launch {
            repository.deleteLetter(letter)
                .onSuccess { _toastMessage.tryEmit("پیش‌نویس نامه حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun createReferral(referral: Referral, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createReferral(referral)
                .onSuccess {
                    _toastMessage.tryEmit("ارجاع نامه به «${referral.toUnitName}» ثبت شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun updateReferralStatus(referral: Referral, status: ReferralStatus, actionResult: String) {
        viewModelScope.launch {
            repository.updateReferralStatus(referral, status, actionResult)
                .onSuccess { _toastMessage.tryEmit("نتیجه اقدام ارجاع ذخیره شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- Meetings & Decisions ---
    fun saveMeeting(meeting: Meeting, isNew: Boolean, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMeeting(meeting, isNew)
                .onSuccess { id ->
                    _toastMessage.tryEmit(if (isNew) "جلسه ثبت شد." else "جلسه به‌روزرسانی شد.")
                    onSuccess(id)
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteMeeting(meeting: Meeting) {
        viewModelScope.launch {
            repository.deleteMeeting(meeting)
                .onSuccess { _toastMessage.tryEmit("جلسه حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun saveDecision(decision: Decision, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveDecision(decision, isNew)
                .onSuccess {
                    _toastMessage.tryEmit(if (isNew) "مصوبه ثبت شد." else "وضعیت مصوبه ذخیره شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteDecision(decision: Decision) {
        viewModelScope.launch {
            repository.deleteDecision(decision)
                .onSuccess { _toastMessage.tryEmit("مصوبه حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- Calendar Events ---
    fun saveEvent(event: CalendarEvent, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveEvent(event)
                .onSuccess {
                    _toastMessage.tryEmit("رویداد در تقویم شمسی ثبت شد.")
                    onSuccess()
                }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    fun deleteEvent(event: CalendarEvent) {
        viewModelScope.launch {
            repository.deleteEvent(event)
                .onSuccess { _toastMessage.tryEmit("رویداد حذف شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- Notifications & Settings ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        val unread = notifications.value.filter { !it.read }.map { it.id }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(unread)
                .onSuccess { _toastMessage.tryEmit("همه اعلان‌ها خوانده شدند.") }
        }
    }

    fun updateSettings(updated: WorkspaceSettings) {
        viewModelScope.launch {
            repository.updateSettings(updated)
                .onSuccess { _toastMessage.tryEmit("تنظیمات ذخیره شد.") }
                .onFailure { _toastMessage.tryEmit(friendlyLocalError(it)) }
        }
    }

    // --- AI Actions (Smart Letter Reader & Meeting Processor) ---
    fun resetLetterAiState() {
        _letterAiState.value = AiTaskState.Idle
    }

    fun analyzeLetterWithAi(text: String, bitmap: Bitmap?) {
        if (text.isBlank() && bitmap == null) {
            _letterAiState.value = AiTaskState.Error("متن نامه یا تصویر/PDF را وارد کنید.")
            return
        }
        viewModelScope.launch {
            _letterAiState.value = AiTaskState.Loading
            val dirNames = units.value.filter { it.level == OrgLevel.DIRECTORATE.name }.map { it.name }
            val existingSubjects = letters.value.map { it.subject }
            aiRepository.extractLetterInfo(text, bitmap, dirNames, existingSubjects)
                .onSuccess { _letterAiState.value = AiTaskState.Success(it) }
                .onFailure { e ->
                    _letterAiState.value = AiTaskState.Error(
                        e.localizedMessage ?: "پردازش نامه‌خوان هوشمند ناموفق بود.",
                    )
                }
        }
    }

    fun resetMeetingAiState() {
        _meetingAiState.value = AiTaskState.Idle
    }

    fun analyzeMeetingWithAi(
        meetingTitle: String,
        transcriptText: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
    ) {
        if (transcriptText.isBlank() && (audioBytes == null || audioBytes.isEmpty())) {
            _meetingAiState.value = AiTaskState.Error("فایل صوتی یا متن مذاکرات جلسه را وارد کنید.")
            return
        }
        viewModelScope.launch {
            _meetingAiState.value = AiTaskState.Loading
            val dirNames = units.value.filter { it.level == OrgLevel.DIRECTORATE.name }.map { it.name }
            val staff = employees.value.map { it.fullName }
            aiRepository.processMeetingContent(
                meetingTitle = meetingTitle.ifBlank { "جلسه شورای داخلی معاونت" },
                transcriptText = transcriptText,
                audioBytes = audioBytes,
                audioMimeType = audioMimeType,
                availableDirectorates = dirNames,
                staffNames = staff,
            )
                .onSuccess { _meetingAiState.value = AiTaskState.Success(it) }
                .onFailure { e ->
                    _meetingAiState.value = AiTaskState.Error(
                        e.localizedMessage ?: "پردازش هوشمند جلسه ناموفق بود.",
                    )
                }
        }
    }
}
