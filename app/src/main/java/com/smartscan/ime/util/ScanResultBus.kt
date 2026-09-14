package com.smartscan.ime.util

import com.smartscan.ime.scanner.ScanResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object ScanResultBus {
    private val pendingResults = ArrayDeque<ScanResult>()
    private val mutableSignals = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 32
    )

    val signals: SharedFlow<Unit> = mutableSignals.asSharedFlow()

    fun publish(result: ScanResult) {
        enqueue(result)
        notifyPending()
    }

    @Synchronized
    fun enqueue(result: ScanResult) {
        pendingResults.addLast(result)
    }

    @Synchronized
    fun peek(): ScanResult? {
        return pendingResults.firstOrNull()
    }

    @Synchronized
    fun removeHead() {
        if (pendingResults.isNotEmpty()) {
            pendingResults.removeFirst()
        }
    }

    @Synchronized
    fun hasPending(): Boolean {
        return pendingResults.isNotEmpty()
    }

    fun notifyPending() {
        mutableSignals.tryEmit(Unit)
    }
}
