package com.example.tagaloggo.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.local.preferences.UserPreferencesDataStore
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.AppError
import com.example.tagaloggo.util.AppResult
import com.example.tagaloggo.util.InputValidators
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    // Login
    val loginEmail: String = "",
    val loginPassword: String = "",
    val loginErrorMessage: String? = null,
    val failedLoginCount: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val isSubmittingLogin: Boolean = false,

    // Register
    val registerName: String = "",
    val registerEmail: String = "",
    val registerPassword: String = "",
    val registerConfirmPassword: String = "",
    val registerNameError: String? = null,
    val registerEmailError: String? = null,
    val registerPasswordError: String? = null,
    val registerConfirmError: String? = null,
    val registerGeneralError: String? = null,
    val isSubmittingRegister: Boolean = false,

    // Reset Password Bottom Sheet (REQ-12)
    val showResetPasswordSheet: Boolean = false,
    val resetEmail: String = "",
    val resetEmailError: String? = null,
    val resetSuccessMessage: String? = null,
    val isSubmittingReset: Boolean = false
)

/**
 * ViewModel autentikasi akun yang menerapkan seluruh aturan bisnis SF-1 s.d. SF-3:
 * - Validasi per kolom registrasi (REQ-05, BR-02)
 * - Pesan umum "Email atau kata sandi salah" saat login gagal (REQ-10)
 * - Kunci tombol Masuk selama 30 detik disertai hitung mundur setelah 5 kali gagal beruntun (REQ-11, BR-03)
 * - Bottom sheet pemulihan kata sandi (REQ-12)
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var lockoutTimerJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.sessionExpiredMessage.collect { expiredMsg ->
                if (!expiredMsg.isNullOrBlank()) {
                    _uiState.update { it.copy(loginErrorMessage = expiredMsg) }
                    authRepository.clearSessionExpiredMessage()
                }
            }
        }
    }

    fun onLoginEmailChange(value: String) {
        _uiState.update { it.copy(loginEmail = value, loginErrorMessage = null) }
    }

    fun onLoginPasswordChange(value: String) {
        _uiState.update { it.copy(loginPassword = value, loginErrorMessage = null) }
    }

    fun submitLogin() {
        val state = _uiState.value
        if (state.lockoutRemainingSeconds > 0 || state.isSubmittingLogin) return

        val emailErr = InputValidators.validateEmail(state.loginEmail)
        if (emailErr != null || state.loginPassword.isBlank()) {
            val msg = emailErr ?: "Kata sandi wajib diisi."
            _uiState.update { it.copy(loginErrorMessage = msg) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingLogin = true, loginErrorMessage = null) }
            when (val result = authRepository.login(state.loginEmail, state.loginPassword)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingLogin = false,
                            failedLoginCount = 0,
                            loginPassword = "",
                            loginErrorMessage = null
                        )
                    }
                }
                is AppResult.Error -> {
                    // BR-03 & REQ-11: Hanya kegagalan kredensial yang menambah hitungan lockout,
                    // bukan gangguan jaringan / luring agar pengguna tidak terkunci saat sinyal putus.
                    val isCredentialFailure = result.error is AppError.Validation
                    val newFailCount = if (isCredentialFailure) {
                        _uiState.value.failedLoginCount + 1
                    } else {
                        _uiState.value.failedLoginCount
                    }
                    val shouldLockout = isCredentialFailure &&
                        newFailCount >= AppConfig.MAX_FAILED_LOGIN_ATTEMPTS
                    _uiState.update {
                        it.copy(
                            isSubmittingLogin = false,
                            failedLoginCount = if (shouldLockout) 0 else newFailCount,
                            loginErrorMessage = result.error.userMessage
                        )
                    }
                    if (shouldLockout) {
                        startLockoutCountdown()
                    }
                }
            }
        }
    }

    private fun startLockoutCountdown() {
        lockoutTimerJob?.cancel()
        lockoutTimerJob = viewModelScope.launch {
            for (remaining in AppConfig.LOGIN_LOCKOUT_SECONDS downTo 1) {
                _uiState.update { it.copy(lockoutRemainingSeconds = remaining) }
                delay(1_000L)
            }
            _uiState.update { it.copy(lockoutRemainingSeconds = 0, loginErrorMessage = null) }
        }
    }

    // --- Registrasi (REQ-04..07) ---
    fun onRegisterNameChange(value: String) {
        _uiState.update { it.copy(registerName = value, registerNameError = null, registerGeneralError = null) }
    }

    fun onRegisterEmailChange(value: String) {
        _uiState.update { it.copy(registerEmail = value, registerEmailError = null, registerGeneralError = null) }
    }

    fun onRegisterPasswordChange(value: String) {
        _uiState.update { it.copy(registerPassword = value, registerPasswordError = null, registerGeneralError = null) }
    }

    fun onRegisterConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(registerConfirmPassword = value, registerConfirmError = null, registerGeneralError = null) }
    }

    fun submitRegister() {
        val state = _uiState.value
        if (state.isSubmittingRegister) return

        val nameErr = InputValidators.validateFullName(state.registerName)
        val emailErr = InputValidators.validateEmail(state.registerEmail)
        val passErr = InputValidators.validateRegistrationPassword(state.registerPassword)
        val confirmErr = InputValidators.validateConfirmPassword(
            state.registerPassword,
            state.registerConfirmPassword
        )

        if (nameErr != null || emailErr != null || passErr != null || confirmErr != null) {
            _uiState.update {
                it.copy(
                    registerNameError = nameErr,
                    registerEmailError = emailErr,
                    registerPasswordError = passErr,
                    registerConfirmError = confirmErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRegister = true, registerGeneralError = null) }
            when (
                val result = authRepository.register(
                    fullName = state.registerName,
                    email = state.registerEmail,
                    password = state.registerPassword
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingRegister = false,
                            registerPassword = "",
                            registerConfirmPassword = ""
                        )
                    }
                }
                is AppResult.Error -> {
                    val isEmailField = (result.error as? com.example.tagaloggo.util.AppError.Validation)?.field == "email"
                    _uiState.update {
                        it.copy(
                            isSubmittingRegister = false,
                            registerEmailError = if (isEmailField) result.error.userMessage else null,
                            registerGeneralError = if (!isEmailField) result.error.userMessage else null
                        )
                    }
                }
            }
        }
    }

    // --- Reset Kata Sandi Bottom Sheet (REQ-12) ---
    fun openResetPasswordSheet() {
        _uiState.update {
            it.copy(
                showResetPasswordSheet = true,
                resetEmail = it.loginEmail,
                resetEmailError = null,
                resetSuccessMessage = null
            )
        }
    }

    fun dismissResetPasswordSheet() {
        _uiState.update {
            it.copy(
                showResetPasswordSheet = false,
                resetEmailError = null,
                resetSuccessMessage = null
            )
        }
    }

    fun onResetEmailChange(value: String) {
        _uiState.update { it.copy(resetEmail = value, resetEmailError = null, resetSuccessMessage = null) }
    }

    fun submitPasswordReset() {
        val state = _uiState.value
        val emailErr = InputValidators.validateEmail(state.resetEmail)
        if (emailErr != null) {
            _uiState.update { it.copy(resetEmailError = emailErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingReset = true, resetEmailError = null) }
            authRepository.sendPasswordResetEmail(state.resetEmail)
            _uiState.update {
                it.copy(
                    isSubmittingReset = false,
                    resetSuccessMessage = "Tautan pemulihan kata sandi telah dikirim ke ${state.resetEmail.trim()} bila email terdaftar."
                )
            }
        }
    }

    // --- Onboarding (REQ-01..03) ---
    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesDataStore.setOnboardingDone(true)
            onDone()
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            preferencesDataStore: UserPreferencesDataStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(authRepository, preferencesDataStore) as T
            }
        }
    }
}
