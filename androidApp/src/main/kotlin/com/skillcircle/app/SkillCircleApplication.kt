package com.skillcircle.app

import android.app.Application
import com.skillcircle.platform.AndroidContextHolder

class SkillCircleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.init(this)
    }
}
