package com.example

import com.example.data.local.GuestProjectEntity
import com.example.data.model.ProjectSource
import com.example.data.model.ProjectType
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TtvavLocalizationAndModelTest {

    @Test
    fun defaultLanguageIsBengali() {
        assertEquals(AppLanguage.BN, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.BN, AppLanguage.fromCode("UNKNOWN"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.BANGLISH, AppLanguage.fromCode("BANGLISH"))
    }

    @Test
    fun allThreeLanguagesHaveDistinctNaturalTranslations() {
        val bn = stringsFor(AppLanguage.BN)
        val en = stringsFor(AppLanguage.EN)
        val banglish = stringsFor(AppLanguage.BANGLISH)

        // Ensure Banglish is NOT plain English copy!
        assertNotEquals(en.login, banglish.login)
        assertNotEquals(en.createAccount, banglish.createAccount)
        assertNotEquals(en.generateStoryBtn, banglish.generateStoryBtn)
        assertNotEquals(en.generateVoiceBtn, banglish.generateVoiceBtn)
        assertNotEquals(en.generateVideoBtn, banglish.generateVideoBtn)
        assertNotEquals(en.myCreationsTitle, banglish.myCreationsTitle)
        assertNotEquals(en.continueAsGuest, banglish.continueAsGuest)

        // Ensure Bengali contains actual Bengali Unicode script
        assertTrue(bn.login.any { it in '\u0980'..'\u09FF' })
        assertTrue(bn.createAccount.any { it in '\u0980'..'\u09FF' })
        assertTrue(bn.generateStoryBtn.any { it in '\u0980'..'\u09FF' })
        assertTrue(bn.generateVoiceBtn.any { it in '\u0980'..'\u09FF' })
        assertTrue(bn.generateVideoBtn.any { it in '\u0980'..'\u09FF' })
        assertTrue(bn.myCreationsTitle.any { it in '\u0980'..'\u09FF' })

        // Verify expected key phrases
        assertEquals("লগইন", bn.login)
        assertEquals("Login", en.login)
        assertEquals("Login Koro", banglish.login)
        assertEquals("Golpo Toiri Koro", banglish.generateStoryBtn)
        assertEquals("Voice Toiri Koro", banglish.voiceScreenTitle)
        assertEquals("Video Toiri Koro", banglish.generateVideoBtn)
        assertEquals("Amar Toiri Kora Content", banglish.myCreationsTitle)
    }

    @Test
    fun safeEnumParsingFallsBackGracefully() {
        assertEquals(ProjectType.STORY, ProjectType.fromRaw("UNKNOWN_TYPE"))
        assertEquals(ProjectType.VOICE, ProjectType.fromRaw("voice"))
        assertEquals(ProjectType.VIDEO, ProjectType.fromRaw("VIDEO"))
        assertEquals(ProjectSource.CLOUD, ProjectSource.fromRaw("CORRUPTED"))
        assertEquals(ProjectSource.MIGRATED_GUEST, ProjectSource.fromRaw("MIGRATED_GUEST"))
    }

    @Test
    fun guestEntityRoundTripsScenesAndBounds() {
        val entity = GuestProjectEntity.fromCreation(
            title = "Test Video",
            type = ProjectType.VIDEO,
            language = AppLanguage.BANGLISH,
            prompt = "Kind boy helps deer",
            content = "Full script",
            scenePrompts = listOf("Scene A", "Scene B", "Scene C")
        )
        val display = entity.toDisplayCreation()
        assertEquals("Test Video", display.title)
        assertEquals(ProjectType.VIDEO, display.type)
        assertEquals(AppLanguage.BANGLISH, display.language)
        assertEquals(3, display.scenePrompts.size)
        assertTrue(display.isGuestLocal)
    }
}
