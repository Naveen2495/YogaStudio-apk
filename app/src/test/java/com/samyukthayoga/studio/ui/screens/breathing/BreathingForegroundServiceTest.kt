package com.samyukthayoga.studio.ui.screens.breathing

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BreathingForegroundServiceTest {

    private val context: Application
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        BreathingSessionManager.getInstance(context).stopFromNotification()
    }

    @Test
    fun startingSession_startsForegroundService_andPersistsOnBackgroundPreviewPause() {
        val viewModel = BreathingViewModel(context)
        val exerciseId = BreathingCatalog.EXERCISES.first().id

        viewModel.togglePlay(exerciseId)
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)

        val startedIntent = shadowOf(context).nextStartedService
        assertThat(startedIntent).isNotNull()
        assertThat(startedIntent.component?.className)
            .isEqualTo(BreathingForegroundService::class.java.name)
        assertThat(startedIntent.action)
            .isEqualTo(BreathingForegroundService.ACTION_START_OR_UPDATE)
        assertThat(startedIntent.getBooleanExtra(BreathingForegroundService.EXTRA_IS_PAUSED, true))
            .isFalse()

        // Simulates ON_STOP / screen-off / navigation away: active session must persist
        viewModel.pauseAmbiencePreviewOnly()
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)
    }

    @Test
    fun foregroundService_handlesStartPauseResumeAndStopNotificationActions() {
        val viewModel = BreathingViewModel(context)
        val exerciseId = BreathingCatalog.EXERCISES.first().id
        viewModel.togglePlay(exerciseId)

        val serviceController = Robolectric.buildService(
            BreathingForegroundService::class.java,
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_START_OR_UPDATE)
                putExtra(BreathingForegroundService.EXTRA_EXERCISE_NAME, "5-5 Breathing")
                putExtra(BreathingForegroundService.EXTRA_STATUS_TEXT, "Inhale • 05:00 left")
                putExtra(BreathingForegroundService.EXTRA_IS_PAUSED, false)
            }
        )
        val service = serviceController.create().startCommand(0, 1).get()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = notificationManager.getNotificationChannel(BreathingForegroundService.CHANNEL_ID)
        assertThat(channel).isNotNull()
        assertThat(shadowOf(service).isForegroundStopped).isFalse()

        // Pause via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_PAUSE)
            },
            0,
            2
        )
        assertThat(viewModel.uiState.value.activeRunningId).isNull()

        // Resume via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_RESUME)
            },
            0,
            3
        )
        assertThat(viewModel.uiState.value.activeRunningId).isEqualTo(exerciseId)

        // Stop via notification action
        service.onStartCommand(
            Intent(context, BreathingForegroundService::class.java).apply {
                setAction(BreathingForegroundService.ACTION_STOP)
            },
            0,
            4
        )
        assertThat(viewModel.uiState.value.activeRunningId).isNull()
        assertThat(shadowOf(service).isForegroundStopped).isTrue()
        assertThat(shadowOf(service).isStoppedBySelf).isTrue()
    }
}
