package com.swahilib.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swahilib.BuildConfig
import com.swahilib.core.data.repos.games.EngagementRepo
import com.swahilib.core.data.repos.utils.PrefsRepo
import com.swahilib.core.data.worker.SyncScheduler
import com.swahilib.legal.LegalAgreementRepository
import com.swahilib.legal.LegalUrls
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefsRepo: PrefsRepo,
    private val engageRepo: EngagementRepo,
    private val legalAgreementRepo: LegalAgreementRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _lastLoginOutcome = MutableStateFlow<EngagementRepo.DailyLoginOutcome?>(null)
    val lastLoginOutcome: StateFlow<EngagementRepo.DailyLoginOutcome?> = _lastLoginOutcome.asStateFlow()

    private val _destination = MutableStateFlow<Destination>(Destination.Home)
    val destination: StateFlow<Destination> = _destination.asStateFlow()

    init {
        initializeApp()
    }

    private fun initializeApp() {
        viewModelScope.launch {
            if (prefsRepo.installDate == 0L) {
                prefsRepo.installDate = System.currentTimeMillis()
            }

            if (BuildConfig.REQUIRE_PRIVACY_AGREEMENT &&
                !legalAgreementRepo.hasAccepted(LegalUrls.PRIVACY_POLICY_VERSION)
            ) {
                _destination.value = Destination.LegalAgreement
            } else {
                initializeContent()
            }

            _isReady.value = true
        }
    }

    // Starts services that require agreement acceptance.
    private suspend fun initializeContent() {
        _destination.value = Destination.Home
        Log.d(TAG, "Scheduling sync on launch")
        SyncScheduler.scheduleOnLaunch(context)

        runCatching { engageRepo.onAppOpen() }
            .onSuccess { _lastLoginOutcome.value = it }
            .onFailure { Log.e(TAG, "onAppOpen failed: ${it.message}", it) }
    }

    // Records policy acceptance before starting app services.
    fun acceptPrivacyPolicy() {
        viewModelScope.launch {
            legalAgreementRepo.accept(LegalUrls.PRIVACY_POLICY_VERSION)
            initializeContent()
        }
    }

    fun consumeLoginOutcome() { _lastLoginOutcome.value = null }

    // Identifies the startup destination for the active flavor.
    sealed interface Destination {
        data object Home : Destination
        data object LegalAgreement : Destination
    }

    companion object {
        private const val TAG = "MainViewModel"
    }
}
