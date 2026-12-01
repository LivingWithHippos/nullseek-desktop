package com.github.livingwithhippos.nullseek.core.utils

import com.github.livingwithhippos.nullseek.resources.*
import org.jetbrains.compose.resources.StringResource

/** In-app language choice. The desktop build only ships English for now. */
enum class AppLanguage(
    val tag: String,
    val labelRes: StringResource,
) {
    SYSTEM("", Res.string.language_system),
    ENGLISH("en", Res.string.language_english),
    ;

    fun apply() {}

    companion object {
        fun current(): AppLanguage = SYSTEM
    }
}
