package com.hkapps.hygienekleen.features.features_vendor.service.permission.ui.activity

import android.annotation.SuppressLint
import com.google.android.material.datepicker.RangeDateSelector
import java.util.concurrent.TimeUnit

/**
 * Range selector for permission requests that refuses an end date making the range longer than
 * [MAX_DAYS] days (inclusive, e.g. Dec 7-8), so the user is told while picking, not after Save.
 * MaterialDatePicker has no public pick-time hook, hence the library-restricted RangeDateSelector.
 *
 * shortcut: if the picker is recreated (rotation, process death) Material restores a plain
 * RangeDateSelector without this check, and typed input (pencil icon) bypasses [select];
 * callers keep the Save-time [isTooLong] check as backstop. Upgrade if Material adds a public hook.
 */
@SuppressLint("RestrictedApi")
class PermissionRangeSelector(private val onTooLong: () -> Unit) : RangeDateSelector() {

    override fun select(selection: Long) {
        val (start, end) = getSelection().let { it.first to it.second }
        if (start != null && end == null && isTooLong(start, selection)) {
            onTooLong()
            return
        }
        super.select(selection)
    }

    companion object {
        const val MAX_DAYS = 2L

        // Picker values are UTC midnights, so MAX_DAYS inclusive means less than MAX_DAYS apart.
        fun isTooLong(start: Long, end: Long) = end - start >= TimeUnit.DAYS.toMillis(MAX_DAYS)
    }
}
