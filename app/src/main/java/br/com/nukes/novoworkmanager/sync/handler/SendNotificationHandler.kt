package br.com.nukes.novoworkmanager.sync.handler

import br.com.nukes.novoworkmanager.sync.worker.StepResult
import org.koin.core.annotation.Single

@Single
class SendNotificationHandler: HandlerContract {
    override suspend fun execute(currentAttempt: Int): StepResult {
        return StepResult.Success
    }
}