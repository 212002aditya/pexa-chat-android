
package com.pexa.chat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private lateinit var mainLayout: LinearLayout
    private lateinit var usernameInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var actionButton: Button
    private lateinit var switchButton: TextView

    private var isRegister = false

    private val backgroundColor = Color.rgb(8, 13, 18)
    private val cardColor = Color.rgb(17, 25, 32)
    private val accentColor = Color.rgb(65, 190, 165)
    private val textColor = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor

        showLoginScreen()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun showLoginScreen() {

        mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val scrollView = ScrollView(this)
        scrollView.addView(mainLayout)

        val logo = TextView(this).apply {
            text = "P"
            textSize = 48f
            setTextColor(accentColor)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "Pexa Chat"
            textSize = 30f
            setTextColor(textColor)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Connect. Chat. Share."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        mainLayout.addView(logo)
        mainLayout.addView(title)
        mainLayout.addView(subtitle)

        addSpace(35)

        val heading = TextView(this).apply {
            text = if (isRegister) "Create Account" else "Welcome Back"
            textSize = 23f
            setTextColor(textColor)
            typeface = Typeface.DEFAULT_BOLD
        }

        mainLayout.addView(heading)
        addSpace(20)

        if (isRegister) {
            emailInput = createInput("Email address")
            mainLayout.addView(emailInput)
            addSpace(12)
        }

        usernameInput = createInput("Username")
        passwordInput = createInput("Password", true)

        mainLayout.addView(usernameInput)
        addSpace(12)
        mainLayout.addView(passwordInput)

        addSpace(22)

        actionButton = Button(this).apply {
            text = if (isRegister) "CREATE ACCOUNT" else "LOGIN"
            setTextColor(Color.BLACK)
            textSize = 15f
            setBackgroundColor(accentColor)
            isAllCaps = false
        }

        mainLayout.addView(
            actionButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )

        addSpace(18)

        switchButton = TextView(this).apply {
            text = if (isRegister)
                "Already have an account? Login"
            else
                "New to Pexa? Create account"

            textSize = 14f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }

        mainLayout.addView(switchButton)

        switchButton.setOnClickListener {
            isRegister = !isRegister
            showLoginScreen()
        }

        actionButton.setOnClickListener {
            val username = usernameInput.text.toString().trim()
            val password = passwordInput.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Username aur password bharo",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (isRegister && emailInput.text.toString().trim().isEmpty()) {
                Toast.makeText(
                    this,
                    "Email address bharo",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            Toast.makeText(
                this,
                "Login/Register UI ready. Server connection next step.",
                Toast.LENGTH_LONG
            ).show()
        }

        setContentView(scrollView)
    }

    private fun createInput(
        hintText: String,
        isPassword: Boolean = false
    ): EditText {

        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setTextColor(textColor)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(cardColor)

            if (isPassword) {
                inputType =
                    android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                inputType =
                    android.text.InputType.TYPE_CLASS_TEXT
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        }
    }

    private fun addSpace(height: Int) {
        mainLayout.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }
}
