package app.upnghub.core.model

/** A step-by-step decision tree for one common problem (Tier 0 self-service). */
data class Troubleshooter(
    val id: String,
    val title: String,
    val summary: String,
    /** The service status entry this tree is about, if any. */
    val serviceId: String?,
    /** The task group it belongs to, shown on that group's page. */
    val topic: String?,
    val startNodeId: String,
    val nodes: List<TroubleshooterNode>,
    val order: Int = 0,
) {
    private val byId = nodes.associateBy { it.id }

    fun node(id: String): TroubleshooterNode? = byId[id]

    /** Category used when a student is still stuck after a guide that didn't help. */
    val fallbackCategory: String get() = topic ?: OTHER_CATEGORY

    companion object {
        const val OTHER_CATEGORY = "other"
    }
}

data class TroubleshooterNode(
    val id: String,
    val question: String,
    /** Plain-text explanation shown under the question. */
    val detail: String,
    val options: List<TroubleshooterOption>,
)

data class TroubleshooterOption(val label: String, val target: OptionTarget)

sealed interface OptionTarget {
    data class Next(val nodeId: String) : OptionTarget

    /** The fix is in this guide. */
    data class Guide(val slug: String) : OptionTarget

    /** Self-service is exhausted: prepare a help request in this category (a topic slug or "other"). */
    data class Escalate(val issueCategory: String) : OptionTarget
}

sealed interface TroubleshooterOutcome {
    data class Resolved(val guideSlug: String) : TroubleshooterOutcome
    data class StillStuck(val issueCategory: String) : TroubleshooterOutcome
}

/** One answered question, kept so the help request can say what was already tried. */
data class TroubleshooterStep(val nodeId: String, val question: String, val answer: String)

/**
 * An immutable walk through a [Troubleshooter]. Every action returns a new run, which makes the
 * wizard trivial to test and to restore after process death.
 */
data class TroubleshooterRun(
    val tree: Troubleshooter,
    val history: List<TroubleshooterStep> = emptyList(),
    val currentNodeId: String = tree.startNodeId,
    val outcome: TroubleshooterOutcome? = null,
) {
    /** The question on screen, or null once the run has an [outcome]. */
    val currentNode: TroubleshooterNode? get() = if (outcome == null) tree.node(currentNodeId) else null

    val canGoBack: Boolean get() = history.isNotEmpty() || outcome != null

    /** Answers the current question with option [index]. Invalid indexes change nothing. */
    fun choose(index: Int): TroubleshooterRun {
        val node = currentNode ?: return this
        val option = node.options.getOrNull(index) ?: return this
        val steps = history + TroubleshooterStep(node.id, node.question, option.label)
        return when (val target = option.target) {
            is OptionTarget.Next ->
                if (tree.node(target.nodeId) == null) {
                    // A broken reference in downloaded content: escalate rather than strand the student.
                    copy(history = steps, outcome = TroubleshooterOutcome.StillStuck(tree.fallbackCategory))
                } else {
                    copy(history = steps, currentNodeId = target.nodeId)
                }
            is OptionTarget.Guide -> copy(history = steps, outcome = TroubleshooterOutcome.Resolved(target.slug))
            is OptionTarget.Escalate -> copy(history = steps, outcome = TroubleshooterOutcome.StillStuck(target.issueCategory))
        }
    }

    /** Undoes the last answer, including one that ended the run. */
    fun back(): TroubleshooterRun {
        val last = history.lastOrNull() ?: return copy(outcome = null)
        return copy(history = history.dropLast(1), currentNodeId = last.nodeId, outcome = null)
    }

    /** The student read the suggested guide and it didn't solve the problem. */
    fun notSolved(): TroubleshooterRun =
        if (outcome is TroubleshooterOutcome.Resolved) {
            copy(outcome = TroubleshooterOutcome.StillStuck(tree.fallbackCategory))
        } else {
            this
        }

    fun restart(): TroubleshooterRun = TroubleshooterRun(tree)

    /** 0 to 1: answered questions over answered plus the longest possible remaining path. */
    val progress: Float
        get() {
            if (outcome != null) return 1f
            val done = history.size
            val remaining = longestPath(currentNodeId, mutableSetOf())
            return if (done + remaining == 0) 0f else done.toFloat() / (done + remaining)
        }

    /** "Question → Answer" lines for the help request. */
    fun pathSummary(): List<String> = history.map { "${it.question} → ${it.answer}" }

    private fun longestPath(nodeId: String, visiting: MutableSet<String>): Int {
        val node = tree.node(nodeId) ?: return 0
        if (!visiting.add(nodeId)) return 0 // loops are rejected by the build script; guard anyway
        val deepest = node.options.maxOfOrNull { option ->
            (option.target as? OptionTarget.Next)?.let { longestPath(it.nodeId, visiting) } ?: 0
        } ?: 0
        visiting.remove(nodeId)
        return 1 + deepest
    }
}
