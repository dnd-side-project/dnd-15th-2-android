package com.qello.data.repository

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
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class UserAccountRepositoryImplTest {
    @Test
    fun `가입 요청 본문에 만 14세 이상 확인 값을 약관 동의와 따로 담는다`() = runTest {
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

        UserAccountRepositoryImpl(
            userPreferencesDataSource = preferences,
            authDataSource = AuthDataSourceImpl(client),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        ).createAccount(
            nickname = "켈로",
            agreements = listOf(TermsAgreement(TermsType.SERVICE, "v1")),
            ageOver14Confirmed = true,
        ).first()

        val json = Json.parseToJsonElement(body).jsonObject
        assertEquals(JsonPrimitive(true), json["ageOver14Confirmed"])
        assertEquals(1, json.getValue("agreements").jsonArray.size)
    }
}
