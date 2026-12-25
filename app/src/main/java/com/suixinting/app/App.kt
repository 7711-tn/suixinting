package com.suixinting.app

import android.app.Application
import java.io.File

/** 把未捕获的崩溃堆栈写到 App 外部文件目录，方便回传排查（crash.txt） */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val f = File(getExternalFilesDir(null), "crash.txt")
                f.writeText("time=${System.currentTimeMillis()}\nthread=${t.name}\n" + e.stackTraceToString())
            }
            prev?.uncaughtException(t, e)
        }
    }
}