package com.hydrotrack.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.hydrotrack.app.HydroTrackApp

class LogPresetActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val presetId = parameters[HydroWidgetKeys.PARAM_PRESET_ID] ?: return
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        repository.logPresetById(presetId = presetId)
    }
}
