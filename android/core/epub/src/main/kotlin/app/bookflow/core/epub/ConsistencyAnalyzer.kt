package app.bookflow.core.epub

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * Confidence tier for a near-duplicate proper-name finding.
 */
enum class ConsistencyConfidence(val label: String) {
    LIKELY("Likely"),
    POSSIBLE("Possible")
}

/**
 * Pure, zero-network consistency analyzer implementing CON-1 through CON-4:
 * - CON-1: Counts a token as a proper name only when usually capitalized mid-sentence and rarely lowercase.
 * - CON-2: Skips ordinary English words and morphological/derivational pairs (-ing/-ion/-or/-ive/-er/-ed/-s).
 * - CON-3: Treats valid Mandarin pinyin names as distinct unless evidence is overwhelming (never Likely).
 * - CON-4: Demotes pairs that co-occur in the same paragraph or are both frequent.
 */
internal object ConsistencyAnalyzer {

    private const val MAX_PROPER_NAME_CANDIDATES = 1200
    private const val MAX_CANDIDATES_PER_INITIAL = 120
    private val WORD_TOKEN_REGEX = Regex("(?<![\\p{L}\\p{N}])([\\p{Lu}][\\p{Ll}]{2,23})(?![\\p{L}\\p{N}])")
    private val PARAGRAPH_SPLIT_REGEX = Regex("\\n{2,}")
    private val MULTI_WS_REGEX = Regex("[\\s\\u00A0]+")

    private data class WordStats(
        var capTotal: Int = 0,
        var capMidSentence: Int = 0,
        var lowerCount: Int = 0,
        var firstCapChapterIndex: Int = 0,
        var firstCapChapterTitle: String = "Chapter 1",
        var sampleSentence: String = ""
    )

    private val COMMON_CAPITALIZED_STOPWORDS = setOf(
        "the", "this", "that", "these", "those", "there", "their", "they", "then", "than",
        "when", "where", "what", "which", "while", "with", "without", "within", "would",
        "could", "should", "shall", "will", "were", "have", "has", "had", "from", "into",
        "onto", "upon", "over", "under", "about", "after", "before", "behind", "between",
        "beyond", "during", "except", "inside", "outside", "through", "toward", "towards",
        "chapter", "part", "book", "section", "prologue", "epilogue", "volume", "page",
        "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
        "january", "february", "march", "april", "june", "july", "august", "september",
        "october", "november", "december", "english", "french", "german", "spanish",
        "latin", "greek", "just", "still", "only", "even", "also", "very", "much", "more",
        "most", "some", "such", "many", "every", "each", "both", "either", "neither",
        "because", "although", "though", "since", "until", "unless", "again", "never",
        "always", "maybe", "perhaps", "nothing", "something", "everything", "anyone",
        "everyone", "someone", "nobody", "here", "now", "once", "back", "down", "away",
        "look", "wait", "stop", "come", "take", "make", "give", "know", "think", "tell",
        "well", "good", "fine", "sure", "true", "false", "right", "left", "first", "last",
        "next", "other", "another", "same", "like", "unlike", "your", "ours", "mine", "hers",
        "yeah", "okay", "please", "sorry", "thank", "thanks", "hello", "goodbye", "indeed",
        "suddenly", "slowly", "quickly", "quietly", "finally", "already", "almost", "rather",
        "instead", "anyway", "however", "therefore", "meanwhile", "otherwise",
        // CON-2 ordinary English words frequently mis-paired as names
        "wild", "wind", "wing", "wine", "miss", "mass", "most", "must", "lost", "past",
        "among", "along", "later", "water", "light", "night", "sight", "might", "fight",
        "word", "work", "form", "mind", "kind", "find", "hand", "land", "sand", "hard",
        "time", "line", "side", "hide", "ride", "wide", "life", "wife", "home", "done",
        "none", "gone", "long", "song", "ring", "king", "head", "dead", "read", "lead",
        "near", "dear", "fear", "bear", "wear", "year", "keep", "deep", "feel", "need",
        "dark", "mark", "park", "warm", "farm", "cold", "bold", "gold", "hold", "sold",
        "told", "note", "hope", "move", "love", "lose", "wise", "rise", "size", "face",
        "race", "case", "base", "name", "game", "wave", "cave", "pale", "tale", "gate",
        "fate", "date", "hate", "mate", "rate", "safe", "fast", "best", "rest", "west",
        "east", "soft", "sort", "port", "fort", "short", "start", "heart", "earth",
        "north", "south", "alone", "above", "below", "around", "across", "cultivate",
        "cultivating", "cultivation", "cultivator", "medicine", "medicinal", "derivative",
        "derivation", "elder", "master", "senior", "junior", "sect", "clan", "hall",
        "palace", "tower", "temple", "sword", "blade", "spirit", "power", "energy",
        "realm", "level", "stage", "order", "lord", "lady", "duke", "count", "baron",
        "prince", "queen", "empress", "emperor", "general", "captain", "sir", "madam",
        "father", "mother", "brother", "sister", "uncle", "aunt", "friend", "enemy"
    )

