package org.notifledger.app.model

/**
 * Where the app's colours come from: the user's wallpaper (Material You) or the
 * built-in schemes. Dynamic colour needs Android 12; below that the built-in
 * schemes are used whatever the setting says.
 */
enum class ColorSource {
    Dynamic,
    BuiltIn;

    companion object {
        fun fromValue(value: String): ColorSource = when (value) {
            "dynamic" -> Dynamic
            else -> BuiltIn
        }

        fun toValue(source: ColorSource): String = when (source) {
            Dynamic -> "dynamic"
            BuiltIn -> "builtin"
        }
    }
}
