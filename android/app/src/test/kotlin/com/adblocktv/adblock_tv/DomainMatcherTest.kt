package com.adblocktv.adblock_tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainMatcherTest {
    @Test fun matchesExactAndSubdomainButNotLookalike() {
        val matcher = DomainMatcher(setOf("example.com"))
        assertTrue(matcher.isBlocked("example.com"))
        assertTrue(matcher.isBlocked("cdn.example.com."))
        assertFalse(matcher.isBlocked("badexample.com"))
    }

    @Test fun allowlistWins() {
        val matcher = DomainMatcher(setOf("example.com"), setOf("safe.example.com"))
        assertFalse(matcher.isBlocked("safe.example.com"))
        assertTrue(matcher.isBlocked("ads.example.com"))
    }
}
