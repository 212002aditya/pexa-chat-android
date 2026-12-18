package com.pexa.chat

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import com.google.android.material.tabs.TabLayout
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException

class ChatListActivity : Activity() {

    private lateinit var chatsContainer: LinearLayout
    private lateinit var emptyMessage: TextView

    private val client = OkHttpClient()

    // Temporary local server address
    private val serverUrl = "http://127.0.0.1:8083"

    private val preferences by lazy {
        getSharedPreferences("pexa_auth", MODE_PRIVATE)
    }

    private val token: String
        get() = preferences.getString("token", "") ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = android.graphics.Color.rgb(8, 13, 18)
        window.navigationBarColor = android.graphics.Color.rgb(8, 13, 18)

        setContentView(R.layout.activity_chat_list)

        chatsContainer = findViewById(R.id.chatsContainer)

        if (token.isBlank()) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setupButtons()
        setupTabs()
        loadConversations()
    }

    private fun setupButtons() {

        findViewById<View>(R.id.btnNewChat).setOnClickListener {
            showNewChatDialog()
        }

        findViewById<View>(R.id.btnSearch).setOnClickListener {
            showSearchDialog()
        }

        findViewById<View>(R.id.btnProfile).setOnClickListener {
            val username = preferences.getString("username", "User")
            AlertDialog.Builder(this)
                .setTitle("Pexa Profile")
                .setMessage("Username: $username")
                .setPositiveButton("OK", null)
                .setNegativeButton("Logout") { _, _ ->
                    preferences.edit().clear().apply()
                    finish()
                }
                .show()
        }
    }

    private fun setupTabs() {
        val tabs = findViewById<TabLayout>(R.id.mainTabs)

        tabs.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {

                override fun onTabSelected(tab: TabLayout.Tab) {
                    when (tab.position) {
                        0 -> loadConversations()
                        1 -> Toast.makeText(
                            this@ChatListActivity,
                            "Status feature coming next",
                            Toast.LENGTH_SHORT
                        ).show()

                        2 -> Toast.makeText(
                            this@ChatListActivity,
                            "Calls feature coming next",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onTabUnselected(tab: TabLayout.Tab) {}

                override fun onTabReselected(tab: TabLayout.Tab) {}
            }
        )
    }

    private fun loadConversations() {

        val request = Request.Builder()
            .url("$serverUrl/conversations")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(
                        this@ChatListActivity,
                        "Connection failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {

                val responseText = response.body?.string().orEmpty()

                runOnUiThread {

                    if (!response.isSuccessful) {
                        Toast.makeText(
                            this@ChatListActivity,
                            "Server error: ${response.code}",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@runOnUiThread
                    }

                    try {
                        val json = JSONObject(responseText)
                        val conversations =
                            json.optJSONArray("conversations") ?: JSONArray()

                        displayConversations(conversations)

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ChatListActivity,
                            "Invalid server response",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }

    private fun displayConversations(conversations: JSONArray) {

        chatsContainer.removeAllViews()

        if (conversations.length() == 0) {
            val empty = TextView(this).apply {
                text = "No chats yet.\nTap + to start a conversation."
                textSize = 15f
                gravity = android.view.Gravity.CENTER
                setTextColor(
                    android.graphics.Color.LTGRAY
                )
                setPadding(24, 100, 24, 24)
            }

            chatsContainer.addView(empty)
            return
        }

        for (i in 0 until conversations.length()) {

            val item = conversations.getJSONObject(i)

            val conversationId =
                item.optInt("conversation_id", 0)

            val username =
                item.optString("username", "Unknown User")

            val view = LayoutInflater.from(this)
                .inflate(R.layout.item_chat, chatsContainer, false)

            val avatar = view.findViewById<TextView>(R.id.txtAvatar)
            val name = view.findViewById<TextView>(R.id.txtChatName)
            val lastMessage =
                view.findViewById<TextView>(R.id.txtLastMessage)

            val time = view.findViewById<TextView>(R.id.txtChatTime)
            val unread =
                view.findViewById<TextView>(R.id.txtUnreadCount)

            avatar.text = username.firstOrNull()?.uppercase() ?: "P"
            name.text = username

            lastMessage.text = "Tap to open conversation"
            time.text = ""
            unread.visibility = View.GONE

            view.setOnClickListener {
                openConversation(conversationId, username)
            }

            chatsContainer.addView(view)
        }
    }

    private fun showNewChatDialog() {

        val input = EditText(this).apply {
            hint = "Enter username"
            setSingleLine(true)
            setPadding(32, 24, 32, 24)
        }

        AlertDialog.Builder(this)
            .setTitle("Start New Chat")
            .setMessage("Enter the username of the person")
            .setView(input)
            .setPositiveButton("Start Chat") { _, _ ->

                val username = input.text.toString().trim()

                if (username.isBlank()) {
                    Toast.makeText(
                        this,
                        "Username required",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    createConversation(username)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createConversation(username: String) {

        val json = JSONObject().apply {
            put("username", username)
        }

        val body = json.toString()
            .toRequestBody(
                "application/json; charset=utf-8".toMediaType()
            )

        val request = Request.Builder()
            .url("$serverUrl/conversations")
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(
                        this@ChatListActivity,
                        "Connection failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {

                val responseText = response.body?.string().orEmpty()

                runOnUiThread {

                    try {
                        val result = JSONObject(responseText)

                        if (response.isSuccessful &&
                            result.optBoolean("success")
                        ) {

                            val conversationId =
                                result.optInt("conversation_id")

                            val actualUsername =
                                result.optString("username", username)

                            openConversation(
                                conversationId,
                                actualUsername
                            )

                        } else {
                            Toast.makeText(
                                this@ChatListActivity,
                                result.optString(
                                    "error",
                                    "Could not create conversation"
                                ),
                                Toast.LENGTH_LONG
                            ).show()
                        }

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ChatListActivity,
                            "Invalid server response",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }

    private fun openConversation(
        conversationId: Int,
        username: String
    ) {

        if (conversationId <= 0) return

        val intent = Intent().apply {
            setClassName(
                this@ChatListActivity,
                "$packageName.ChatActivity"
            )

            putExtra("conversation_id", conversationId)
            putExtra("username", username)
        }

        startActivity(intent)
    }

    private fun showSearchDialog() {

        val input = EditText(this).apply {
            hint = "Search username"
            setSingleLine(true)
        }

        AlertDialog.Builder(this)
            .setTitle("Search Chats")
            .setView(input)
            .setPositiveButton("Search") { _, _ ->

                val query = input.text.toString().trim()

                for (i in 0 until chatsContainer.childCount) {

                    val row = chatsContainer.getChildAt(i)

                    val name = row.findViewById<TextView>(
                        R.id.txtChatName
                    )?.text?.toString() ?: ""

                    row.visibility =
                        if (name.contains(query, true))
                            View.VISIBLE
                        else
                            View.GONE
                }
            }
            .setNegativeButton("Cancel") { _, _ ->
                loadConversations()
            }
            .show()
    }
}
