package com.example

import android.app.Application
import com.example.data.NostrRepository

class MariagramApp : Application() {
    lateinit var repository: NostrRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = NostrRepository(this)
        repository.start()
    }
}
