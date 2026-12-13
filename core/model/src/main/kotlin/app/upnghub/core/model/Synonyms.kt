package app.upnghub.core.model

/** Words students use for the same thing: shorthand, typos and Tok Pisin ("uis", "usis", "rejista"). */
data class SynonymGroup(val id: String, val terms: List<String>)

/**
 * Synonym expansion for offline search.
 *
 * FTS4's two query syntaxes disagree on how OR and AND bind, and Android's SQLite build doesn't
 * promise parentheses, so expansion never relies on OR. Instead every indexed item gets one tag
 * token per synonym group it mentions ([tagsFor]), and [ftsQuery] replaces a student's word or
 * phrase from a group with that group's tag. Words that aren't in any group stay prefix terms.
 * Every term therefore stays a plain implicit-AND query that both syntaxes read the same way.
 */
class SynonymDictionary(groups: List<SynonymGroup>) {
    private val termToGroup: Map<List<String>, String>
    private val groupTerms: Map<String, List<String>> = groups.associate { it.id to it.terms }
    private val longest: Int

    init {
        val map = mutableMapOf<List<String>, String>()
        groups.forEach { group ->
            group.terms.forEach { term ->
                val tokens = tokenize(term)
                if (tokens.isNotEmpty()) map.putIfAbsent(tokens, group.id)
            }
        }
        termToGroup = map
        longest = map.keys.maxOfOrNull { it.size } ?: 1
    }

    /** Tag tokens for every group that [text] mentions, for the search index's tags column. */
    fun tagsFor(text: String): Set<String> {
        val tokens = tokenize(text)
        val tags = mutableSetOf<String>()
        for (i in tokens.indices) {
            for (len in 1..minOf(longest, tokens.size - i)) {
                val phrase = tokens.subList(i, i + len)
                val group = termToGroup[phrase]
                    ?: if (len == 1) termToGroup[listOf(phrase[0].removeSuffix("s"))] else null
                if (group != null) tags += tagToken(group)
            }
        }
        return tags
    }

    /** Every term in the same group as [word], including the word itself. Empty if it's in none. */
    fun expand(word: String): List<String> =
        termToGroup[tokenize(word)]?.let { groupTerms[it] }.orEmpty()

    /**
     * Turns free text into a safe FTS4 query. Each word or known phrase becomes either a group tag
     * ("paswod" → the password group) or a prefix term ("regist" → regist*). Null when nothing
     * searchable is left.
     */
    fun ftsQuery(input: String): String? {
        val tokens = tokenize(input).take(MAX_TERMS)
        if (tokens.isEmpty()) return null
        val terms = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            var matched = 0
            for (len in minOf(longest, tokens.size - i) downTo 1) {
                val group = termToGroup[tokens.subList(i, i + len)] ?: continue
                terms += tagToken(group)
                matched = len
                break
            }
            if (matched == 0) {
                terms += "${tokens[i]}*"
                matched = 1
            }
            i += matched
        }
        return terms.distinct().joinToString(" ")
    }

    companion object {
        private const val MAX_TERMS = 8
        private val separators = Regex("""[^\p{L}\p{N}]+""")

        val EMPTY = SynonymDictionary(emptyList())

        fun tokenize(text: String): List<String> = text.lowercase().split(separators).filter { it.isNotBlank() }

        /** A single FTS token (letters and digits only) that no real word collides with. */
        fun tagToken(groupId: String): String = "zsyn" + groupId.lowercase().filter { it.isLetterOrDigit() }
    }
}
