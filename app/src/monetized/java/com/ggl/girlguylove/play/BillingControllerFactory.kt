package com.ggl.girlguylove.play

import android.content.Context
import com.ggl.girlguylove.domain.AppBillingController

object BillingControllerFactory {
    fun create(context: Context): AppBillingController = PlayBillingManager(context)
}
