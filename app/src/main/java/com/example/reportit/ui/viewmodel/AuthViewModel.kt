package com.example.reportit.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reportit.data.local.LocalCacheManager
import com.example.reportit.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ViewModel for handling user login and registration
class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _isLoginMode = MutableStateFlow(true)
    val isLoginMode: StateFlow<Boolean> = _isLoginMode.asStateFlow()

    private var isUserInitiatedAuthInFlight = false

    init {
        observeSession()
    }

    // Check if user is already logged in
    private fun observeSession() {
        viewModelScope.launch {
            authRepository.authStateFlow.collect { state ->
                if (isUserInitiatedAuthInFlight || _uiState.value is AuthUiState.Error) {
                    return@collect
                }
                
                if (state is AuthRepository.AuthState.Authenticated) {
                    _uiState.value = AuthUiState.Authenticated
                } else if (state is AuthRepository.AuthState.NotAuthenticated) {
                    _uiState.value = AuthUiState.NotAuthenticated
                } else {
                    _uiState.value = AuthUiState.Loading
                }
            }
        }
    }

    // Switch between login and signup mode
    fun toggleAuthMode() {
        _isLoginMode.value = !_isLoginMode.value
    }

    // Sign in user with email and password
    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Email and password are required")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email")
            return
        }
        if (password.length < 6) {
            _uiState.value = AuthUiState.Error("Password must be at least 6 characters")
            return
        }

        viewModelScope.launch {
            isUserInitiatedAuthInFlight = true
            _uiState.value = AuthUiState.Loading
            
            val result = authRepository.signIn(email, password)
            if (result.isSuccess) {
                _uiState.value = AuthUiState.Authenticated
            } else {
                val error = result.exceptionOrNull()
                Log.e("AuthViewModel", "Sign in error", error)
                val errorMessage = if (error != null) parseAuthError(error) else "Login failed"
                _uiState.value = AuthUiState.Error(errorMessage)
            }
            
            isUserInitiatedAuthInFlight = false
        }
    }

    // Register a new user account
    fun signUp(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Email and password are required")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email")
            return
        }
        if (password.length < 6) {
            _uiState.value = AuthUiState.Error("Password must be at least 6 characters")
            return
        }

        viewModelScope.launch {
            isUserInitiatedAuthInFlight = true
            _uiState.value = AuthUiState.Loading
            
            val result = authRepository.signUp(email, password)
            if (result.isSuccess) {
                _uiState.value = AuthUiState.Authenticated
            } else {
                val error = result.exceptionOrNull()
                Log.e("AuthViewModel", "Sign up error", error)
                val errorMessage = if (error != null) parseAuthError(error) else "Sign up failed"
                _uiState.value = AuthUiState.Error(errorMessage)
            }
            
            isUserInitiatedAuthInFlight = false
        }
    }

    // Sign out user and clear cache
    suspend fun signOut() {
        authRepository.signOut()
        LocalCacheManager.clearAllCache()
        _uiState.value = AuthUiState.NotAuthenticated
    }

    // Clear error message state
    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.NotAuthenticated
        }
    }

    // Helper to get simple error message for user
    private fun parseAuthError(error: Throwable): String {
        val msg = error.message.orEmpty().lowercase()
        
        if (msg.contains("invalid") || msg.contains("credentials")) {
            return "Invalid email or password. Please try again."
        }
        if (msg.contains("already") || msg.contains("registered")) {
            return "An account with this email already exists."
        }
        if (msg.contains("network") || msg.contains("timeout") || msg.contains("unable to resolve")) {
            return "Network error. Please check your internet connection."
        }
        
        return if (!error.message.isNullOrBlank()) {
            error.message!!
        } else {
            "Something went wrong. Please try again."
        }
    }

    sealed class AuthUiState {
        data object Loading : AuthUiState()
        data object Authenticated : AuthUiState()
        data object NotAuthenticated : AuthUiState()
        data class Error(val message: String) : AuthUiState()
    }
}