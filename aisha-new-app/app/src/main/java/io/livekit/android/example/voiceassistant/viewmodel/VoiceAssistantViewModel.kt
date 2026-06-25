package io.livekit.android.example.voiceassistant.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import io.livekit.android.LiveKit
import io.livekit.android.example.voiceassistant.agentName
import io.livekit.android.example.voiceassistant.hardcodedToken
import io.livekit.android.example.voiceassistant.adminToken
import io.livekit.android.example.voiceassistant.hardcodedUrl
import io.livekit.android.example.voiceassistant.sandboxID
import io.livekit.android.example.voiceassistant.screen.VoiceAssistantRoute
import io.livekit.android.token.TokenSource
import io.livekit.android.token.cached
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class VoiceAssistantViewModel(application: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(application) {

    val room = LiveKit.create(application)
    val tokenSource: TokenSource
    private val httpClient = OkHttpClient()
    private val roomName = "aisha-room"

    init {
        val (sandboxId, url, token) = savedStateHandle.toRoute<VoiceAssistantRoute>()

        tokenSource = if (sandboxId.isNotEmpty()) {
            TokenSource.fromSandboxTokenServer(sandboxId = sandboxId).cached()
        } else {
            TokenSource.fromLiteral(url, token).cached()
        }

        dispatchAgent()
    }

    private fun dispatchAgent() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val baseUrl = hardcodedUrl.trimEnd('/')
                val json = JSONObject().apply {
                    put("agent_name", agentName)
                    put("room_name", roomName)
                }.toString()

                val request = Request.Builder()
                    .url("$baseUrl/twirp/livekit.AgentDispatchService/CreateDispatch")
                    .addHeader("Authorization", "Bearer $adminToken")
                    .addHeader("Content-Type", "application/json")
                    .post(json.toRequestBody("application/json".toMediaType()))
                    .build()

                val response = httpClient.newCall(request).execute()
                val body = response.body?.string()
                Log.d("AIsha", "Dispatch response: ${response.code} - $body")
                response.close()
            } catch (e: Exception) {
                Log.e("AIsha", "Dispatch failed: ${e.message}", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        room.disconnect()
        room.release()
    }
}