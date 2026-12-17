package com.hdg.clock.extensions

import com.hdg.clock.helpers.STOPWATCH_LIVE_LAP_ID
import com.hdg.clock.models.Lap

fun Lap.isLive() = id == STOPWATCH_LIVE_LAP_ID
