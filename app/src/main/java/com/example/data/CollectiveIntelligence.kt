package com.example.data

import kotlin.math.roundToInt

enum class ReporterTier {
    TRUSTED_SENTINEL,
    NEUTRAL,
    DISPUTED,
    ABUSIVE_REPORTER
}

enum class CollectiveVerdict {
    SAFE,
    ADVISORY,
    COLLECTIVE_QUARANTINE
}

data class ReporterCredibilitySummary(
    val pubkey: String,
    val score: Int,
    val tier: ReporterTier,
    val totalReports: Int,
    val confirmedCount: Int,
    val disputedCount: Int,
    val trustVotes: Int,
    val abusiveFlagVotes: Int,
    val isBrigading: Boolean
)

data class TargetConsensusSummary(
    val targetKey: String,
    val targetType: String,
    val displayName: String,
    val targetRef: String,
    val verdict: CollectiveVerdict,
    val weightedScore: Double,
    val reportCount: Int,
    val confirmCount: Int,
    val disputeCount: Int,
    val brigadeWarning: Boolean,
    val topReason: String,
    val latestAt: Long,
    val reports: List<NetworkReportEntity>
)

data class CollectiveSnapshot(
    val targetsByKey: Map<String, TargetConsensusSummary> = emptyMap(),
    val reportersByPubkey: Map<String, ReporterCredibilitySummary> = emptyMap(),
    val rankedTargets: List<TargetConsensusSummary> = emptyList(),
    val rankedReporters: List<ReporterCredibilitySummary> = emptyList()
) {
    fun verdictFor(targetKey: String): TargetConsensusSummary? = targetsByKey[targetKey]
    fun reporterFor(pubkey: String): ReporterCredibilitySummary? = reportersByPubkey[pubkey]
    fun isSafetyFlagged(targetKey: String): Boolean {
        val summary = targetsByKey[targetKey] ?: return false
        return summary.verdict == CollectiveVerdict.COLLECTIVE_QUARANTINE ||
            (summary.verdict == CollectiveVerdict.ADVISORY &&
                (summary.topReason.contains("nsfw", ignoreCase = true) ||
                    summary.topReason.contains("explicit", ignoreCase = true) ||
                    summary.topReason.contains("violence", ignoreCase = true) ||
                    summary.topReason.contains("gore", ignoreCase = true) ||
                    summary.topReason.contains("graphic", ignoreCase = true)))
    }
}

/**
 * Independent decentralized anti-sabotage and spam consensus engine.
 * Operates purely on signed peer reports (NIP-56 kind 1984) and community verification/audit
 * votes (NIP-32 kind 1985), with zero dependency on any central authority or controlling group.
 */
object CollectiveIntelligence {
    const val VOTE_CONFIRM_REPORT = "CONFIRM"
    const val VOTE_DISPUTE_REPORT = "DISPUTE"
    const val VOTE_TRUST_REPORTER = "TRUST"
    const val VOTE_FLAG_ABUSIVE = "FLAG_ABUSIVE"

