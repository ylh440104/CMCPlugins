package com.cmc.launcher.game.plugin.host

import android.content.Context
import android.view.View

interface CmcPlugin {
    fun createView(context: Context): View
}