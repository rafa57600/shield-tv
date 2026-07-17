package com.adblocktv.adblock_tv

class DomainMatcher(private val blocked: Set<String>, private val allowed: Set<String> = emptySet()) {
    fun isBlocked(host: String): Boolean {
        var candidate = host.trimEnd('.').lowercase()
        if (matches(allowed, candidate)) return false
        return matches(blocked, candidate)
    }

    private fun matches(rules: Set<String>, initial: String): Boolean {
        var candidate = initial
        while (candidate.contains('.')) {
            if (rules.contains(candidate)) return true
            candidate = candidate.substringAfter('.')
        }
        return rules.contains(candidate)
    }
}