    fun analyze(
        reports: List<NetworkReportEntity>,
        auditVotes: List<CommunityAuditVoteEntity>
    ): CollectiveSnapshot {
        if (reports.isEmpty() && auditVotes.isEmpty()) return CollectiveSnapshot()

        val reportVotesByTarget = auditVotes
            .filter { it.subjectType == "REPORT" }
            .groupBy { it.subjectKey }
        val reporterVotesByPubkey = auditVotes
            .filter { it.subjectType == "REPORTER" }
            .groupBy { it.subjectKey }

        // First pass: detect burst/brigading per reporter (>= 4 distinct reports inside 15 minutes)
        val reportsByReporter = reports.groupBy { it.reporterPubkey }
        val brigadingReporters = mutableSetOf<String>()
        reportsByReporter.forEach { (reporter, repList) ->
            val sortedTimes = repList.map { it.createdAt }.sorted()
            var startIdx = 0
            for (endIdx in sortedTimes.indices) {
                while (sortedTimes[endIdx] - sortedTimes[startIdx] > 900L) {
                    startIdx++
                }
                if (endIdx - startIdx + 1 >= 4) {
                    brigadingReporters.add(reporter)
                    break
                }
            }
        }

        // Compute outcome counts for each target to feed reporter credibility
        val reportsByTarget = reports.groupBy { it.targetKey }
        val targetConfirmCounts = mutableMapOf<String, Int>()
        val targetDisputeCounts = mutableMapOf<String, Int>()
        reportsByTarget.forEach { (targetKey, targetReports) ->
            val directVotes = reportVotesByTarget[targetKey].orEmpty()
            val reportIdVotes = targetReports.flatMap { r -> reportVotesByTarget[r.reportId].orEmpty() }
            val combined = (directVotes + reportIdVotes).distinctBy { it.voteId }
            targetConfirmCounts[targetKey] = combined.count { it.voteType == VOTE_CONFIRM_REPORT }
            targetDisputeCounts[targetKey] = combined.count { it.voteType == VOTE_DISPUTE_REPORT }
        }

        val allReporters = (reportsByReporter.keys + reporterVotesByPubkey.keys).distinct()
        val reportersMap = allReporters.associateWith { pubkey ->
            val repList = reportsByReporter[pubkey].orEmpty()
            val votes = reporterVotesByPubkey[pubkey].orEmpty()
            val confirmed = repList.count { (targetConfirmCounts[it.targetKey] ?: 0) > (targetDisputeCounts[it.targetKey] ?: 0) }
            val disputed = repList.count { (targetDisputeCounts[it.targetKey] ?: 0) > (targetConfirmCounts[it.targetKey] ?: 0) }
            val trustVotes = votes.count { it.voteType == VOTE_TRUST_REPORTER }
            val abusiveVotes = votes.count { it.voteType == VOTE_FLAG_ABUSIVE }
            val isBrigading = pubkey in brigadingReporters

            var rawScore = 55.0
            rawScore += confirmed * 12.0
            rawScore -= disputed * 16.0
            rawScore += trustVotes * 8.0
            rawScore -= abusiveVotes * 14.0
            if (isBrigading) rawScore -= 22.0
            val score = rawScore.roundToInt().coerceIn(0, 100)

            val tier = when {
                score < 30 || (abusiveVotes >= 2 && trustVotes == 0) -> ReporterTier.ABUSIVE_REPORTER
                score < 48 || isBrigading || disputed > confirmed + 1 -> ReporterTier.DISPUTED
                score >= 72 && (confirmed + trustVotes) >= 2 -> ReporterTier.TRUSTED_SENTINEL
                else -> ReporterTier.NEUTRAL
            }

            ReporterCredibilitySummary(
                pubkey = pubkey,
                score = score,
                tier = tier,
                totalReports = repList.size,
                confirmedCount = confirmed,
                disputedCount = disputed,
                trustVotes = trustVotes,
                abusiveFlagVotes = abusiveVotes,
                isBrigading = isBrigading
            )
        }

        // Second pass: compute target verdict with anti-brigade burst dampening
        val targetsMap = reportsByTarget.mapValues { (targetKey, rawReports) ->
            // Deduplicate per reporter per target (1 actor cannot spam 10 reports against 1 victim)
            val uniqueReports = rawReports
                .sortedByDescending { it.createdAt }
                .distinctBy { it.reporterPubkey }

            val lowRepCount = uniqueReports.count {
                val summary = reportersMap[it.reporterPubkey]
                summary != null && (summary.tier == ReporterTier.ABUSIVE_REPORTER || summary.isBrigading)
            }
            val sortedTimes = uniqueReports.map { it.createdAt }.sorted()
            val hasTightCluster = sortedTimes.size >= 3 && (sortedTimes.last() - sortedTimes.first() <= 300L)
            val brigadeWarning = lowRepCount >= 2 || (hasTightCluster && lowRepCount >= 1)

            var weightedScore = 0.0
            var trustedOrNeutralActors = 0
            uniqueReports.forEach { report ->
                val repSummary = reportersMap[report.reporterPubkey]
                val baseWeight = when (repSummary?.tier) {
                    ReporterTier.TRUSTED_SENTINEL -> 1.45
                    ReporterTier.NEUTRAL -> 1.0
                    ReporterTier.DISPUTED -> 0.45
                    ReporterTier.ABUSIVE_REPORTER -> 0.12
                    null -> 0.85
                }
                val categoryWeight = when (report.category.lowercase()) {
                    "explicit", "nsfw", "violence", "gore", "graphic" -> 1.35
                    "malware", "impersonation", "scam", "phishing" -> 1.15
                    "spam" -> 1.0
                    else -> 0.9
                }
                val burstFactor = if (brigadeWarning && repSummary?.tier != ReporterTier.TRUSTED_SENTINEL) 0.4 else 1.0
                weightedScore += baseWeight * categoryWeight * burstFactor
                if (repSummary?.tier != ReporterTier.ABUSIVE_REPORTER) {
                    trustedOrNeutralActors++
                }
            }

            val combinedVotes = (reportVotesByTarget[targetKey].orEmpty() +
                uniqueReports.flatMap { reportVotesByTarget[it.reportId].orEmpty() })
                .distinctBy { it.voteId }
            val confirms = combinedVotes.count { it.voteType == VOTE_CONFIRM_REPORT }
            val disputes = combinedVotes.count { it.voteType == VOTE_DISPUTE_REPORT }

            combinedVotes.forEach { vote ->
                val voterRep = reportersMap[vote.voterPubkey]?.score ?: 55
                val voterWeight = (voterRep / 55.0).coerceIn(0.25, 1.5) * vote.weight
                if (vote.voteType == VOTE_CONFIRM_REPORT) {
                    weightedScore += 0.95 * voterWeight
                } else if (vote.voteType == VOTE_DISPUTE_REPORT) {
                    weightedScore -= 1.3 * voterWeight
                }
            }

            val verdict = when {
                weightedScore >= 2.15 && (trustedOrNeutralActors >= 2 || confirms >= 2) -> CollectiveVerdict.COLLECTIVE_QUARANTINE
                weightedScore >= 0.85 -> CollectiveVerdict.ADVISORY
                else -> CollectiveVerdict.SAFE
            }

            val primary = uniqueReports.first()
            val topReason = uniqueReports
                .map { it.reason.ifBlank { it.category } }
                .firstOrNull { it.isNotBlank() }
                ?: primary.category

            TargetConsensusSummary(
                targetKey = targetKey,
                targetType = primary.targetType,
                displayName = primary.targetDisplayName.ifBlank { primary.targetRef.take(14) },
                targetRef = primary.targetRef,
                verdict = verdict,
                weightedScore = weightedScore.coerceAtLeast(0.0),
                reportCount = uniqueReports.size,
                confirmCount = confirms,
                disputeCount = disputes,
                brigadeWarning = brigadeWarning,
                topReason = topReason,
                latestAt = uniqueReports.maxOfOrNull { it.createdAt } ?: 0L,
                reports = uniqueReports
            )
        }

        val rankedTargets = targetsMap.values.sortedWith(
            compareByDescending<TargetConsensusSummary> { it.verdict.ordinal }
                .thenByDescending { it.weightedScore }
                .thenByDescending { it.latestAt }
        )

        val rankedReporters = reportersMap.values.sortedWith(
            compareByDescending<ReporterCredibilitySummary> { it.totalReports + it.trustVotes + it.abusiveFlagVotes }
                .thenByDescending { it.score }
        )

        return CollectiveSnapshot(
            targetsByKey = targetsMap,
            reportersByPubkey = reportersMap,
            rankedTargets = rankedTargets,
            rankedReporters = rankedReporters
        )
    }
}
