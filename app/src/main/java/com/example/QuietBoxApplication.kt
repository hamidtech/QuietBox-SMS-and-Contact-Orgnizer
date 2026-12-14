package com.example

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.data.privacy.AppLock

class QuietBoxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = AppLock.foreground(this@QuietBoxApplication)
            override fun onStop(owner: LifecycleOwner) = AppLock.background(this@QuietBoxApplication)
        })
    }
}
