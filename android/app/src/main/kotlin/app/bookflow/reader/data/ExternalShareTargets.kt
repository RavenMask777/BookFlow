package app.bookflow.reader.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

enum class ExternalTargetCategory {
    AI_ASSISTANT,
    BROWSER,
    OTHER_SHARE_APP
}

data class ExternalAppTarget(
    val packageName: String,
    val activityName: String?,
    val appLabel: String,
    val actionLabel: String,
    val category: ExternalTargetCategory,
    val usesProcessText: Boolean = false,
    val iconBitmap: ImageBitmap? = null
)

object ExternalShareHelper {

    private val aiPackagePriority = mapOf(
        "com.openai.chatgpt" to 0,
        "com.google.android.apps.bard" to 1,
        "com.anthropic.claude" to 2,
        "com.deepseek.chat" to 3,
        "ai.perplexity.app.android" to 4,
        "com.microsoft.copilot" to 5,
        "ai.x.grok" to 6
    )

    private val aiKeywords = listOf(
        "chatgpt" to 0,
        "openai" to 0,
        "gemini" to 1,
        "bard" to 1,
        "indus" to 2,
        "sarvam" to 2,
        "claude" to 3,
        "anthropic" to 3,
        "deepseek" to 4,
        "perplexity" to 5,
        "copilot" to 6,
        "grok" to 7,
        "poe" to 8,
        "meta ai" to 9
    )

    private val browserPriority = mapOf(
        "org.mozilla.firefox" to 0,
        "org.mozilla.firefox_beta" to 1,
        "org.mozilla.fenix" to 2,
        "org.mozilla.focus" to 3,
        "com.android.chrome" to 4,
        "com.chrome.beta" to 5,
        "com.microsoft.emmx" to 6,
        "com.brave.browser" to 7,
        "com.vivaldi.browser" to 8,
        "com.opera.browser" to 9,
        "com.sec.android.app.sbrowser" to 10,
        "com.duckduckgo.mobile.android" to 11
    )

    fun discoverTargets(context: Context): List<ExternalAppTarget> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val discovered = linkedMapOf<String, ExternalAppTarget>()
        val iconCache = HashMap<String, ImageBitmap?>()

        fun loadIcon(resolveInfo: ResolveInfo): ImageBitmap? {
            val pkg = resolveInfo.activityInfo?.packageName ?: return null
            if (iconCache.containsKey(pkg)) return iconCache[pkg]
            val bmp = runCatching { drawableToImageBitmap(resolveInfo.loadIcon(pm)) }.getOrNull()
            iconCache[pkg] = bmp
            return bmp
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        val sendInfos = queryActivitiesCompat(pm, sendIntent, matchAll = false)
        val processTextIntent = Intent(Intent.ACTION_PROCESS_TEXT).apply { type = "text/plain" }
        val processTextInfos = queryActivitiesCompat(pm, processTextIntent, matchAll = false)

        // 1. Discover AI assistants from SEND + PROCESS_TEXT handlers
        data class AiCandidate(val rank: Int, val target: ExternalAppTarget)
        val aiCandidates = mutableListOf<AiCandidate>()
        val seenAiPkgs = HashSet<String>()

        fun considerAi(info: ResolveInfo, usesProcessText: Boolean) {
            val act = info.activityInfo ?: return
            val pkg = act.packageName ?: return
            if (pkg == selfPkg || pkg == "android" || seenAiPkgs.contains(pkg)) return
            val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg)
            val pkgLower = pkg.lowercase()
            val labelLower = label.lowercase()

            var rank = aiPackagePriority[pkgLower]
            if (rank == null) {
                for ((kw, r) in aiKeywords) {
                    if (labelLower.contains(kw) || pkgLower.contains(kw)) {
                        rank = r
                        break
                    }
                }
            }
            if (rank != null) {
                seenAiPkgs.add(pkg)
                aiCandidates.add(
                    AiCandidate(
                        rank = rank,
                        target = ExternalAppTarget(
                            packageName = pkg,
                            activityName = act.name,
                            appLabel = label,
                            actionLabel = "Ask $label",
                            category = ExternalTargetCategory.AI_ASSISTANT,
                            usesProcessText = usesProcessText,
                            iconBitmap = loadIcon(info)
                        )
                    )
                )
            }
        }

        sendInfos.forEach { considerAi(it, usesProcessText = false) }
        processTextInfos.forEach { considerAi(it, usesProcessText = true) }

        aiCandidates.sortedWith(compareBy<AiCandidate> { it.rank }.thenBy { it.target.appLabel })
            .forEach { discovered["ai:${it.target.packageName}"] = it.target }

