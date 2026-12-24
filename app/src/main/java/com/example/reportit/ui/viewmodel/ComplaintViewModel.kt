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

// ViewModel to manage complaints list and submitting complaints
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

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private var wasOffline = false
    private var hasStartedObserving = false

    init {
        loadComplaints()
        observeConnectivity()
    }

    // Function to load all complaints for current user
    fun loadComplaints() {
        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val result = complaintRepository.getComplaints(userId)
            
            if (result.isSuccess) {
                val list = result.getOrDefault(emptyList())
                LocalCacheManager.cacheComplaints(userId, list)
                _complaints.value = list
                _isOffline.value = false
                _errorMessage.value = null
            } else {
                val cached = LocalCacheManager.getCachedComplaints(userId)
                _isOffline.value = true
                _errorMessage.value = null
                if (cached.isNotEmpty()) {
                    _complaints.value = cached
                } else {
                    _complaints.value = emptyList()
                }
            }
            _isLoading.value = false
        }
    }

    // Observe local cache and realtime database updates
    fun observeComplaints() {
        if (hasStartedObserving) return
        hasStartedObserving = true

        val userId = authRepository.currentUserId ?: return
        viewModelScope.launch {
            launch {
                LocalCacheManager.observeCachedComplaints(userId).collect { cached ->
                    _complaints.value = cached
                }
            }

            launch {
                complaintRepository.observeComplaints(userId).collect { updated ->
                    LocalCacheManager.cacheComplaints(userId, updated)
                    _isOffline.value = false
                }
            }
        }
    }

    // Check internet connection changes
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

    // Filter complaints by status
    fun setStatusFilter(status: ComplaintStatus?) {
        _selectedStatusFilter.value = status
    }

    // Get filtered complaints list
    fun getFilteredComplaints(): List<Complaint> {
        val filter = _selectedStatusFilter.value
        if (filter == null) {
            return _complaints.value
        } else {
            val list = mutableListOf<Complaint>()
            for (c in _complaints.value) {
                if (c.complaintStatus == filter) {
                    list.add(c)
                }
            }
            return list
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _operationSuccess.value = false
    }
}

// ViewModel for creating and updating a single complaint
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

    // Load complaint details for editing
    fun loadComplaintById(complaintId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = complaintRepository.getComplaintById(complaintId)
            if (result.isSuccess) {
                val complaint = result.getOrNull()
                if (complaint != null) {
                    loadComplaintForEdit(complaint)
                }
            } else {
                _errorMessage.value = "Failed to load complaint. Please try again."
            }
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

    // Validate form inputs
    fun validateInputs(): Boolean {
        if (_title.value.isBlank()) {
            _errorMessage.value = "Title is required"
            return false
        }
        if (_description.value.isBlank()) {
            _errorMessage.value = "Description is required"
            return false
        }
        if (_category.value.isBlank()) {
            _errorMessage.value = "Please select a category"
            return false
        }
        return true
    }

    // Submit new complaint to server
    fun submitComplaint(context: Context) {
        if (!validateInputs()) return

        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value = "You're offline. Your draft has been saved."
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
            
            val result = complaintRepository.submitComplaint(
                userId = userId,
                title = _title.value.trim(),
                description = _description.value.trim(),
                category = _category.value,
                imageUri = _imageUri.value,
                latitude = _latitude.value,
                longitude = _longitude.value,
                context = context
            )
            
            if (result.isSuccess) {
                LocalCacheManager.clearDraft()
                _operationSuccess.value = true
            } else {
                val error = result.exceptionOrNull()
                _errorMessage.value = if (error != null) NetworkUtils.friendlyMessage(error) else "Failed to submit"
            }
            _isLoading.value = false
        }
    }

    // Update existing complaint
    fun updateComplaint(context: Context) {
        val complaint = _existingComplaint.value ?: return
        if (!validateInputs()) return

        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value = "You're offline. Please connect to internet."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            
            val result = complaintRepository.updateComplaint(
                complaintId = complaint.id,
                title = _title.value.trim(),
                description = _description.value.trim(),
                category = _category.value,
                imageUri = _imageUri.value,
                latitude = _latitude.value,
                longitude = _longitude.value,
                context = context
            )
            
            if (result.isSuccess) {
                _operationSuccess.value = true
            } else {
                val error = result.exceptionOrNull()
                _errorMessage.value = if (error != null) NetworkUtils.friendlyMessage(error) else "Failed to update"
            }
            _isLoading.value = false
        }
    }

    // Mark complaint as resolved
    fun markAsResolved(context: Context) {
        val complaint = _existingComplaint.value ?: return

        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value = "You're offline. Please connect to internet."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = complaintRepository.markComplaintAsResolved(complaint.id)
            if (result.isSuccess) {
                _existingComplaint.value = result.getOrNull()
                _operationSuccess.value = true
            } else {
                val error = result.exceptionOrNull()
                _errorMessage.value = if (error != null) NetworkUtils.friendlyMessage(error) else "Failed to update"
            }
            _isLoading.value = false
        }
    }

    // Delete complaint
    fun deleteComplaint(context: Context) {
        val complaint = _existingComplaint.value ?: return

        if (!NetworkUtils.isOnline(context)) {
            _errorMessage.value = "You're offline. Please connect to internet."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = complaintRepository.deleteComplaint(complaint.id)
            if (result.isSuccess) {
                _operationSuccess.value = true
            } else {
                val error = result.exceptionOrNull()
                _errorMessage.value = if (error != null) NetworkUtils.friendlyMessage(error) else "Failed to delete"
            }
            _isLoading.value = false
        }
    }

    fun showDeleteConfirm() { _showDeleteConfirmation.value = true }
    fun hideDeleteConfirm() { _showDeleteConfirmation.value = false }

    fun clearError() { _errorMessage.value = null }
    fun clearSuccess() { _operationSuccess.value = false }
}