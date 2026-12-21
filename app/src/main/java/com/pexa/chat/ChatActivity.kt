
package com.pexa.chat

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class ChatActivity : Activity() {

    private val client = OkHttpClient()
    private val serverUrl = "http://127.0.0.1:8083"

    private var conversationId = 0
    private var username = "User"

    private lateinit var messagesContainer: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var messagesScrollView: ScrollView
    private lateinit var statusText: TextView
    private lateinit var sendButton: View

    private val preferences by lazy {
        getSharedPreferences("pexa_auth", MODE_PRIVATE)
    }

    private val token: String
        get() = preferences.getString("token", "") ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        conversationId = intent.getIntExtra("conversation_id", 0)
        username = intent.getStringExtra("username") ?: "User"

        if (conversationId <= 0 || token.isBlank()) {
            Toast.makeText(this, "Invalid chat session", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_chat)

        messagesContainer = findViewById(R.id.messagesContainer)
        messageInput = findViewById(R.id.edtMessage)
        messagesScrollView = findViewById(R.id.messagesScrollView)
        statusText = findViewById(R.id.txtChatUserStatus)
        sendButton = findViewById(R.id.btnSendMessage)

        findViewById<TextView>(R.id.txtChatUserName).text = username

        findViewById<TextView>(R.id.txtChatAvatar).text =
            username.firstOrNull()?.uppercase() ?: "P"

        findViewById<View>(R.id.btnBack).setOnClickListener {
            finish()
        }

        sendButton.setOnClickListener {
            sendMessage()
        }

        findViewById<View>(R.id.btnChatMore).setOnClickListener {
            Toast.makeText(this, "More options coming soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btnAttachment).setOnClickListener {
            Toast.makeText(this, "Attachments coming soon", Toast.LENGTH_SHORT).show()
        }

        loadMessages()
    }

    private fun authRequest(url: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
    }

    private fun loadMessages() {

        statusText.text = "Loading messages..."

        val url = "$serverUrl/messages?conversation_id=$conversationId"

        val request = authRequest(url)
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    statusText.text = "Connection failed"
                }
            }

            override fun onResponse(call: Call, response: Response) {

                val responseText = response.body?.string().orEmpty()
                val successful = response.isSuccessful
                response.close()

                runOnUiThread {

                    if (isFinishing || isDestroyed) return@runOnUiThread

                    if (!successful) {
                        statusText.text = "Unable to load messages"
                        return@runOnUiThread
                    }

                    try {
                        val json = JSONObject(responseText)

                        if (!json.optBoolean("success", false)) {
                            statusText.text = "Unable to load messages"
                            return@runOnUiThread
                        }

                        val messages = json.optJSONArray("messages") ?: JSONArray()

                        displayMessages(messages)
                        statusText.text = "Conversation"

                    } catch (e: Exception) {
                        statusText.text = "Invalid server response"
                    }
                }
            }
        })
    }

    private fun displayMessages(messages: JSONArray) {

        messagesContainer.removeAllViews()

        if (messages.length() == 0) {
            val emptyView = TextView(this).apply {
                text = "No messages yet. Say hello!"
                textSize = 14f
                setTextColor(android.graphics.Color.GRAY)
                gravity = Gravity.CENTER
                setPadding(16, 24, 16, 24)
            }

            messagesContainer.addView(
                emptyView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            return
        }

        val myId = preferences.getInt("user_id", -1)

        for (i in 0 until messages.length()) {

            val item = messages.optJSONObject(i) ?: continue

            val text = item.optString("content", "")
            val senderId = item.optInt("sender_id", -2)
            val createdAt = item.optString("created_at", "")

            if (text.isBlank()) continue

            addMessageBubble(
                text = text,
                mine = senderId == myId,
                createdAt = createdAt
            )
        }

        messagesScrollView.post {
            messagesScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun addMessageBubble(
        text: String,
        mine: Boolean,
        createdAt: String
    ) {

        val layoutId = if (mine) {
            R.layout.item_message_sent
        } else {
            R.layout.item_message_received
        }

        val bubbleView = LayoutInflater.from(this)
            .inflate(layoutId, messagesContainer, false)

        bubbleView.findViewById<TextView>(R.id.txtMessageText).text = text

        val timeView = bubbleView.findViewById<TextView>(R.id.txtMessageTime)

        timeView.text = formatMessageTime(createdAt)

        if (mine) {
            bubbleView.findViewById<TextView>(R.id.txtMessageStatus).text = "✓"
        }

        messagesContainer.addView(bubbleView)
    }

    private fun formatMessageTime(value: String): String {

        return try {
            if (value.length >= 16) {
                value.substring(11, 16)
            } else {
                ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun sendMessage() {

        val message = messageInput.text.toString().trim()

        if (message.isBlank()) return

        if (message.length > 4000) {
            Toast.makeText(
                this,
                "Message is too long",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val json = JSONObject().apply {
            put("conversation_id", conversationId)
            put("content", message)
        }

        val body = json.toString().toRequestBody(
            "application/json; charset=utf-8".toMediaType()
        )

        val request = authRequest("$serverUrl/messages")
            .post(body)
            .build()

        sendButton.isEnabled = false
        messageInput.isEnabled = false

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {

                runOnUiThread {
                    sendButton.isEnabled = true
                    messageInput.isEnabled = true

                    Toast.makeText(
                        this@ChatActivity,
                        "Connection failed. Message not sent.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {

                val responseText = response.body?.string().orEmpty()
                val successful = response.isSuccessful
                response.close()

                runOnUiThread {

                    sendButton.isEnabled = true
                    messageInput.isEnabled = true

                    if (isFinishing || isDestroyed) return@runOnUiThread

                    if (successful) {

                        messageInput.text.clear()
                        loadMessages()

                    } else {

                        val error = try {
                            JSONObject(responseText).optString(
                                "error",
                                "Server rejected message"
                            )
                        } catch (e: Exception) {
                            "Server rejected message"
                        }

                        Toast.makeText(
                            this@ChatActivity,
                            error,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }
}