        // 2. Discover installed browsers for web search
        val viewHttpsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=bookflow"))
        val browserInfos = queryActivitiesCompat(pm, viewHttpsIntent, matchAll = true)
        data class BrowserCandidate(val rank: Int, val target: ExternalAppTarget)
        val browserCandidates = mutableListOf<BrowserCandidate>()
        val seenBrowsers = HashSet<String>()

        for (info in browserInfos) {
            val act = info.activityInfo ?: continue
            val pkg = act.packageName ?: continue
            if (pkg == selfPkg || pkg == "android" || seenBrowsers.contains(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg)
            val lowerPkg = pkg.lowercase()
            val lowerLabel = label.lowercase()
            val priority = browserPriority[lowerPkg]
            val looksLikeBrowser = priority != null ||
                lowerLabel.contains("firefox") ||
                lowerLabel.contains("chrome") ||
                lowerLabel.contains("edge") ||
                lowerLabel.contains("browser") ||
                lowerLabel.contains("vivaldi") ||
                lowerLabel.contains("brave") ||
                lowerLabel.contains("opera") ||
                lowerLabel.contains("duckduckgo") ||
                lowerLabel.contains("kiwi") ||
                lowerLabel.contains("via")
            if (!looksLikeBrowser) continue
            seenBrowsers.add(pkg)
            browserCandidates.add(
                BrowserCandidate(
                    rank = priority ?: 50,
                    target = ExternalAppTarget(
                        packageName = pkg,
                        activityName = act.name,
                        appLabel = label,
                        actionLabel = "Search in $label",
                        category = ExternalTargetCategory.BROWSER,
                        iconBitmap = loadIcon(info)
                    )
                )
            )
        }

        browserCandidates.sortedWith(compareBy<BrowserCandidate> { it.rank }.thenBy { it.target.appLabel })
            .forEach { discovered["browser:${it.target.packageName}"] = it.target }

        // 3. Remaining installed text share targets (notes, messaging, dictionaries, etc.)
        val seenSharePkgs = HashSet<String>()
        for (info in sendInfos) {
            val act = info.activityInfo ?: continue
            val pkg = act.packageName ?: continue
            if (pkg == selfPkg || pkg == "android" || seenAiPkgs.contains(pkg) || seenSharePkgs.contains(pkg)) continue
            seenSharePkgs.add(pkg)
            val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg)
            discovered["share:$pkg"] = ExternalAppTarget(
                packageName = pkg,
                activityName = act.name,
                appLabel = label,
                actionLabel = label,
                category = ExternalTargetCategory.OTHER_SHARE_APP,
                usesProcessText = false,
                iconBitmap = loadIcon(info)
            )
        }

