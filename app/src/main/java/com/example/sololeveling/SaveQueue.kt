package com.example.sololeveling

import java.util.concurrent.ExecutorService

/** The single worker orders turn snapshots, checkpoints and imports across Activity recreation. */
internal class SaveQueue(private val worker:ExecutorService) {
    fun enqueue(action:()->Unit) = worker.execute(action)
    fun <T> serial(action:()->T):T = worker.submit<T> { action() }.get()
    fun drain() = serial { Unit }
}
