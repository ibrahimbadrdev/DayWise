package com.example

import android.app.Application

class DayWiseApplication : Application() {
    val container: DayWiseAppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DayWiseAppContainer(this)
    }
}
