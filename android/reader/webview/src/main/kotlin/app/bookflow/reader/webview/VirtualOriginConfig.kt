package app.bookflow.reader.webview

object VirtualOriginConfig {
    const val SCHEME = "https"
    const val HOST = "reader.bookflow.invalid"
    const val ORIGIN = "$SCHEME://$HOST"

    fun chapterUrl(sessionId: String, chapterHref: String): String {
        val clean = chapterHref.trimStart('/')
        return "$ORIGIN/book/$sessionId/$clean"
    }

    fun mimeTypeForPath(path: String): String {
        val lower = path.substringBefore('#').substringBefore('?').lowercase()
        return when {
            lower.endsWith(".xhtml") || lower.endsWith(".xht") -> "application/xhtml+xml"
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".css") -> "text/css"
            lower.endsWith(".js") || lower.endsWith(".mjs") -> "application/javascript"
            lower.endsWith(".woff2") -> "font/woff2"
            lower.endsWith(".woff") -> "font/woff"
            lower.endsWith(".ttf") -> "font/ttf"
            lower.endsWith(".otf") -> "font/otf"
            lower.endsWith(".svg") -> "image/svg+xml"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".gif") -> "image/gif"
            lower.endsWith(".jp2") -> "image/jp2"
            lower.endsWith(".tif") || lower.endsWith(".tiff") -> "image/tiff"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".m4a") -> "audio/mp4"
            lower.endsWith(".oga") || lower.endsWith(".ogg") -> "audio/ogg"
            lower.endsWith(".mp4") -> "video/mp4"
            lower.endsWith(".ncx") -> "application/x-dtbncx+xml"
            lower.endsWith(".xml") || lower.endsWith(".opf") -> "application/xml"
            else -> "application/octet-stream"
        }
    }
}
