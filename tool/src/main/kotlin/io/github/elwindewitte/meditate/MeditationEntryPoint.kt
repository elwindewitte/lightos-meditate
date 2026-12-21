package io.github.elwindewitte.meditate

import com.thelightphone.sdk.EntryPoint
import com.thelightphone.sdk.LightEntryPoint
import com.thelightphone.sdk.shared.LightServerData
import kotlinx.coroutines.flow.StateFlow

@EntryPoint
object MeditationEntryPoint : LightEntryPoint {
    // Nothing to bootstrap: the tool is fully local (no server, no push).
    override suspend fun onToolCreate(serverData: StateFlow<LightServerData?>) = Unit
}
