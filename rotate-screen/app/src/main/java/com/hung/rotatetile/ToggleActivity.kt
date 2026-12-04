package com.hung.rotatetile

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class ToggleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Rotation.toggle(this)) {
            Toast.makeText(this, R.string.no_permission_toast, Toast.LENGTH_LONG).show()
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0) // no animation -> instant response
    }
}
