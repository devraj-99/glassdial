package com.glassdial.phone.core

import android.telecom.Call
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Single source of truth for the active call. The InCallService pushes the
 * current Call here; the call activities observe the flows.
 */
object CallManager {

    private val _call = MutableStateFlow<Call?>(null)
    val call: StateFlow<Call?> = _call

    private val _state = MutableStateFlow(Call.STATE_NEW)
    val state: StateFlow<Int> = _state

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted

    private val _audioRoute = MutableStateFlow(android.telecom.CallAudioState.ROUTE_EARPIECE)
    val audioRoute: StateFlow<Int> = _audioRoute

    /** Set when the call ended while a UI was up, so activities can finish. */
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation

    var service: InCallService? = null

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            _state.value = state
        }
        override fun onDetailsChanged(call: Call, details: Call.Details) {
            // force recompose
            _call.value = call
        }
    }

    fun onCallAdded(call: Call, svc: InCallService) {
        service = svc
        _call.value?.unregisterCallback(callback)
        _call.value = call
        _state.value = call.state
        call.registerCallback(callback)
    }

    fun onCallRemoved(call: Call) {
        if (_call.value === call) {
            call.unregisterCallback(callback)
            _call.value = null
            _state.value = Call.STATE_DISCONNECTED
            _generation.value += 1
        }
    }

    fun onAudioStateChanged(audioState: android.telecom.CallAudioState) {
        _muted.value = audioState.isMuted
        _audioRoute.value = audioState.route
    }

    fun answer() = _call.value?.answer(VideoProfile.STATE_AUDIO_ONLY)

    fun reject(textMessage: String? = null) {
        val c = _call.value ?: return
        if (textMessage != null && c.details?.can(Call.Details.CAPABILITY_RESPOND_VIA_TEXT) == true) {
            c.reject(true, textMessage)
        } else {
            c.reject(false, null)
        }
    }

    fun disconnect() = _call.value?.disconnect()

    fun toggleHold() {
        val c = _call.value ?: return
        if (c.state == Call.STATE_HOLDING) c.unhold() else c.hold()
    }

    fun toggleMute() {
        service?.setMuted(!_muted.value)
    }

    fun toggleSpeaker() {
        val svc = service ?: return
        val next = if (_audioRoute.value == android.telecom.CallAudioState.ROUTE_SPEAKER)
            android.telecom.CallAudioState.ROUTE_EARPIECE else android.telecom.CallAudioState.ROUTE_SPEAKER
        svc.setAudioRoute(next)
    }

    fun playDtmf(digit: Char) = _call.value?.playDtmfTone(digit)
}
