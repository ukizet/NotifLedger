package org.notifledger.app.model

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
