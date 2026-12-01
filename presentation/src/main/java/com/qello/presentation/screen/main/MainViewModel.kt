package com.qello.presentation.screen.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.LocationConsentRepository
import com.qello.domain.result.AppError
import com.qello.presentation.mapper.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val directionRepository: DirectionRepository,
    private val locationConsentRepository: LocationConsentRepository,
) : ViewModel() {
    private var presenceSent = false
    private val location = MutableStateFlow<Location?>(null)

    private val _sideEffect = Channel<MainSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<MainSideEffect> = _sideEffect.receiveAsFlow()

    init {
        combine(
            locationConsentRepository.consent,
            location,
        ) { consent, snapshot ->
            if (consent?.consented == false) presenceSent = false
            if (consent?.consented == true && snapshot != null && !presenceSent) {
                presenceSent = true
                viewModelScope.launch {
                    directionRepository.updatePresence(
                        latitude = snapshot.latitude,
                        longitude = snapshot.longitude,
                        accuracyMeters = snapshot.accuracyMeters,
                    )
                }
            }
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            try {
                val consent = locationConsentRepository.refresh()
                if (!consent.consented) {
                    _sideEffect.send(MainSideEffect.NavigateToLocationConsent)
                }
            } catch (error: AppError) {
                _sideEffect.send(MainSideEffect.ShowSnackbar(error.toMessageRes()))
            }
        }
    }

    fun onLocationObtained(latitude: Double, longitude: Double, accuracyMeters: Double) {
        location.value = Location(latitude, longitude, accuracyMeters)
    }

    private data class Location(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
    )
}
