package com.nemanja.watchlog.ui.common

import android.content.Context
import androidx.annotation.StringRes

/**
 * Text a ViewModel wants shown. It stays unresolved until the UI turns it into a string, so it is always
 * produced in the language that is active *at display time* rather than the one active when it was created.
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val value: String) : UiText
}

fun UiText.asString(context: Context): String = when (this) {
    is UiText.Raw -> value
    is UiText.Res -> context.getString(id, *args.map { if (it is UiText) it.asString(context) else it }.toTypedArray())
}
