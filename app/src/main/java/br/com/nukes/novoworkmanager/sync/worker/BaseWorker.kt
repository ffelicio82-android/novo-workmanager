package br.com.nukes.novoworkmanager.sync.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.nukes.novoworkmanager.sync.worker.WorkerKeys.KEY_ATTEMPT
import br.com.nukes.novoworkmanager.sync.worker.WorkerKeys.KEY_STEP

abstract class BaseWorker<S: Enum<S>>(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    abstract fun initialStep(): S
    abstract fun parseStep(name: String): S
    abstract suspend fun nextStep(currentStep: S): S?
    abstract suspend fun onStep(step: S, attempt: Int): StepResult
    abstract fun enqueueSelf(step: S, attempt: Int, syncIntervalMs: Long)

    override suspend fun doWork(): Result {
        val step = getCurrentStep()

        val attempt = inputData.getInt(KEY_ATTEMPT, 0)

        val result = onStep(step, attempt)

        return handleResult(step, attempt, result)
    }

    private fun getCurrentStep(): S {
        val stepName = inputData.getString(KEY_STEP)
        return if (stepName == null) initialStep() else parseStep(stepName)
    }

    private suspend fun handleResult(step: S, attempt: Int, result: StepResult): Result {
        return when (result) {
            is StepResult.Success -> {
                val next = nextStep(step)
                if (next != null) {
                    enqueueSelf(next, 0, 0)
                }
                Result.success()
            }

            is StepResult.Retry -> {
                enqueueSelf(step, attempt.plus(1), result.syncIntervalMs)
                Result.success()
            }

            is StepResult.Defer -> {
                // ✅ reagenda o mesmo step SEM incrementar attempt
                enqueueSelf(step, attempt, result.syncIntervalMs)
                Result.success()
            }

            is StepResult.Failure -> {
                Result.failure()
            }
        }
    }
}