package com.qello.data.repository

import com.qello.data.device.DeviceSettings
import com.qello.data.device.DeviceSettingsProvider
import com.qello.data.local.datastore.UserPreferencesDataSource
import com.qello.data.remote.datasource.impl.AuthDataSourceImpl
import com.qello.domain.model.TermsAgreement
import com.qello.domain.model.TermsType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

class UserAccountRepositoryImplTest {
    @Test
    fun `가입 요청 본문에 만 14세 이상 확인 값을 약관 동의와 따로 담는다`() = runTest {
        val json = registerRequestBody()

        assertEquals(JsonPrimitive(true), json["ageOver14Confirmed"])
        assertEquals(1, json.getValue("agreements").jsonArray.size)
    }

    @Test
    fun `가입 요청 본문에 기기의 시간대와 언어와 국가를 담는다`() = runTest {
        val json = registerRequestBody(DeviceSettings(ZoneId.of("America/New_York"), Locale.US))

        assertEquals(JsonPrimitive("America/New_York"), json["timezone"])
        assertEquals(JsonPrimitive("en-US"), json["locale"])
        assertEquals(JsonPrimitive("US"), json["countryCode"])
        assertFalse("coarseRegionCode" in json)
    }

    private suspend fun TestScope.registerRequestBody(
        deviceSettings: DeviceSettings = DeviceSettings(ZoneId.of("Asia/Seoul"), Locale.KOREA),
    ): JsonObject {
        var body = ""
        val client = HttpClient(
            MockEngine { request ->
                body = request.body.toByteArray().decodeToString()
                respond(
                    content = """{"data":{"userId":1,"accessToken":"a","expiresIn":1,"deviceSecret":"s"}}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            },
        ) {
            install(ContentNegotiation) { json() }
        }
        val preferences = mockk<UserPreferencesDataSource>(relaxed = true)
        coEvery { preferences.getOrCreateInstallationId() } returns "installation"
        val deviceSettingsProvider = mockk<DeviceSettingsProvider>()
        every { deviceSettingsProvider.get() } returns deviceSettings

        UserAccountRepositoryImpl(
            userPreferencesDataSource = preferences,
            authDataSource = AuthDataSourceImpl(client),
            deviceSettingsProvider = deviceSettingsProvider,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        ).createAccount(
            nickname = "켈로",
            agreements = listOf(TermsAgreement(TermsType.SERVICE, "v1")),
            ageOver14Confirmed = true,
        ).first()

        return Json.parseToJsonElement(body).jsonObject
    }
}
