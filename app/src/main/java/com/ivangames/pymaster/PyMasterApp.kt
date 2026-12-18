package com.ivangames.pymaster

import android.app.Application

class PyMasterApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.notifier.createChannel()
    }
}