    private val DERIVATION_SUFFIXES = listOf(
        "ation", "ition", "ator", "ative", "ment", "ness", "less", "tion", "sion",
        "ing", "ion", "ive", "ous", "ful", "est", "ies", "ied", "ers", "ors",
        "er", "or", "ed", "es", "ly", "al", "en", "s", "y"
    )

    // Standard Mandarin pinyin syllables (sorted longest-first for greedy segmentation).
    private val PINYIN_SYLLABLES: List<String> = buildPinyinSyllableSet()
    private val PINYIN_SYLLABLE_SET: Set<String> = PINYIN_SYLLABLES.toSet()

    private fun buildPinyinSyllableSet(): List<String> {
        val raw = """
            a ai an ang ao ba bai ban bang bao bei ben beng bi bian biao bie bin bing bo bu
            ca cai can cang cao ce cen ceng cha chai chan chang chao che chen cheng chi chong chou chu chua chuai chuan chuang chui chun chuo ci cong cou cu cuan cui cun cuo
            da dai dan dang dao de dei den deng di dian diao die ding diu dong dou du duan dui dun duo
            e ei en eng er fa fan fang fei fen feng fo fou fu
            ga gai gan gang gao ge gei gen geng gong gou gu gua guai guan guang gui gun guo
            ha hai han hang hao he hei hen heng hong hou hu hua huai huan huang hui hun huo
            ji jia jian jiang jiao jie jin jing jiong jiu ju juan jue jun
            ka kai kan kang kao ke ken keng kong kou ku kua kuai kuan kuang kui kun kuo
            la lai lan lang lao le lei leng li lia lian liang liao lie lin ling liu lo long lou lu luan lue lun luo lv
            ma mai man mang mao me mei men meng mi mian miao mie min ming miu mo mou mu
            na nai nan nang nao ne nei nen neng ni nian niang niao nie nin ning niu nong nou nu nuan nue nuo nv
            o ou pa pai pan pang pao pei pen peng pi pian piao pie pin ping po pou pu
            qi qia qian qiang qiao qie qin qing qiong qiu qu quan que qun
            ran rang rao re ren reng ri rong rou ru ruan rui run ruo
            sa sai san sang sao se sen seng sha shai shan shang shao she shei shen sheng shi shou shu shua shuai shuan shuang shui shun shuo si song sou su suan sui sun suo
            ta tai tan tang tao te teng ti tian tiao tie ting tong tou tu tuan tui tun tuo
            wa wai wan wang wei wen weng wo wu
            xi xia xian xiang xiao xie xin xing xiong xiu xu xuan xue xun
            ya yan yang yao ye yi yin ying yo yong you yu yuan yue yun
            za zai zan zang zao ze zei zen zeng zha zhai zhan zhang zhao zhe zhei zhen zheng zhi zhong zhou zhu zhua zhuai zhuan zhuang zhui zhun zhuo zi zong zou zu zuan zui zun zuo
        """.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()
        return raw.sortedByDescending { it.length }
    }

    /**
     * Normalized unordered key for remembering "Not the same" pairs per book (CON-7).
     */
    fun normalizePairKey(a: String, b: String): String {
        val la = a.trim().lowercase(Locale.ROOT)
        val lb = b.trim().lowercase(Locale.ROOT)
        return if (la <= lb) "$la::$lb" else "$lb::$la"
    }

