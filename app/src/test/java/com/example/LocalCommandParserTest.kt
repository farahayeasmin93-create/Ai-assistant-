package com.example

import com.example.automation.LocalCommandParser
import com.example.model.AutomationCommandType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCommandParserTest {

    @Test
    fun `parses english and hindi scroll commands`() {
        val enDown = LocalCommandParser.parseDirectCommand("scroll down")
        assertNotNull(enDown)
        assertEquals(AutomationCommandType.SCROLL_SCREEN, enDown?.type)
        assertEquals("down", enDown?.parameters?.get("direction"))
        assertFalse(enDown?.requiresConfirmation ?: true)

        val hiUp = LocalCommandParser.parseDirectCommand("ऊपर स्क्रॉल करो")
        assertNotNull(hiUp)
        assertEquals(AutomationCommandType.SCROLL_SCREEN, hiUp?.type)
        assertEquals("up", hiUp?.parameters?.get("direction"))
    }

    @Test
    fun `parses app launching in english and hinglish`() {
        val yt = LocalCommandParser.parseDirectCommand("Open YouTube")
        assertNotNull(yt)
        assertEquals(AutomationCommandType.OPEN_APP, yt?.type)
        assertEquals("YouTube", yt?.parameters?.get("app_name"))

        val hiApp = LocalCommandParser.parseDirectCommand("WhatsApp kholo")
        assertNotNull(hiApp)
        assertEquals(AutomationCommandType.OPEN_APP, hiApp?.type)
        assertEquals("WhatsApp", hiApp?.parameters?.get("app_name"))
    }

    @Test
    fun `sensitive actions always require explicit user confirmation`() {
        val call = LocalCommandParser.parseDirectCommand("call 9876543210")
        assertNotNull(call)
        assertEquals(AutomationCommandType.INITIATE_CALL, call?.type)
        assertTrue(call?.requiresConfirmation == true)

        val sms = LocalCommandParser.parseDirectCommand("message 9876543210 Reaching in 10 mins")
        assertNotNull(sms)
        assertEquals(AutomationCommandType.DRAFT_MESSAGE, sms?.type)
        assertTrue(sms?.requiresConfirmation == true)

        val click = LocalCommandParser.parseDirectCommand("click Subscribe")
        assertNotNull(click)
        assertEquals(AutomationCommandType.CLICK_ELEMENT, click?.type)
        assertTrue(click?.requiresConfirmation == true)
    }

    @Test
    fun `open ended ai questions route to openai brain`() {
        val generalQuestion = LocalCommandParser.parseDirectCommand("Explain Kotlin Coroutines with a code example")
        assertNull(generalQuestion)
    }
}
