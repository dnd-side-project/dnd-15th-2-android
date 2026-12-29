package com.qello.data.device

import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

data class DeviceSettings(
    private val zoneId: ZoneId,
    private val deviceLocale: Locale,
) {
    val timezone: String
        get() = zoneId.id

    // 온도 단위나 달력 같은 지역별 환경설정이 붙으면 서버의 35자 제한을 넘을 수 있어 뺀다.
    val locale: String
        get() = deviceLocale.stripExtensions().toLanguageTag()

    // es-419(중남미)처럼 국가가 아닌 지역이 설정된 기기도 가입할 수 있어야 한다.
    val countryCode: String
        get() = deviceLocale.country.takeIf { it in Locale.getISOCountries() } ?: DEFAULT_COUNTRY_CODE

    private companion object {
        const val DEFAULT_COUNTRY_CODE = "KR"
    }
}

class DeviceSettingsProvider @Inject constructor() {
    fun get(): DeviceSettings = DeviceSettings(ZoneId.systemDefault(), Locale.getDefault())
}
