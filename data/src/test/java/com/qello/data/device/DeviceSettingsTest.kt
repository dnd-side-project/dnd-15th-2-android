package com.qello.data.device

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

class DeviceSettingsTest {
    @Test
    fun `기기의 시간대와 언어와 국가를 서버 형식으로 바꾼다`() {
        val korea = settings("ko-KR", "Asia/Seoul")
        assertEquals("Asia/Seoul", korea.timezone)
        assertEquals("ko-KR", korea.locale)
        assertEquals("KR", korea.countryCode)

        val us = settings("en-US", "America/New_York")
        assertEquals("America/New_York", us.timezone)
        assertEquals("en-US", us.locale)
        assertEquals("US", us.countryCode)
    }

    @Test
    fun `국가가 없거나 국가 코드가 아니면 KR을 쓴다`() {
        listOf("en", "es-419", "en-ZZ").forEach { tag ->
            assertEquals(tag, "KR", settings(tag).countryCode)
        }
    }

    @Test
    fun `지역별 환경설정은 언어 값에서 뺀다`() {
        val settings = settings("en-US-u-ca-gregory-fw-mon-mu-celsius")

        assertEquals("en-US", settings.locale)
        assertEquals("US", settings.countryCode)
    }

    private fun settings(languageTag: String, zoneId: String = "Asia/Seoul") =
        DeviceSettings(ZoneId.of(zoneId), Locale.forLanguageTag(languageTag))
}
