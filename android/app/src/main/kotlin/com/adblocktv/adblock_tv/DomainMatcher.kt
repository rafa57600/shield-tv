package com.adblocktv.adblock_tv

class DomainMatcher(blockedRules: Set<String>, allowedRules: Set<String> = emptySet()) {
    @Volatile private var blocked = blockedRules
    @Volatile private var allowed = allowedRules

    fun replace(blockedRules: Set<String>, allowedRules: Set<String>) {
        blocked = blockedRules
        allowed = allowedRules
    }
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
