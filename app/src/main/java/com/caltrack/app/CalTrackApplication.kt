package com.caltrack.app

import android.app.Application
import com.caltrack.app.data.local.CalTrackDatabase
import com.caltrack.app.data.repository.CalTrackRepository

class CalTrackApplication : Application() {
    val database: CalTrackDatabase by lazy { CalTrackDatabase.create(this) }
    val repository: CalTrackRepository by lazy { CalTrackRepository(database) }
}
