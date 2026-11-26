package com.samyukthayoga.studio

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.repository.StudioRepository

class SamyukthaYogaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AuthSessionManager.restorePersistedSession(this)
    }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    }

    val leadsFirestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(getString(R.string.leads_firestore_database_id))
    }

    val repository: StudioRepository by lazy {
        StudioRepository(
            context = this,
            db = firestore,
            leadsDb = leadsFirestore
        )
    }
}
