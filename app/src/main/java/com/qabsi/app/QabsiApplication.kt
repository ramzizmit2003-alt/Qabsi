package com.qabsi.app

import android.app.Application
import com.qabsi.app.data.NoteRepository
import com.qabsi.app.data.QabsiDatabase

class QabsiApplication : Application() {
    val database: QabsiDatabase by lazy { QabsiDatabase.getInstance(this) }
    val repository: NoteRepository by lazy { NoteRepository(database.noteDao()) }
}
