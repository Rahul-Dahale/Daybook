package com.rahuldahale.daybook

import android.app.Application

class DaybookApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Notifier.rescheduleAll(this)
    }
}
