
package com.pexa.chat

import android.app.Activity
import android.os.Bundle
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
    private val serverUrl = "http://127.0.0.1:8080"

    private var conversationId = 0
    private var username = "User"

    private lateinit var messagesContainer: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var messagesScrollView: ScrollView
    private lateinit var statusText: TextView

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
            finish()
            return
        }

        setContentView(R.layout.activity_chat)

        messagesContainer = findViewById(R.id.messagesContainer)
        messageInput = findViewById(R.id.edtMessage)
        messagesScrollView = findViewById(R.id.messagesScrollView)

        val userNameView = findViewById<TextView>(R.id.txtChatUserName)
        val avatarView = findViewById<TextView>(R.id.txtChatAvatar)
        val backButton = findViewById<View>(R.id.btnBack)
        val sendButton = findViewById<View>(R.id.btnSendMessage)
        statusText = findViewById(R.id.txtChatUserStatus)

        userNameView.text = username
        avatarView.text = username.firstOrNull()?.uppercase() ?: "P"
        statusText.text = "Conversation"

        backButton.setOnClickListener {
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

    private fun loadMessages() {
        val request = Request.Builder()
            .url("$serverUrl/conversations/$conversationId/messages")
            .addHeader("Authorization", "Bearer $token")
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
                    if (!successful) {
                        statusText.text = "Unable to load messages"
                        return@runOnUiThread
                    }

                    try {
                        val json = JSONObject(responseText)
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
            addMessageBubble("No messages yet. Say hello!", false)
            return
        }

        for (i in 0 until messages.length()) {
            val item = messages.optJSONObject(i) ?: continue
            val text = item.optString("message", item.optString("content", ""))
            if (text.isNotBlank()) {
                val senderId = item.optInt("sender_id", -1)
                val myId = preferences.getInt("user_id", -2)
                addMessageBubble(text, senderId == myId)
            }
        }

        messagesScrollView.post {
            messagesScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun addMessageBubble(text: String, mine: Boolean) {
        val bubble = TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(16, 12, 16, 12)
            setBackgroundColor(
                if (mine) android.graphics.Color.rgb(35, 125, 110)
                else android.graphics.Color.rgb(35, 45, 55)
            )
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (mine) android.view.Gravity.END else android.view.Gravity.START
            setPadding(4, 5, 4, 5)
            addView(
                bubble,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    0.85f
                )
            )
        }

        messagesContainer.addView(row)
    }

    private fun sendMessage() {
        val message = messageInput.text.toString().trim()

        if (message.isBlank()) return

        val json = JSONObject().apply {
            put("message", message)
        }

        val body = json.toString().toRequestBody(
            "application/json; charset=utf-8".toMediaType()
        )

        val request = Request.Builder()
            .url("$serverUrl/conversations/$conversationId/messages")
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()

        messageInput.isEnabled = false

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    messageInput.isEnabled = true
                    Toast.makeText(
                        this@ChatActivity,
                        "Message sending failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val successful = response.isSuccessful
                response.close()

                runOnUiThread {
                    messageInput.isEnabled = true

                    if (successful) {
                        messageInput.text.clear()
                        loadMessages()
                    } else {
                        Toast.makeText(
                            this@ChatActivity,
                            "Server rejected message",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }
}
