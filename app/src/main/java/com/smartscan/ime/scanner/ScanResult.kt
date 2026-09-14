package com.smartscan.ime.scanner

data class ScanResult(
    val text: String,
    val format: String,
    val timestamp: Long = System.currentTimeMillis()
)