        return discovered.values.toList()
    }

    fun discoverFileShareTargets(context: Context, mimeType: String): List<ExternalAppTarget> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val discovered = linkedMapOf<String, ExternalAppTarget>()
        val iconCache = HashMap<String, ImageBitmap?>()

        fun loadIcon(resolveInfo: ResolveInfo): ImageBitmap? {
            val pkg = resolveInfo.activityInfo?.packageName ?: return null
            if (iconCache.containsKey(pkg)) return iconCache[pkg]
            val bmp = runCatching { drawableToImageBitmap(resolveInfo.loadIcon(pm)) }.getOrNull()
            iconCache[pkg] = bmp
            return bmp
        }

        val mimeQueries = listOf(mimeType, "text/plain", "*/*").distinct()
        val combinedInfos = ArrayList<ResolveInfo>()
        for (mime in mimeQueries) {
            val qIntent = Intent(Intent.ACTION_SEND).apply { type = mime }
            combinedInfos.addAll(queryActivitiesCompat(pm, qIntent, matchAll = false))
        }

        data class AiCandidate(val rank: Int, val target: ExternalAppTarget)
        val aiCandidates = mutableListOf<AiCandidate>()
        val otherCandidates = mutableListOf<ExternalAppTarget>()
        val seenPkgs = HashSet<String>()

        for (info in combinedInfos) {
            val act = info.activityInfo ?: continue
            val pkg = act.packageName ?: continue
            if (pkg == selfPkg || pkg == "android" || !seenPkgs.add(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg)
            val pkgLower = pkg.lowercase()
            val labelLower = label.lowercase()

            var aiRank = aiPackagePriority[pkgLower]
            if (aiRank == null) {
                for ((kw, r) in aiKeywords) {
                    if (labelLower.contains(kw) || pkgLower.contains(kw)) {
                        aiRank = r
                        break
                    }
                }
            }
            if (aiRank != null) {
                aiCandidates.add(
                    AiCandidate(
                        rank = aiRank,
                        target = ExternalAppTarget(
                            packageName = pkg,
                            activityName = act.name,
                            appLabel = label,
                            actionLabel = "Send to $label",
                            category = ExternalTargetCategory.AI_ASSISTANT,
                            usesProcessText = false,
                            iconBitmap = loadIcon(info)
                        )
                    )
                )
            } else {
                otherCandidates.add(
                    ExternalAppTarget(
                        packageName = pkg,
                        activityName = act.name,
                        appLabel = label,
                        actionLabel = label,
                        category = ExternalTargetCategory.OTHER_SHARE_APP,
                        usesProcessText = false,
                        iconBitmap = loadIcon(info)
                    )
                )
            }
        }

        aiCandidates.sortedWith(compareBy<AiCandidate> { it.rank }.thenBy { it.target.appLabel })
            .forEach { discovered["ai:${it.target.packageName}"] = it.target }
        otherCandidates.sortedBy { it.appLabel.lowercase() }
            .forEach { discovered["share:${it.packageName}"] = it }
        return discovered.values.toList()
    }

    fun launchFileTarget(
        context: Context,
        target: ExternalAppTarget,
        fileUri: Uri,
        mimeType: String,
        subject: String,
        promptText: String? = null
    ): Boolean {
        val cleanPrompt = promptText?.trim().orEmpty()
        fun buildSendIntent(withComponent: Boolean): Intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            if (cleanPrompt.isNotEmpty()) {
                putExtra(Intent.EXTRA_TEXT, cleanPrompt)
            }
            clipData = android.content.ClipData.newRawUri(subject, fileUri)
            setPackage(target.packageName)
            if (withComponent && !target.activityName.isNullOrBlank()) {
                component = ComponentName(target.packageName, target.activityName)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(buildSendIntent(withComponent = true))
            true
        }.getOrElse {
            runCatching {
                context.startActivity(buildSendIntent(withComponent = false))
                true
            }.getOrDefault(false)
        }
    }

    fun launchTarget(context: Context, target: ExternalAppTarget, selectedText: String): Boolean {
        val cleaned = selectedText.trim()
        if (cleaned.isEmpty()) return false
        return when (target.category) {
            ExternalTargetCategory.BROWSER -> {
                val url = "https://www.google.com/search?q=${Uri.encode(cleaned)}"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage(target.packageName)
                    if (!target.activityName.isNullOrBlank()) {
                        component = ComponentName(target.packageName, target.activityName)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(intent)
                    true
                }.getOrElse {
                    val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        setPackage(target.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(fallback); true }.getOrDefault(false)
                }
            }
            ExternalTargetCategory.AI_ASSISTANT,
            ExternalTargetCategory.OTHER_SHARE_APP -> {
                val intent = if (target.usesProcessText) {
                    Intent(Intent.ACTION_PROCESS_TEXT).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_PROCESS_TEXT, cleaned)
                        putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
                    }
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, cleaned)
                    }
                }.apply {
                    setPackage(target.packageName)
                    if (!target.activityName.isNullOrBlank()) {
                        component = ComponentName(target.packageName, target.activityName)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(intent)
                    true
                }.getOrElse {
                    val pkgFallback = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, cleaned)
                        setPackage(target.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(pkgFallback); true }.getOrDefault(false)
                }
            }
        }
    }

    private fun queryActivitiesCompat(
        pm: PackageManager,
        intent: Intent,
        matchAll: Boolean
    ): List<ResolveInfo> {
        val flags = if (matchAll) {
            PackageManager.MATCH_ALL or PackageManager.MATCH_DEFAULT_ONLY
        } else {
            PackageManager.MATCH_DEFAULT_ONLY
        }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, flags)
            }
        }.getOrDefault(emptyList())
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
        val maxSizePx = 96
        if (drawable is BitmapDrawable) {
            val raw = drawable.bitmap ?: return null
            if (raw.isRecycled) return null
            return if (raw.width > maxSizePx || raw.height > maxSizePx) {
                val scale = maxSizePx.toFloat() / maxOf(raw.width, raw.height).toFloat()
                val w = (raw.width * scale).toInt().coerceAtLeast(1)
                val h = (raw.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(raw, w, h, true).asImageBitmap()
            } else {
                raw.asImageBitmap()
            }
        }
        val bmp = Bitmap.createBitmap(maxSizePx, maxSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, maxSizePx, maxSizePx)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }
}
