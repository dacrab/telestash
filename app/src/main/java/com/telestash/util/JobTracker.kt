package com.telestash.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Tracks fire-and-forget jobs so an owner shutdown can cancel and await them. */
internal class JobTracker {
    private val jobs = mutableSetOf<Job>()

    fun launchIo(
        scope: CoroutineScope,
        block: suspend CoroutineScope.() -> Unit,
    ): Job {
        val job = scope.launch(Dispatchers.IO) { block() }
        synchronized(jobs) { jobs.add(job) }
        job.invokeOnCompletion { synchronized(jobs) { jobs.remove(job) } }
        return job
    }

    fun cancelAll() {
        synchronized(jobs) { jobs.toList().also { jobs.clear() } }.forEach { it.cancel() }
    }

    suspend fun cancelAndJoin() {
        val current = synchronized(jobs) { jobs.toList().also { jobs.clear() } }
        current.forEach { it.cancel() }
        current.forEach { it.join() }
    }
}
