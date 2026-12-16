package com.example.callfilter

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Android calls [onScreenCall] for every incoming call while this app holds the
 * call screening role (set from the app's main screen).
 */
class FilterCallService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        // Only incoming calls are screened; outgoing calls never reach this method.
        val incoming = callDetails.handle?.schemeSpecificPart
        val blocked = BlockList.isBlocked(this, incoming)

        val response = CallScreeningService.CallResponse.Builder()
            .setDisallowCall(blocked)   // true: do not let the call ring
            .setRejectCall(blocked)     // true: reject it rather than send it to voicemail
            .setSkipCallLog(false)      // keep blocked calls in the call log
            .setSkipNotification(blocked)
            .build()

        respondToCall(callDetails, response)
    }
}
