package com.smartscan.ime

import android.content.Context

val Context.appContainer: AppContainer
    get() = (applicationContext as SmartScanApplication).container
