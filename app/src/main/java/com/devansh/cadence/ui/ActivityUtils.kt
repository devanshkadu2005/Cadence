package com.devansh.cadence.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Walks up the ContextWrapper chain to find the hosting Activity.
 *
 * `LocalContext.current as? Activity` is unreliable — Compose often hands back a
 * ContextThemeWrapper rather than the Activity itself, so the cast silently
 * yields null and any Activity-dependent call (like Credential Manager
 * sign-in) quietly does nothing.
 */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
