package com.example.reportit.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportit.data.local.LocalCacheManager
import com.example.reportit.data.model.Complaint
import com.example.reportit.data.model.ComplaintStatus
import com.example.reportit.data.model.DraftComplaint
import com.example.reportit.data.repository.AuthRepository
import com.example.reportit.data.repository.ComplaintRepository
import com.example.reportit.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ComplaintViewModel : ViewModel() {

    private val complaintRepository = ComplaintRepository()
    private val authRepository = AuthRepository()
    private val networkMonitor = com.example.reportit.util.NetworkMonitor(
        com.example.reportit.ReportItApplication.appContext
    )

    private val _complaints = MutableStateFlow<List<Complaint>>(emptyList())
    val complaints: StateFlow<List<Complaint>> = _complaints.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<ComplaintStatus?>(null)
    val selectedStatusFilter: StateFlow<ComplaintStatus?> = _selectedStatusFilter.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _operationSuccess = MutableStateFlow(false)
    val operationSuccess: StateFlow<Boolean> = _operationSuccess.asStateFlow()

    /**
     * True when the last network sync failed (device is offline).
     * The UI shows a subtle offline banner instead of a red error in this case.
     */
    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private var wasOffline = false
    private var hasStartedObserving = false

    init {
        loadComplaints()
        observeConnectivity()
    }

    fun loadComplaints() {
        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            complaintRepository.getComplaints(userId)
                .onSuccess { complaints ->
                    LocalCacheManager.cacheComplaints(userId, complaints)
                    _complaints.value = complaints
                    _isOffline.value = false
                    _errorMessage.value = null
                }
                .onFailure { error ->
                    val cached = LocalCacheManager.getCachedComplaints(userId)
                    _isOffline.value = true
                    _errorMessage.value = null          // banner is enough
                    if (cached.isNotEmpty()) {
                        _complaints.value = cached
                    } else {
                        _complaints.value = emptyList()
                    }
                }
            _isLoading.value = false
        }
    }

    /**
     * Offline-first observation:
     *  1. Room emits the cached list immediately (instant offline display).
     *  2. A parallel coroutine syncs with the network and writes updates into Room.
     *  3. Room detects the write and re-emits, updating the UI automatically.
     */
    fun observeComplaints() {
        if (hasStartedObserving) return
        hasStartedObserving = true

        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            // Leg 1 — always show what Room has (works offline)
            launch {
                LocalCacheManager.observeCachedComplaints(userId).collect { cached ->
                    _complaints.value = cached
                }
            }

            // Leg 2 — sync from network whenever a Realtime event fires
            launch {
                complaintRepository.observeComplaints(userId).collect { updated ->
                    // Persist to Room; Leg 1 collector picks up the change automatically
                    LocalCacheManager.cacheComplaints(userId, updated)
                    _isOffline.value = false
                }
            }
        }
    }

    /**
     * Watches live connectivity and re-pulls from Supabase the moment the
     * device comes back online — so anything cleared (e.g. via Settings'
     * "Clear Local Cache") or missed while offline reappears automatically,
     * without waiting for the user to manually refresh.
     */
    private fun observeConnectivity() {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online && wasOffline) {
                    loadComplaints()
                }
                wasOffline = !online
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        complaintRepository.disconnectRealtime()
    }

    fun setStatusFilter(status: ComplaintStatus?) {
        _selectedStatusFilter.value = status
    }

    fun getFilteredComplaints(): List<Complaint> {
        val filter = _selectedStatusFilter.value
        return if (filter == null) {
            _complaints.value
        } else {
            _complaints.value.filter { it.complaintStatus == filter }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _operationSuccess.value = false
    }
}

class SubmitComplaintViewModel : ViewModel() {

    private val complaintRepository = ComplaintRepository()
    private val authRepository = AuthRepository()

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _description = MutableStateFlow("")
    val description: StateFlow<String> = _description.asStateFlow()

    private val _category = MutableStateFlow("Other")
    val category: StateFlow<String> = _category.asStateFlow()

    private val _imageUri = MutableStateFlow<Uri?>(null)
    val imageUri: StateFlow<Uri?> = _imageUri.asStateFlow()

    private val _latitude = MutableStateFlow<Double?>(null)
    val latitude: StateFlow<Double?> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow<Double?>(null)
    val longitude: StateFlow<Double?> = _longitude.asStateFlow()

    private val _locationText = MutableStateFlow<String?>(null)
    val locationText: StateFlow<String?> = _locationText.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _operationSuccess = MutableStateFlow(false)
    val operationSuccess: StateFlow<Boolean> = _operationSuccess.asStateFlow()

    private val _existingComplaint = MutableStateFlow<Complaint?>(null)
    val existingComplaint: StateFlow<Complaint?> = _existingComplaint.asStateFlow()

    private val _showDeleteConfirmation = MutableStateFlow(false)
    val showDeleteConfirmation: StateFlow<Boolean> = _showDeleteConfirmation.asStateFlow()

    init {
        viewModelScope.launch { loadDraft() }
    }

