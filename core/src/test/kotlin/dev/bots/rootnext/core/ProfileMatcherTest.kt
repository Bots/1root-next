package dev.bots.rootnext.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ProfileMatcherTest {

    private val catalog = ProfileCatalog(
        profiles = listOf(
            Profile(
                id = "S948BXXU7ZZLF",
                release = "6.12.69-android16-6-p79489ee-abogkiS948BXXU7ZZLF-4k",
                models = listOf("SM-S948B", "S948B"),
                verified = true,
                methods = listOf("98260", "99491"),
            ),
            Profile(
                id = "S942USQU7ZZLF",
                release = "6.12.69-android16-6-p79489ee-abogkiS942USQU7ZZLF-4k",
                models = listOf("SM-S942U", "S942U"),
                verified = true,
                methods = listOf("98260", "99491"),
            ),
            Profile(
                id = "SM-A556E",
                release = "6.1.162-android14-11",
                models = listOf("SM-A556E", "A556E"),
                verified = true,
                methods = listOf("98260", "99491"),
            ),
            Profile(
                id = "S926BXXSJEZK1",
                release = "6.1.162-android14-11",
                models = listOf("SM-S926B", "S926B"),
                verified = true,
                methods = listOf("98260", "99491"),
            ),
        ),
    )

    private val matcher = ProfileMatcher(catalog)

    @Test
    fun exactSingleReleaseMatches() {
        val result = matcher.match(
            "6.12.69-android16-6-p79489ee-abogkiS948BXXU7ZZLF-4k",
            "SM-S948U",
            "s948",
        )
        val match = assertIs<MatchResult.Match>(result)
        assertEquals("S948BXXU7ZZLF", match.profile.id)
        assertEquals("exact release", match.reason)
    }

    @Test
    fun sharedReleaseTieBreaksOnModel() {
        val result = matcher.match("6.1.162-android14-11", "SM-S926B", "s926b")
        val match = assertIs<MatchResult.Match>(result)
        assertEquals("S926BXXSJEZK1", match.profile.id)
        assertEquals("release + model tie-break", match.reason)
    }

    @Test
    fun sharedReleaseTieBreaksOnSecondModel() {
        val result = matcher.match("6.1.162-android14-11", "SM-A556E", "a55x")
        val match = assertIs<MatchResult.Match>(result)
        assertEquals("SM-A556E", match.profile.id)
    }

    @Test
    fun sharedReleaseWithoutModelIsAmbiguous() {
        val result = matcher.match("6.1.162-android14-11", null, null)
        val ambiguous = assertIs<MatchResult.Ambiguous>(result)
        assertEquals(2, ambiguous.candidates.size)
        assertTrue(ambiguous.reason.contains("shared"))
    }

    @Test
    fun unknownReleaseIsNoMatch() {
        val result = matcher.match("6.99.0-unknown", "SM-S948U", "s948")
        assertIs<MatchResult.NoMatch>(result)
    }

    @Test
    fun emptyReleaseIsNoMatch() {
        assertIs<MatchResult.NoMatch>(matcher.match("  ", "SM-S948U", null))
    }

    @Test
    fun catalogCodecRoundTrip() {
        val encoded = ProfileCatalogCodec.encode(catalog)
        val decoded = ProfileCatalogCodec.decode(encoded)
        assertEquals(catalog, decoded)
    }
}
