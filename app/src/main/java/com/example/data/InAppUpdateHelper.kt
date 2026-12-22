package com.example.data

import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Google Play In-App Updates helper.
 * Automatically prompts or downloads official updates when published via Google Play Store.
 * Safely no-ops on local/preview installs outside Play Store.
 */
class InAppUpdateHelper(
    private val activity: Activity,
    private val updateLauncher: ActivityResultLauncher<IntentSenderRequest>,
    private val onFlexibleUpdateReady: () -> Unit
) {
    private val appUpdateManager: AppUpdateManager? by lazy {
        runCatching { AppUpdateManagerFactory.create(activity) }.getOrNull()
    }

    private val installStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            onFlexibleUpdateReady()
        }
    }

    fun registerListener() {
        try {
            appUpdateManager?.registerListener(installStateListener)
        } catch (_: Throwable) {
            // Safe ignore on environments without Play Store
        }
    }

    fun unregisterListener() {
        try {
            appUpdateManager?.unregisterListener(installStateListener)
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    fun checkForUpdate() {
        try {
            appUpdateManager?.appUpdateInfo?.addOnSuccessListener { info ->
                handleUpdateInfo(info)
            }?.addOnFailureListener {
                // App not installed from Play Store (preview/local APK) — ignore silently
            }
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    fun completeFlexibleUpdate() {
        try {
            appUpdateManager?.completeUpdate()
        } catch (_: Throwable) {
            // Safe ignore
        }
    }

    private fun handleUpdateInfo(info: AppUpdateInfo) {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            onFlexibleUpdateReady()
            return
        }
        val availability = info.updateAvailability()
        if (availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
            startUpdate(info, AppUpdateType.IMMEDIATE)
            return
        }
        if (availability == UpdateAvailability.UPDATE_AVAILABLE) {
            val priority = info.updatePriority()
            val stalenessDays = info.clientVersionStalenessDays() ?: 0
            when {
                (priority >= 4 || stalenessDays >= 7) && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> {
                    startUpdate(info, AppUpdateType.IMMEDIATE)
                }
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                    startUpdate(info, AppUpdateType.FLEXIBLE)
                }
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> {
                    startUpdate(info, AppUpdateType.IMMEDIATE)
                }
            }
        }
    }

    private fun startUpdate(info: AppUpdateInfo, updateType: Int) {
        try {
            appUpdateManager?.startUpdateFlowForResult(
                info,
                updateLauncher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
        } catch (_: Throwable) {
            // Safe ignore
        }
    }
}
