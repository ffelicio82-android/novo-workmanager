package br.com.nukes.novoworkmanager.sync.handler

import br.com.nukes.novoworkmanager.sync.worker.StepResult

fun interface HandlerContract {
    suspend fun execute(currentAttempt: Int): StepResult
}