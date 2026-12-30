package com.hydrotrack.app.update

object VersionComparator {

    fun normalize(version: String): String {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .trim()
    }

    fun compare(left: String, right: String): Int {
        val leftParts = parseParts(normalize(left))
        val rightParts = parseParts(normalize(right))

        val maxCoreLength = maxOf(leftParts.core.size, rightParts.core.size)
        for (i in 0 until maxCoreLength) {
            val l = leftParts.core.getOrElse(i) { 0 }
            val r = rightParts.core.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }

        val leftPre = leftParts.preRelease
        val rightPre = rightParts.preRelease
        return when {
            leftPre == null && rightPre == null -> 0
            leftPre == null -> 1
            rightPre == null -> -1
            else -> comparePreRelease(leftPre, rightPre)
        }
    }

    fun isNewer(candidateVersion: String, currentVersion: String): Boolean {
        return compare(candidateVersion, currentVersion) > 0
    }

    private fun parseParts(normalized: String): ParsedVersion {
        val withoutBuild = normalized.substringBefore('+')
        val dashIndex = withoutBuild.indexOf('-')
        val coreRaw = if (dashIndex >= 0) withoutBuild.substring(0, dashIndex) else withoutBuild
        val preRaw = if (dashIndex >= 0) {
            withoutBuild.substring(dashIndex + 1).takeIf { it.isNotBlank() }
        } else {
            null
        }
        val core = if (coreRaw.isBlank()) {
            listOf(0)
        } else {
            coreRaw.split('.').map { segment -> segment.trim().toIntOrNull() ?: 0 }
        }
        return ParsedVersion(core = core, preRelease = preRaw)
    }

    private fun comparePreRelease(left: String, right: String): Int {
        val leftIds = left.split('.')
        val rightIds = right.split('.')
        val minLen = minOf(leftIds.size, rightIds.size)
        for (i in 0 until minLen) {
            val l = leftIds[i]
            val r = rightIds[i]
            val lNum = l.toIntOrNull()
            val rNum = r.toIntOrNull()
            val cmp = when {
                lNum != null && rNum != null -> lNum.compareTo(rNum)
                lNum != null -> -1
                rNum != null -> 1
                else -> l.compareTo(r)
            }
            if (cmp != 0) return cmp
        }
        return leftIds.size.compareTo(rightIds.size)
    }

    private data class ParsedVersion(
        val core: List<Int>,
        val preRelease: String?
    )
}
