package com.cypherab01.laminar.ui

import com.cypherab01.laminar.data.AppEntry

/*
 * App search ranking (pure, unit-tested in UtilTest).
 *
 * Exact kinds first, in this order: label prefix ("you" → YouTube), word prefix ("ma" → Google
 * Maps, "app" → WhatsApp), substring ("gram" → Instagram), initials ("gm" → Google Maps).
 * Then two forgiving kinds, only for 3+ letters and always listed after every exact match:
 * - letters in order ("fce" → Facebook, "ytm" → YouTube Music): the first letter must start a
 *   word and the letters can't be spread too far apart;
 * - one typo (two from 8 letters): a swapped, missing, extra or wrong letter ("yuotube",
 *   "whatsap", "instagarm"), with the first letter right. Needs 4+ letters.
 * At most [MAX_FUZZY] forgiving results are shown, so a vague query never fills the list with guesses.
 * Matched letters are returned so the results can show why an app matched.
 */

const val RANK_PREFIX = 0
const val RANK_WORD = 1
const val RANK_SUBSTRING = 2
const val RANK_INITIALS = 3
const val RANK_IN_ORDER = 4
const val RANK_TYPO = 5

/** Forgiving (non-exact) results shown at most. */
const val MAX_FUZZY = 3

/** How an app's label matched: its [rank] and the label's matched character indices. */
data class AppMatch(val rank: Int, val highlight: List<Int>) {
    val fuzzy: Boolean get() = rank >= RANK_IN_ORDER
}

data class SearchHit(val app: AppEntry, val match: AppMatch)

/**
 * Ranked hits for [query]. Ties go to the app used most today, so the app you probably want is
 * first (and auto-selected). [fuzzy] = false keeps only exact kinds (the app pickers).
 */
fun searchHits(
    apps: List<AppEntry>,
    query: String,
    usageMs: Map<String, Long> = emptyMap(),
    fuzzy: Boolean = true,
): List<SearchHit> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val sorted = apps.mapNotNull { app -> matchApp(app.label, q, fuzzy)?.let { SearchHit(app, it) } }
        .sortedWith(compareBy<SearchHit> { it.match.rank }.thenByDescending { usageMs[it.app.packageName] ?: 0L })
    val exact = sorted.filterNot { it.match.fuzzy }
    return exact + sorted.filter { it.match.fuzzy }.take(MAX_FUZZY)
}

/** Apps matching [query], best first (see [searchHits]). */
fun searchApps(
    apps: List<AppEntry>,
    query: String,
    usageMs: Map<String, Long> = emptyMap(),
    fuzzy: Boolean = true,
): List<AppEntry> {
    if (query.isBlank()) return apps
    return searchHits(apps, query, usageMs, fuzzy).map { it.app }
}

/** Rank only (see [matchApp]); null = no match. [q] must be lowercase. */
fun matchRank(label: String, q: String, fuzzy: Boolean = true): Int? = matchApp(label, q, fuzzy)?.rank

/** How [label] matches the lowercase query [q], or null. */
fun matchApp(label: String, q: String, fuzzy: Boolean = true): AppMatch? {
    if (q.isEmpty()) return null
    val l = label.lowercase()
    // Lower-casing can change the length for a few scripts; then just skip highlighting.
    val canHighlight = l.length == label.length
    fun hit(rank: Int, indices: List<Int>) = AppMatch(rank, if (canHighlight) indices else emptyList())
    fun range(from: Int) = (from until from + q.length).toList()

    if (l.startsWith(q)) return hit(RANK_PREFIX, range(0))
    val starts = wordStarts(label, l)
    starts.firstOrNull { l.startsWith(q, it) }?.let { return hit(RANK_WORD, range(it)) }
    l.indexOf(q).takeIf { it >= 0 }?.let { return hit(RANK_SUBSTRING, range(it)) }
    if (q.length >= 2 && q.length <= starts.size && q.indices.all { l[starts[it]] == q[it] }) {
        return hit(RANK_INITIALS, starts.take(q.length))
    }
    if (!fuzzy || q.length < 3) return null
    inOrder(l, q, starts)?.let { return hit(RANK_IN_ORDER, it) }
    if (q.length >= 4 && hasTypoMatch(l, q, starts)) return AppMatch(RANK_TYPO, emptyList())
    return null
}

private fun isSeparator(c: Char) = !c.isLetterOrDigit()

/** Where words start: after a separator, or a capital after a small letter ("WhatsApp" → 0, 5). */
private fun wordStarts(label: String, l: String): List<Int> = l.indices.filter { i ->
    !isSeparator(l[i]) && (
        i == 0 || isSeparator(l[i - 1]) ||
            (label.length == l.length && label[i].isUpperCase() && label[i - 1].isLowerCase())
        )
}

/**
 * The query's letters in order, starting at a word start, spread over at most
 * max(3 × length, length + 4) characters. Returns the matched indices.
 */
private fun inOrder(l: String, q: String, starts: List<Int>): List<Int>? {
    val maxSpan = maxOf(q.length * 3, q.length + 4)
    for (s in starts) {
        if (l[s] != q[0]) continue
        val found = ArrayList<Int>(q.length).apply { add(s) }
        var i = s + 1
        for (k in 1 until q.length) {
            while (i < l.length && l[i] != q[k]) i++
            if (i >= l.length) break
            found += i
            i++
        }
        if (found.size == q.length && found.last() - s + 1 <= maxSpan) return found
    }
    return null
}

/** A word (or the rest of the label from a word start) within one typo of [q], same first letter. */
private fun hasTypoMatch(l: String, q: String, starts: List<Int>): Boolean {
    val allowed = if (q.length >= 8) 2 else 1
    for (s in starts) {
        if (l[s] != q[0]) continue
        for (len in (q.length - allowed)..(q.length + allowed)) {
            if (len < 1 || s + len > l.length) continue
            if (typoDistance(q, l.substring(s, s + len)) <= allowed) return true
        }
    }
    return false
}

/** Optimal string alignment distance: insert, delete, substitute, swap two neighbours. */
fun typoDistance(a: String, b: String): Int {
    val d = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) d[i][0] = i
    for (j in 0..b.length) d[0][j] = j
    for (i in 1..a.length) {
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, d[i - 2][j - 2] + 1)
            d[i][j] = v
        }
    }
    return d[a.length][b.length]
}
