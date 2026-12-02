package com.hydrotrack.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.hydrotrack.app.HydroTrackApp

class AddWaterActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val volumeMl = parameters[HydroWidgetKeys.PARAM_VOLUME_ML] ?: return
        val repository = (context.applicationContext as HydroTrackApp).container.repository
        repository.logQuickWaterIntake(volumeMl = volumeMl)
    }
}
