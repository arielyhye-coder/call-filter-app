package com.example.callfilter

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast

class MainActivity : Activity() {

    companion object {
        private const val REQUEST_CALL_SCREENING = 1001

        // Set by LockActivity after the entry code is accepted. Cleared when the app goes to the background.
        var sessionUnlocked = false
    }

    private lateinit var input: EditText
    private lateinit var list: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var hiddenBox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        input = findViewById(R.id.input)
        list = findViewById(R.id.list)
        hiddenBox = findViewById(R.id.block_hidden)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        list.adapter = adapter

        findViewById<Button>(R.id.add).setOnClickListener {
            BlockList.add(this, input.text.toString())
            input.setText("")
            refresh()
        }

        // Long-press a number to remove it.
        list.setOnItemLongClickListener { _, _, position, _ ->
            val number = adapter.getItem(position)
            if (number != null) {
                BlockList.remove(this, number)
                refresh()
            }
            true
        }

        hiddenBox.setOnCheckedChangeListener { _, checked ->
            BlockList.setBlocksHidden(this, checked)
        }

        findViewById<Button>(R.id.role).setOnClickListener { requestCallScreeningRole() }
    }

    override fun onResume() {
        super.onResume()
        // Without the entry code this screen is never shown: go to the lock screen instead.
        if (!sessionUnlocked) {
            startActivity(Intent(this, LockActivity::class.java))
            finish()
            return
        }
        hiddenBox.isChecked = BlockList.blocksHidden(this)
        refresh()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) sessionUnlocked = false
    }

    // Result of the call screening role request (Android 10 and later).
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CALL_SCREENING) {
            val text = if (isCallScreeningRoleHeld()) R.string.toast_role_ok else R.string.toast_role_missing
            Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        }
    }

    private fun refresh() {
        adapter.clear()
        adapter.addAll(BlockList.numbers(this))
        adapter.notifyDataSetChanged()
    }

    private fun isCallScreeningRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roles = getSystemService(RoleManager::class.java)
        return roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    @Suppress("DEPRECATION")
    private fun requestCallScreeningRole() {
        if (isCallScreeningRoleHeld()) {
            Toast.makeText(this, R.string.toast_role_ok, Toast.LENGTH_SHORT).show()
            return
        }
        val roles = getSystemService(RoleManager::class.java)
        if (!roles.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            Toast.makeText(this, R.string.toast_role_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        startActivityForResult(
            roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
            REQUEST_CALL_SCREENING
        )
    }
}
