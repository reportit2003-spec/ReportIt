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

    private fun observeSession() {
        viewModelScope.launch {
            authRepository.authStateFlow.collect { state ->

                if (isUserInitiatedAuthInFlight || _uiState.value is AuthUiState.Error) return@collect
                _uiState.value = when (state) {
                    AuthRepository.AuthState.Authenticated -> AuthUiState.Authenticated
                    AuthRepository.AuthState.NotAuthenticated -> AuthUiState.NotAuthenticated
                    AuthRepository.AuthState.Loading -> AuthUiState.Loading
                }
            }
        }
    }

    fun toggleAuthMode() {
        _isLoginMode.value = !_isLoginMode.value
    }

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
            authRepository.signIn(email, password)
                .onSuccess {
                    _uiState.value = AuthUiState.Authenticated
                }
                .onFailure { error ->
                    Log.e("AuthViewModel", "Sign in error", error)
                    _uiState.value = AuthUiState.Error(
                        parseAuthError(error)
                    )
                }
            isUserInitiatedAuthInFlight = false
        }
    }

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
            authRepository.signUp(email, password)
                .onSuccess {
                    _uiState.value = AuthUiState.Authenticated
                }
                .onFailure { error ->
                    Log.e("AuthViewModel", "Sign up error", error)
                    _uiState.value = AuthUiState.Error(
                        parseAuthError(error)
                    )
                }
            isUserInitiatedAuthInFlight = false
        }
    }

    suspend fun signOut() {
        authRepository.signOut()
        LocalCacheManager.clearAllCache()
        _uiState.value = AuthUiState.NotAuthenticated
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.NotAuthenticated
        }
    }

    private fun parseAuthError(error: Throwable): String {
        var currentError: Throwable? = error
        var isDnsError = false

        while (currentError != null) {
            if (currentError is java.net.UnknownHostException) {
                isDnsError = true
            }
            currentError = currentError.cause
        }

        val msg = (error.message.orEmpty() + " " + error.cause?.message.orEmpty()).lowercase()

        return when {
            "invalid_credentials" in msg || "invalid login" in msg ->
                "Invalid email or password. Please try again."
            "user already registered" in msg || "already been registered" in msg ->
                "An account with this email already exists. Try signing in."
            "email not confirmed" in msg ->
                "Please verify your email before signing in."
            "too many requests" in msg || "rate limit" in msg ->
                "Too many attempts. Please wait a moment and try again."
            isDnsError || "unable to resolve host" in msg || "no address associated with hostname" in msg ->
                "Cannot resolve backend domain. If you just unpaused Supabase, toggle Wi-Fi or Airplane mode on your device to clear DNS cache."
            "network" in msg || "timeout" in msg ->
                "Network error. Please check your internet connection."
            "weak password" in msg ->
                "Password is too weak. Please use a stronger password."
            else -> {
                if (!error.message.isNullOrBlank()) {
                    error.message!!
                } else {
                    "Something went wrong. Please try again."
                }
            }
        }
    }

    sealed class AuthUiState {
        data object Loading : AuthUiState()
        data object Authenticated : AuthUiState()
        data object NotAuthenticated : AuthUiState()
        data class Error(val message: String) : AuthUiState()
    }
}