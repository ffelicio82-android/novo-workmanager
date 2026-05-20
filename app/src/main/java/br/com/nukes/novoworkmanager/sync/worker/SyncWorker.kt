package br.com.nukes.novoworkmanager.sync.worker

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy.REPLACE
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import br.com.nukes.novoworkmanager.sync.handler.InstallAppHandler
import br.com.nukes.novoworkmanager.sync.handler.DownloadAppHandler
import br.com.nukes.novoworkmanager.sync.handler.DownloadBuildHandler
import br.com.nukes.novoworkmanager.sync.policy.SyncPolicyProvider
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Success
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.DONE
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.INITIAL
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.SEND_REQUEST
import br.com.nukes.novoworkmanager.sync.worker.WorkerKeys.KEY_ATTEMPT
import br.com.nukes.novoworkmanager.sync.worker.WorkerKeys.KEY_STEP
import org.koin.android.annotation.KoinWorker
import java.util.concurrent.TimeUnit
import br.com.nukes.novoworkmanager.sync.handler.InitialStepHandler
import br.com.nukes.novoworkmanager.sync.handler.InstallBuildHandler
import br.com.nukes.novoworkmanager.sync.handler.SendNotificationHandler
import br.com.nukes.novoworkmanager.sync.handler.SendRequestDataHandler
import br.com.nukes.novoworkmanager.sync.handler.UninstallAppHandler
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.CHECK_BUILD
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.DOWNLOAD_APP
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.DOWNLOAD_BUILD
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.INSTALL_APP
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.INSTALL_BUILD
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.PREPARE_NEXT_APP
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.SEND_NOTIFICATION
import br.com.nukes.novoworkmanager.sync.worker.SyncStep.UNINSTALL_APP
import kotlin.time.Duration.Companion.seconds

@KoinWorker
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val appRepository: AppRepository,
    private val syncPolicyProvider: SyncPolicyProvider,
    private val initialStepHandler: InitialStepHandler,
    private val sendRequestDataHandler: SendRequestDataHandler,
    private val downloadAppHandler: DownloadAppHandler,
    private val installAppHandler: InstallAppHandler,
    private val uninstallAppHandler: UninstallAppHandler,
    private val downloadBuildHandler: DownloadBuildHandler,
    private val installBuildHandler: InstallBuildHandler,
    private val sendNotificationHandler: SendNotificationHandler
): BaseWorker<SyncStep>(appContext, params) {
    override fun initialStep(): SyncStep = INITIAL

    override fun parseStep(name: String): SyncStep = SyncStep.valueOf(name)

    override suspend fun nextStep(currentStep: SyncStep): SyncStep? {
        Log.d("SyncWorker", "currentStep: $currentStep")

        return when (currentStep) {
            INITIAL -> SEND_REQUEST
            SEND_REQUEST -> PREPARE_NEXT_APP
            PREPARE_NEXT_APP -> prepareNextApp()
            DOWNLOAD_APP -> INSTALL_APP
            INSTALL_APP -> PREPARE_NEXT_APP
            UNINSTALL_APP -> PREPARE_NEXT_APP
            CHECK_BUILD -> checkBuild()
            DOWNLOAD_BUILD -> INSTALL_BUILD
            INSTALL_BUILD -> SEND_NOTIFICATION
            SEND_NOTIFICATION -> DONE
            DONE -> null
        }
    }

    override suspend fun onStep(step: SyncStep, attempt: Int): StepResult {
        return when (step) {
            INITIAL           -> initialStepHandler.execute(attempt)
            SEND_REQUEST      -> sendRequestDataHandler.execute(attempt)
            PREPARE_NEXT_APP  -> Success
            DOWNLOAD_APP      -> downloadAppHandler.execute(attempt)
            INSTALL_APP       -> installAppHandler.execute(attempt)
            UNINSTALL_APP     -> uninstallAppHandler.execute(attempt)
            CHECK_BUILD       -> Success
            DOWNLOAD_BUILD    -> downloadBuildHandler.execute(attempt)
            INSTALL_BUILD     -> installBuildHandler.execute(attempt)
            SEND_NOTIFICATION -> sendNotificationHandler.execute(attempt)
            DONE -> {
                val policy = syncPolicyProvider.getPolicy()
                enqueueSelf(INITIAL, 0, policy.syncFrequency)
                Success
            }
        }
    }

    override fun enqueueSelf(step: SyncStep, attempt: Int, syncIntervalMs: Long) {
        start(applicationContext, step, attempt, syncIntervalMs)
    }

    private suspend fun prepareNextApp() : SyncStep? {
        return when (val currentApp = appRepository.getCurrentApp()) {
            is DomainResult.Success<App?> -> {
                val app = currentApp.data ?: return CHECK_BUILD

                when {
                    app.action.uppercase() == "I" -> DOWNLOAD_APP
                    else -> UNINSTALL_APP // ver se eu crio um específico para desinstalação
                }
            }
            is DomainResult.Failure -> {
                // aqui tem que pensar no que vou fazer
                null
            }
        }
    }

    private suspend fun checkBuild() : SyncStep? {
        return when (val hasBuild = appRepository.getBuild()) {
            is DomainResult.Success<App?> -> {
                if (hasBuild.data != null) DOWNLOAD_BUILD else SEND_NOTIFICATION
            }
            is DomainResult.Failure -> {
                // aqui tem que pensar no que vou fazer
                null
            }
        }
    }

    companion object {
        const val WORK_NAME = "SyncWorker"

        fun start(
            context: Context,
            step: SyncStep = INITIAL,
            attempt: Int = 0,
            syncIntervalMs: Long = 5.seconds.inWholeMilliseconds
        ) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setInitialDelay(syncIntervalMs, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_STEP to step.name,
                        KEY_ATTEMPT to attempt
                    )
                )
                .build()

            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    REPLACE,
                    request
                )
        }
    }
}