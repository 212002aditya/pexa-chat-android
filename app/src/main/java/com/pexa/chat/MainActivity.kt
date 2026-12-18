
package com.pexa.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import android.graphics.drawable.GradientDrawable
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class MainActivity : Activity() {

    private val client = OkHttpClient()
    private val serverUrl = "http://127.0.0.1:8080"

    private val backgroundColor = Color.rgb(8, 13, 18)
    private val cardColor = Color.rgb(17, 25, 32)
    private val accentColor = Color.rgb(65, 190, 165)
    private val textColor = Color.WHITE

    private lateinit var root: LinearLayout
    private lateinit var usernameInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var statusText: TextView
    private lateinit var actionButton: Button
    private lateinit var switchButton: TextView
    private lateinit var titleText: TextView

    private var isRegister = false
    private var isLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor

        val savedToken = getSharedPreferences(
            "pexa_auth",
            MODE_PRIVATE
        ).getString("token", null)

        if (!savedToken.isNullOrEmpty()) {
            validateToken(savedToken)
        } else {
            showAuthScreen()
        }
    }

    private fun showAuthScreen() {

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val logo = TextView(this).apply {
            text = "P"
            textSize = 46f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        }

        titleText = TextView(this).apply {
            text = "Pexa Chat"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Private messaging. Your own server."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        usernameInput = createInput("Username")

        passwordInput = createInput(
            "Password (12-128 characters)"
        ).apply {
            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        statusText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }

        actionButton = Button(this).apply {
            text = "Login"
            setTextColor(Color.BLACK)
            setBackgroundColor(accentColor)
            isAllCaps = false
            setOnClickListener {
                submitAuth()
            }
        }

        switchButton = TextView(this).apply {
            text = "Create a new account"
            textSize = 14f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(12))
            setOnClickListener {
                isRegister = !isRegister
                updateAuthMode()
            }
        }

        root.addView(logo, matchWrap())
        root.addView(titleText, matchWrap())
        root.addView(subtitle, matchWrap())

        addSpace(root, 35)

        root.addView(usernameInput, matchWidth())
        addSpace(root, 12)
        root.addView(passwordInput, matchWidth())
        addSpace(root, 12)

        root.addView(statusText, matchWidth())
        root.addView(actionButton, matchWidth())
        root.addView(switchButton, matchWidth())

        setContentView(root)
        updateAuthMode()
    }

    private fun createInput(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = roundedBackground(cardColor, 14)
        }
    }

    private fun updateAuthMode() {
        titleText.text = if (isRegister) {
            "Create Account"
        } else {
            "Welcome Back"
        }

        actionButton.text = if (isRegister) {
            "Register"
        } else {
            "Login"
        }

        switchButton.text = if (isRegister) {
            "Already have an account? Login"
        } else {
            "Create a new account"
        }

        statusText.text = ""
        passwordInput.text.clear()
    }

    private fun submitAuth() {

        if (isLoading) return

        val username = usernameInput.text.toString().trim()
        val password = passwordInput.text.toString()

        if (!Regex("^[a-zA-Z0-9_]{3,20}$").matches(username)) {
            statusText.text =
                "Username must be 3-20 letters, numbers or underscores"
            return
        }

        if (password.length !in 12..128) {
            statusText.text =
                "Password must contain 12-128 characters"
            return
        }

        val endpoint = if (isRegister) {
            "/register"
        } else {
            "/login"
        }

        val json = JSONObject().apply {
            put("username", username)
            put("password", password)
        }

        val body = json.toString().toRequestBody(
            "application/json; charset=utf-8".toMediaType()
        )

        val request = Request.Builder()
            .url(serverUrl + endpoint)
            .post(body)
            .build()

        setLoading(true)

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    setLoading(false)
                    statusText.text =
                        "Server connection failed: ${e.message}"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseText = response.body?.string() ?: ""
                val code = response.code

                runOnUiThread {
                    setLoading(false)

                    val result = try {
                        JSONObject(responseText)
                    } catch (e: Exception) {
                        JSONObject()
                    }

                    if (isRegister && code == 201) {
                        statusText.text =
                            "Account created successfully. Please login."

                        isRegister = false
                        updateAuthMode()
                        usernameInput.setText(username)
                        statusText.text =
                            "Registration successful. Now login."
                    } else if (!isRegister && code == 200) {

                        val token = result.optString("token", "")
                        val userId = result.optInt("user_id", -1)

                        if (token.isNotEmpty()) {
                            getSharedPreferences(
                                "pexa_auth",
                                MODE_PRIVATE
                            ).edit()
                                .putString("token", token)
                                .putInt("user_id", userId)
                                .putString("username", username)
                                .apply()

                            showHomeScreen(username)
                        } else {
                            statusText.text =
                                "Login response did not contain a token."
                        }

                    } else {
                        statusText.text =
                            result.optString(
                                "error",
                                "Request failed. Code: $code"
                            )
                    }
                }

                response.close()
            }
        })
    }

    private fun validateToken(token: String) {

        val json = JSONObject().apply {
            put("token", token)
        }

        val body = json.toString().toRequestBody(
            "application/json; charset=utf-8".toMediaType()
        )

        val request = Request.Builder()
            .url("$serverUrl/validate")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    showAuthScreen()
                    statusText.text =
                        "Could not connect to server. Please login again."
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseText = response.body?.string() ?: ""
                val valid = response.code == 200

                runOnUiThread {
                    if (valid) {
                        val result = JSONObject(responseText)
                        val username = result.optString("username", "User")
                        showHomeScreen(username)
                    } else {
                        getSharedPreferences(
                            "pexa_auth",
                            MODE_PRIVATE
                        ).edit().clear().apply()

                        showAuthScreen()
                    }
                }

                response.close()
            }
        })
    }

    private fun showHomeScreen(username: String) {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val title = TextView(this).apply {
            text = "Pexa Chat"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            gravity = Gravity.CENTER
        }

        val welcome = TextView(this).apply {
            text = "Welcome, $username"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val info = TextView(this).apply {
            text = "You are logged in successfully."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val logout = Button(this).apply {
            text = "Logout"
            isAllCaps = false
            setOnClickListener {
                getSharedPreferences(
                    "pexa_auth",
                    MODE_PRIVATE
                ).edit().clear().apply()

                showAuthScreen()
            }
        }

        layout.addView(title, matchWrap())
        addSpace(layout, 20)
        layout.addView(welcome, matchWrap())
        addSpace(layout, 8)
        layout.addView(info, matchWrap())
        addSpace(layout, 30)
        layout.addView(logout, matchWidth())

        setContentView(layout)
    }

    private fun setLoading(loading: Boolean) {
        isLoading = loading
        actionButton.isEnabled = !loading
        actionButton.text = if (loading) {
            "Please wait..."
        } else if (isRegister) {
            "Register"
        } else {
            "Login"
        }
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun addSpace(layout: LinearLayout, height: Int) {
        layout.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }

    private fun matchWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(52)
        )
    }

    private fun matchWrap(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
