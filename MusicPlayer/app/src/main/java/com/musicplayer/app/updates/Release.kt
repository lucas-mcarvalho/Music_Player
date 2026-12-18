package com.musicplayer.app.updates

internal const val REPO = "lucas-mcarvalho/Music_Player"

internal fun apkName(abis: List<String>): String? = abis.firstNotNullOfOrNull {
    when (it) {
        "arm64-v8a" -> "Musica.apk"
        "armeabi-v7a" -> "Musica-32bits.apk"
        "x86_64" -> "Musica-x86_64.apk"
        else -> null
    }
}

private fun version(tag: String): List<Int> {
    require(Regex("v?[0-9]+([.][0-9]+){1,2}").matches(tag))
    return tag.removePrefix("v").split('.').map(String::toInt)
}

internal fun newer(tag: String, installed: String): Boolean {
    val a = version(tag)
    val b = version(installed)
    for (i in 0..2) {
        val diff = (a.getOrNull(i) ?: 0).compareTo(b.getOrNull(i) ?: 0)
        if (diff != 0) return diff > 0
    }
    return false
}

internal data class Release(val tag: String, val file: String, val bytes: Long, val digest: String) {
    init {
        version(tag)
        require(file in listOf("Musica.apk", "Musica-32bits.apk", "Musica-x86_64.apk"))
        require(bytes in 1..250_000_000)
        require(digest.isEmpty() || Regex("sha256:[a-f0-9]{64}").matches(digest))
    }
    val url get() = "https://github.com/$REPO/releases/download/$tag/$file"
}