    /**
     * Returns true when [aLower] and [bLower] share a common stem after stripping English
     * inflectional or derivational suffixes (e.g. cultivating/cultivation, cultivator/cultivation).
     */
    fun areMorphologicalVariants(aLower: String, bLower: String): Boolean {
        if (aLower == bLower) return true
        // Simple pluralization
        if (abs(aLower.length - bLower.length) == 1 && (aLower == "${bLower}s" || bLower == "${aLower}s")) {
            return true
        }
        val stemsA = collectStems(aLower)
        val stemsB = collectStems(bLower)
        for (sa in stemsA) {
            for (sb in stemsB) {
                if (sa.length >= 4 && sa == sb) return true
                if (sa.length >= 5 && sb.length >= 5 && abs(sa.length - sb.length) == 1 &&
                    (sa.startsWith(sb) || sb.startsWith(sa)) &&
                    (sa.endsWith('e') || sb.endsWith('e'))
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun collectStems(word: String): Set<String> {
        val out = HashSet<String>()
        out.add(word)
        for (suf in DERIVATION_SUFFIXES) {
            if (word.length > suf.length + 2 && word.endsWith(suf)) {
                val base = word.dropLast(suf.length)
                out.add(base)
                if (base.length >= 3) out.add("${base}e")
                if (base.length >= 4 && base.last() == base[base.length - 2]) {
                    out.add(base.dropLast(1))
                }
            }
        }
        return out
    }

    /**
     * Returns true if [lower] cleanly segments into 1–3 valid Mandarin pinyin syllables
     * (e.g., ling, long, zhang, zheng, qingyun, qingyue, xiaofan, xiaotian).
     */
    fun isLikelyPinyinName(lower: String): Boolean {
        if (lower.length < 3 || lower.length > 16) return false
        if (lower in PINYIN_SYLLABLE_SET) return true
        val memo = HashMap<Int, Int>() // start -> min syllable count or -1
        fun seg(idx: Int, depth: Int): Int {
            if (idx == lower.length) return 0
            if (depth >= 3) return -1
            memo[idx]?.let { return it }
            var best = -1
            for (syl in PINYIN_SYLLABLES) {
                if (lower.startsWith(syl, idx)) {
                    val rest = seg(idx + syl.length, depth + 1)
                    if (rest >= 0) {
                        val total = rest + 1
                        if (best < 0 || total < best) best = total
                    }
                }
            }
            memo[idx] = best
            return best
        }
        val count = seg(0, 0)
        return count in 1..3
    }

    private fun isSentenceStart(text: String, startIdx: Int): Boolean {
        var i = startIdx - 1
        while (i >= 0) {
            val ch = text[i]
            if (ch == ' ' || ch == '\t' || ch == '\u00A0' || ch == '"' || ch == '\'' ||
                ch == '“' || ch == '”' || ch == '‘' || ch == '’' || ch == '(' || ch == '[' || ch == '—'
            ) {
                i--
                continue
            }
            return ch == '.' || ch == '!' || ch == '?' || ch == '…' || ch == '\n' || ch == ':'
        }
        return true
    }

    private fun extractSampleSentence(paragraph: String, matchStart: Int, matchEnd: Int): String {
        val clean = paragraph
        var s = matchStart
        while (s > 0) {
            val ch = clean[s - 1]
            if (ch == '.' || ch == '!' || ch == '?' || ch == '…' || ch == '\n') break
            if (matchStart - s >= 90) break
            s--
        }
        var e = matchEnd
        while (e < clean.length) {
            val ch = clean[e]
            e++
            if (ch == '.' || ch == '!' || ch == '?' || ch == '…' || ch == '\n') break
            if (e - matchEnd >= 100) break
        }
        val raw = clean.substring(s, e).replace(MULTI_WS_REGEX, " ").trim()
        val prefix = if (s > 0 && clean[s - 1] !in charArrayOf('.', '!', '?', '…', '\n')) "…" else ""
        val suffix = if (e < clean.length && clean[e - 1] !in charArrayOf('.', '!', '?', '…', '\n')) "…" else ""
        return "$prefix$raw$suffix".take(180)
    }

    private fun isProperNameCandidate(stats: WordStats, lower: String): Boolean {
        if (lower in COMMON_CAPITALIZED_STOPWORDS) return false
        if (stats.capTotal == 0) return false
        // If lowercase appears at least as often as capitalized, it's an ordinary word (Wild/Wind/Miss/Among/Later).
        if (stats.lowerCount > 0 && stats.lowerCount >= stats.capMidSentence + 1) return false
        // Strong mid-sentence capitalization signal, or repeated sentence-initial proper noun with zero lowercase.
        return stats.capMidSentence >= 1 || (stats.lowerCount == 0 && stats.capTotal >= 3)
    }

    private fun isVariantCandidate(stats: WordStats, lower: String): Boolean {
        if (lower in COMMON_CAPITALIZED_STOPWORDS) return false
        if (stats.capTotal == 0) return false
        // Reject ordinary English words that appear in lowercase.
        if (stats.lowerCount > 0 && stats.lowerCount >= stats.capMidSentence + 1) return false
        // Allow rare zero-lowercase tokens even at sentence start so a 1-time typo isn't missed.
        return stats.capMidSentence >= 1 || stats.lowerCount == 0
    }

    private fun packPairKey(a: Int, b: Int): Long {
        val lo = if (a < b) a else b
        val hi = if (a < b) b else a
        return (lo.toLong() shl 32) or (hi.toLong() and 0xFFFFFFFFL)
    }

    fun findClusters(
        chapters: List<Triple<Int, String, String>>,
        existingReplacedTerms: Set<String> = emptySet(),
        minCanonicalCount: Int = 2,
        dismissedPairs: Set<String> = emptySet()
    ): List<ProperNameCluster> = findClustersStreaming(
        chapterCount = chapters.size,
        chapterIndexAt = { idx -> chapters[idx].first },
        chapterTitleAt = { idx -> chapters[idx].second },
        readChapterPlainText = { idx -> chapters[idx].third },
        existingReplacedTerms = existingReplacedTerms,
        minCanonicalCount = minCanonicalCount,
        dismissedPairs = dismissedPairs
    )

    /**
     * Streaming, low-heap consistency scan across [chapterCount] chapters without retaining
     * chapter text or boxed `HashSet<String>` paragraph sets. Computes exact paragraph
     * co-occurrence counts using a single flat `-1`-delimited `IntArray` buffer.
     */
    fun findClustersStreaming(
        chapterCount: Int,
        chapterIndexAt: (Int) -> Int,
        chapterTitleAt: (Int) -> String,
        readChapterPlainText: (Int) -> String,
        existingReplacedTerms: Set<String> = emptySet(),
        minCanonicalCount: Int = 2,
        dismissedPairs: Set<String> = emptySet(),
        checkCancelled: () -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<ProperNameCluster> {
        if (chapterCount <= 0) return emptyList()
        val ignoredLower = existingReplacedTerms.map { it.lowercase(Locale.ROOT) }.toSet()
        val statsByTerm = HashMap<String, WordStats>() // exact capitalized form -> stats
        val lowerCounts = HashMap<String, Int>()
        val idByLower = HashMap<String, Int>()
        var nextLowerId = 0
        val paraSeen = HashSet<Int>(16)

        // Flat sentinel-delimited buffer of unique lowercase token IDs per paragraph (size >= 2).
        var paraIds = IntArray(4096)
        var paraIdsLen = 0
        fun appendParaId(value: Int) {
            if (paraIdsLen == paraIds.size) {
                val nextSize = if (paraIds.size < 1_048_576) paraIds.size * 2 else paraIds.size + (paraIds.size shr 1)
                paraIds = paraIds.copyOf(nextSize)
            }
            paraIds[paraIdsLen++] = value
        }

        for (pos in 0 until chapterCount) {
            checkCancelled()
            val chIdx = chapterIndexAt(pos)
            val chTitle = chapterTitleAt(pos)
            val rawText = readChapterPlainText(pos)
            if (rawText.isNotEmpty()) {
                val paragraphs = rawText.split(PARAGRAPH_SPLIT_REGEX)
                for (rawPara in paragraphs) {
                    val para = rawPara.replace(MULTI_WS_REGEX, " ").trim()
                    if (para.isEmpty()) continue
                    paraSeen.clear()
                    var match = WORD_TOKEN_REGEX.find(para)
                    while (match != null) {
                        val token = match.groupValues[1]
                        val start = match.range.first
                        val end = match.range.last + 1
                        if (token[0].isUpperCase() && token.length >= 4 && token.drop(1).all { it.isLowerCase() }) {
                            val lower = token.lowercase(Locale.ROOT)
                            val st = statsByTerm.getOrPut(token) { WordStats() }
                            st.capTotal += 1
                            if (!isSentenceStart(para, start)) {
                                st.capMidSentence += 1
                            }
                            if (st.sampleSentence.isEmpty()) {
                                st.firstCapChapterIndex = chIdx
                                st.firstCapChapterTitle = chTitle
                                st.sampleSentence = extractSampleSentence(para, start, end)
                            }
                            val id = idByLower.getOrPut(lower) { nextLowerId++ }
                            paraSeen.add(id)
                        } else if (token.all { it.isLowerCase() }) {
                            lowerCounts[token] = (lowerCounts[token] ?: 0) + 1
                        }
                        match = match.next()
                    }
                    if (paraSeen.size >= 2) {
                        for (id in paraSeen) appendParaId(id)
                        appendParaId(-1)
                    }
                }
            }
            onProgress(pos + 1, chapterCount)
        }

        checkCancelled()

        // Attach lowercase counts to every capitalized candidate
        for ((term, st) in statsByTerm) {
            st.lowerCount = lowerCounts[term.lowercase(Locale.ROOT)] ?: 0
        }

        // Keep strong canonical names and viable rare typo variants, bucketed per initial letter
        // so large webnovels don't drop rarer names behind high-frequency initials.
        val bucketCounts = HashMap<Char, Int>()
        val candidates = ArrayList<Pair<String, WordStats>>()
        val sortedEntries = statsByTerm.entries
            .filter { (term, st) ->
                val lower = term.lowercase(Locale.ROOT)
                lower !in ignoredLower && isVariantCandidate(st, lower)
            }
            .sortedWith(compareByDescending<Map.Entry<String, WordStats>> { it.value.capTotal }.thenBy { it.key })
        for (entry in sortedEntries) {
            if (candidates.size >= MAX_PROPER_NAME_CANDIDATES) break
            val initial = entry.key[0]
            val seen = bucketCounts[initial] ?: 0
            if (seen >= MAX_CANDIDATES_PER_INITIAL) continue
            bucketCounts[initial] = seen + 1
            candidates.add(entry.key to entry.value)
        }

        val candLowers = Array(candidates.size) { candidates[it].first.lowercase(Locale.ROOT) }
        val candIds = IntArray(candidates.size) { idByLower[candLowers[it]] ?: -1 }

        // Pass 2a: identify all candidate pairs that can possibly be compared so we only count
        // exact paragraph co-occurrences for those pairs in one linear scan over paraIds.
        val interesting = BooleanArray(nextLowerId)
        val pairCounts = HashMap<Long, Int>()
        for (i in candidates.indices) {
            val (canonTerm, canonStats) = candidates[i]
            if (canonStats.capTotal < minCanonicalCount) continue
            val canonLower = candLowers[i]
            if (!isProperNameCandidate(canonStats, canonLower)) continue
            val canonId = candIds[i]
            if (canonId < 0) continue

            for (j in (i + 1) until candidates.size) {
                val (candTerm, _) = candidates[j]
                if (candTerm[0] != canonTerm[0]) continue
                val candLower = candLowers[j]
                if (candLower == canonLower) continue
                if (normalizePairKey(canonLower, candLower) in dismissedPairs) continue
                val maxDist = if (min(canonTerm.length, candTerm.length) >= 7) 2 else 1
                val dist = EpubEditingMoatEngine.boundedLevenshtein(canonLower, candLower, maxDist)
                if (dist !in 1..maxDist) continue
                if (areMorphologicalVariants(canonLower, candLower)) continue
                val candId = candIds[j]
                if (candId < 0) continue
                interesting[canonId] = true
                interesting[candId] = true
                pairCounts[packPairKey(canonId, candId)] = 0
            }
        }

        // Pass 2b: single linear scan over the flat IntArray buffer for exact co-occurrence counts.
        if (pairCounts.isNotEmpty() && paraIdsLen > 0) {
            checkCancelled()
            var currentIds = IntArray(32)
            var currentLen = 0
            for (k in 0 until paraIdsLen) {
                val id = paraIds[k]
                if (id < 0) {
                    if (currentLen >= 2) {
                        for (a in 0 until currentLen) {
                            val idA = currentIds[a]
                            for (b in (a + 1) until currentLen) {
                                val key = packPairKey(idA, currentIds[b])
                                val prev = pairCounts[key]
                                if (prev != null) {
                                    pairCounts[key] = prev + 1
                                }
                            }
                        }
                    }
                    currentLen = 0
                } else if (interesting[id]) {
                    if (currentLen == currentIds.size) {
                        currentIds = currentIds.copyOf(currentIds.size * 2)
                    }
                    currentIds[currentLen++] = id
                }
            }
        }

        // Pass 3: cluster identically to the legacy in-memory implementation.
        val assigned = BooleanArray(candidates.size)
        val clusters = mutableListOf<ProperNameCluster>()
        val pinyinCache = HashMap<String, Boolean>()
        fun isPinyin(lower: String): Boolean = pinyinCache.getOrPut(lower) { isLikelyPinyinName(lower) }

        for (i in candidates.indices) {
            checkCancelled()
            if (assigned[i]) continue
            val (canonTerm, canonStats) = candidates[i]
            val canonCount = canonStats.capTotal
            if (canonCount < minCanonicalCount) continue
            val canonLower = candLowers[i]
            if (!isProperNameCandidate(canonStats, canonLower)) continue
            val canonId = candIds[i]
            val canonIsPinyin = isPinyin(canonLower)
            val variants = mutableListOf<ProperNameVariant>()

            for (j in (i + 1) until candidates.size) {
                if (assigned[j]) continue
                val (candTerm, candStats) = candidates[j]
                if (candTerm[0] != canonTerm[0]) continue
                val candLower = candLowers[j]
                if (candLower == canonLower) continue
                if (normalizePairKey(canonLower, candLower) in dismissedPairs) continue

                val maxDist = if (min(canonTerm.length, candTerm.length) >= 7) 2 else 1
                val dist = EpubEditingMoatEngine.boundedLevenshtein(canonLower, candLower, maxDist)
                if (dist !in 1..maxDist) continue

                // CON-2: skip inflections/derivations and ordinary word pairs
                if (areMorphologicalVariants(canonLower, candLower)) continue

                // CON-4: exact count of paragraphs containing both spellings
                val candId = candIds[j]
                val coOccur = if (canonId >= 0 && candId >= 0) {
                    pairCounts[packPairKey(canonId, candId)] ?: 0
                } else {
                    0
                }

                val candCount = candStats.capTotal
                val bothPinyin = canonIsPinyin && isPinyin(candLower)
                val bothFrequent = candCount >= 3 && candCount * 4 >= canonCount

                // CON-3: treat valid pinyin syllables as distinct unless overwhelming evidence says otherwise
                if (bothPinyin && !(canonCount >= 10 && candCount == 1 && coOccur == 0)) {
                    continue
                }

                // Determine confidence tier (CON-4 / CON-5)
                val confidence: ConsistencyConfidence
                val reason: String
                when {
                    bothPinyin -> {
                        confidence = ConsistencyConfidence.POSSIBLE
                        reason = "Pinyin pair · 1 vs $canonCount"
                    }
                    coOccur > 0 -> {
                        if (bothFrequent) continue
                        confidence = ConsistencyConfidence.POSSIBLE
                        reason = "Same paragraph (${coOccur}×)"
                    }
                    bothFrequent -> {
                        confidence = ConsistencyConfidence.POSSIBLE
                        reason = "Both frequent ($candCount vs $canonCount)"
                    }
                    canonCount >= maxOf(2, candCount * 2) -> {
                        confidence = ConsistencyConfidence.LIKELY
                        reason = "Likely typo · $candCount vs $canonCount"
                    }
                    else -> {
                        confidence = ConsistencyConfidence.POSSIBLE
                        reason = "Similar spelling ($candCount vs $canonCount)"
                    }
                }

                assigned[j] = true
                variants.add(
                    ProperNameVariant(
                        term = candTerm,
                        count = candCount,
                        sampleChapterIndex = candStats.firstCapChapterIndex,
                        sampleChapterTitle = candStats.firstCapChapterTitle,
                        sampleSentence = candStats.sampleSentence,
                        confidence = confidence,
                        reason = reason,
                        coOccurrenceParagraphs = coOccur
                    )
                )
            }

            if (variants.isNotEmpty()) {
                assigned[i] = true
                val total = canonCount + variants.sumOf { it.count }
                val sortedVars = variants.sortedWith(
                    compareBy<ProperNameVariant> { it.confidence.ordinal }
                        .thenByDescending { it.count }
                )
                val clusterConf = if (sortedVars.any { it.confidence == ConsistencyConfidence.LIKELY }) {
                    ConsistencyConfidence.LIKELY
                } else {
                    ConsistencyConfidence.POSSIBLE
                }
                clusters.add(
                    ProperNameCluster(
                        canonicalTerm = canonTerm,
                        canonicalCount = canonCount,
                        variants = sortedVars,
                        totalOccurrences = total,
                        canonicalSampleChapterIndex = canonStats.firstCapChapterIndex,
                        canonicalSampleChapterTitle = canonStats.firstCapChapterTitle,
                        canonicalSampleSentence = canonStats.sampleSentence,
                        confidence = clusterConf
                    )
                )
            }
        }

        return clusters.sortedWith(
            compareBy<ProperNameCluster> { it.confidence.ordinal }
                .thenByDescending { it.totalOccurrences }
        )
    }
}
