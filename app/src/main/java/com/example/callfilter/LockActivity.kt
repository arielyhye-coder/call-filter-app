package com.example.callfilter

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Entry gate. Shown before the main screen: the first person sets the code,
 * everyone after must enter it. Wrong codes lock the app for a few minutes.
 */
class LockActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var codeInput: EditText
    private lateinit var submit: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
        }

        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
        }
        codeInput = EditText(this).apply {
            hint = "קוד (ספרות בלבד, לפחות 4)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        submit = Button(this)

        root.addView(status)
        root.addView(
            codeInput,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        root.addView(submit)
        setContentView(root)

        submit.setOnClickListener { onSubmit() }
        refresh()
    }

    private fun refresh() {
        when {
            PinStore.isLocked(this) -> {
                val minutes = (PinStore.lockedUntil(this) - System.currentTimeMillis()) / 60_000 + 1
                status.text = "הכניסה נעולה. נסה שוב בעוד $minutes דקות"
                codeInput.isEnabled = false
                submit.isEnabled = false
                submit.text = "נעול"
            }
            PinStore.isSet(this) -> {
                status.text = "הזן קוד כדי להיכנס"
                submit.text = "כניסה"
            }
            else -> {
                status.text = "הגדר קוד כניסה. בלי הקוד לא ניתן לשנות את רשימת החסימה"
                submit.text = "שמור קוד"
            }
        }
    }

    private fun onSubmit() {
        val code = codeInput.text.toString()
        if (code.length < 4) {
            status.text = "הקוד חייב להכיל לפחות 4 ספרות"
            return
        }
        if (!PinStore.isSet(this)) {
            PinStore.setPin(this, code)
            unlock()
            return
        }
        if (PinStore.check(this, code)) {
            unlock()
            return
        }
        codeInput.setText("")
        refresh()
        if (!PinStore.isLocked(this)) status.text = "קוד שגוי"
    }

    private fun unlock() {
        MainActivity.sessionUnlocked = true
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
