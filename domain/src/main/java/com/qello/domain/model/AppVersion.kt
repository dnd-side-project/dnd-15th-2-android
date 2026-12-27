package com.qello.domain.model

/** major.minor.patch 형식의 앱 버전. 자리별 정수로 비교한다. */
data class AppVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val VERSION_REGEX = Regex("""(\d+)\.(\d+)\.(\d+)""")

        fun parseOrNull(value: String): AppVersion? {
            val (major, minor, patch) = VERSION_REGEX.matchEntire(value)?.destructured ?: return null
            return AppVersion(
                major = major.toIntOrNull() ?: return null,
                minor = minor.toIntOrNull() ?: return null,
                patch = patch.toIntOrNull() ?: return null,
            )
        }
    }
}
