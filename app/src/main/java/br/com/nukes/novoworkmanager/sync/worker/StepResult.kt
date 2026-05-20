package br.com.nukes.novoworkmanager.sync.worker

sealed interface StepResult {
    data object Success : StepResult
    data class Retry(val syncIntervalMs: Long) : StepResult
    data class Defer(val syncIntervalMs: Long) : StepResult // ✅ novo
    data class Failure(val reason: String) : StepResult
}