    fun loadComplaintById(complaintId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            complaintRepository.getComplaintById(complaintId)
                .onSuccess { complaint -> loadComplaintForEdit(complaint) }
                .onFailure { _errorMessage.value = "Failed to load complaint. Please try again." }
            _isLoading.value = false
        }
    }

    fun loadComplaintForEdit(complaint: Complaint) {
        _existingComplaint.value = complaint
        _title.value = complaint.title
        _description.value = complaint.description
        _category.value = complaint.category
        _latitude.value = complaint.location_latitude
        _longitude.value = complaint.location_longitude
    }

    fun updateTitle(value: String) {
        _title.value = value
        autoSaveDraft()
    }

    fun updateDescription(value: String) {
        _description.value = value
        autoSaveDraft()
    }

    fun updateCategory(value: String) {
        _category.value = value
        autoSaveDraft()
    }

    fun setImageUri(uri: Uri?) {
        _imageUri.value = uri
        autoSaveDraft()
    }

    fun setLocation(lat: Double?, lng: Double?, text: String?) {
        _latitude.value = lat
        _longitude.value = lng
        _locationText.value = text
        autoSaveDraft()
    }

    private var draftSaveJob: Job? = null
    private fun autoSaveDraft() {
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(1000)
            saveDraft()
        }
    }

    private suspend fun loadDraft() {
        val draft = LocalCacheManager.getDraft() ?: return
        _title.value = draft.title
        _description.value = draft.description
        _category.value = draft.category
        _latitude.value = draft.latitude
        _longitude.value = draft.longitude
    }

    private suspend fun saveDraft() {
        LocalCacheManager.saveDraft(
            DraftComplaint(
                title = _title.value,
                description = _description.value,
                category = _category.value,
                imageUri = _imageUri.value?.toString(),
                latitude = _latitude.value,
                longitude = _longitude.value
            )
        )
    }

    fun validateInputs(): Boolean {
        return when {
            _title.value.isBlank() -> {
                _errorMessage.value = "Title is required"
                false
            }
            _description.value.isBlank() -> {
                _errorMessage.value = "Description is required"
                false
            }
            _category.value.isBlank() -> {
                _errorMessage.value = "Please select a category"
                false
            }
            else -> true
        }
    }

    fun submitComplaint(context: Context) {
        if (!validateInputs()) return

        // ── Offline guard ─────────────────────────────────────────────────────
        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value =
                "You're offline. Your draft has been saved — connect to the internet and try again."
            return
        }

        val userId = authRepository.currentUserId
        if (userId == null) {
            _errorMessage.value = "Not authenticated"
            return
        }

        viewModelScope.launch {
            saveDraft()
            _isLoading.value = true
            complaintRepository.submitComplaint(
                userId = userId,
                title = _title.value.trim(),
                description = _description.value.trim(),
                category = _category.value,
                imageUri = _imageUri.value,
                latitude = _latitude.value,
                longitude = _longitude.value,
                context = context
            )
                .onSuccess {
                    LocalCacheManager.clearDraft()
                    _operationSuccess.value = true
                }
                .onFailure { error ->
                    _errorMessage.value = NetworkUtils.friendlyMessage(error)
                }
            _isLoading.value = false
        }
    }

    fun updateComplaint(context: Context) {
        val complaint = _existingComplaint.value ?: return
        if (!validateInputs()) return

        // ── Offline guard ─────────────────────────────────────────────────────
        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value =
                "You're offline. Please connect to the internet to update your complaint."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            complaintRepository.updateComplaint(
                complaintId = complaint.id,
                title = _title.value.trim(),
                description = _description.value.trim(),
                category = _category.value,
                imageUri = _imageUri.value,
                latitude = _latitude.value,
                longitude = _longitude.value,
                context = context
            )
                .onSuccess { _operationSuccess.value = true }
                .onFailure { error ->
                    _errorMessage.value = NetworkUtils.friendlyMessage(error)
                }
            _isLoading.value = false
        }
    }

    fun markAsResolved(context: Context) {
        val complaint = _existingComplaint.value ?: return

        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value =
                "You're offline. Please connect to the internet to mark as resolved."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            complaintRepository.markComplaintAsResolved(complaint.id)
                .onSuccess { updated ->
                    _existingComplaint.value = updated
                    _operationSuccess.value = true
                }
                .onFailure { error ->
                    _errorMessage.value = NetworkUtils.friendlyMessage(error)
                }
            _isLoading.value = false
        }
    }

    fun deleteComplaint(context: Context) {
        val complaint = _existingComplaint.value ?: return

        // ── Offline guard ─────────────────────────────────────────────────────
        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value =
                "You're offline. Please connect to the internet to delete this complaint."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            complaintRepository.deleteComplaint(complaint.id)
                .onSuccess { _operationSuccess.value = true }
                .onFailure { error ->
                    _errorMessage.value = NetworkUtils.friendlyMessage(error)
                }
            _isLoading.value = false
        }
    }

    fun showDeleteConfirm() { _showDeleteConfirmation.value = true }
    fun hideDeleteConfirm() { _showDeleteConfirmation.value = false }

    fun clearError() { _errorMessage.value = null }
    fun clearSuccess() { _operationSuccess.value = false }
}