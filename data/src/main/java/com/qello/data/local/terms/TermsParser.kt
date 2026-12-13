package com.qello.data.local.terms

import com.qello.domain.model.TermsSection
import java.time.LocalDate

internal data class ParsedTerms(
    val version: String,
    val effectiveDate: LocalDate,
    val sections: List<TermsSection>,
)

/**
 * 약관 원문 텍스트에서 버전과 시행일을 읽고, 본문을 조항 단위로 나눈다.
 *
 * 파일 형식
 * - 첫 빈 줄 전까지: "version: 버전", "effectiveDate: 2026-12-10". 둘 다 반드시 있어야 한다.
 *   version은 서버에 설정된 현재 약관 버전과 같아야 가입할 수 있다.
 * - "## "로 시작하는 줄: 새 조항의 제목
 * - 빈 줄: 문단 구분. 여러 줄이 이어져도 하나로 본다. 문단 사이는 빈 줄 하나("\n\n")로 잇는다.
 * - 그 외 줄: 본문. 같은 문단 안의 줄바꿈은 그대로 둔다.
 *
 * 첫 제목 앞에 본문이 있으면 제목이 null인 조항이 된다. 제목만 있고 본문이 없는 조항은 본문이 빈 문자열이다.
 * 줄마다 앞뒤 공백을 지우고, 파일 맨 앞의 BOM은 무시한다.
 */
internal object TermsParser {
    private const val VERSION_PREFIX = "version:"
    private const val EFFECTIVE_DATE_PREFIX = "effectiveDate:"
    private const val TITLE_PREFIX = "## "
    private const val BYTE_ORDER_MARK = "﻿"

    fun parse(text: String): ParsedTerms {
        val lines = text.removePrefix(BYTE_ORDER_MARK).lines().map { it.trim() }
        val header = lines.takeWhile { it.isNotEmpty() }

        return ParsedTerms(
            version = header.valueOf(VERSION_PREFIX),
            effectiveDate = LocalDate.parse(header.valueOf(EFFECTIVE_DATE_PREFIX)),
            sections = parseSections(lines.drop(header.size)),
        )
    }

    private fun List<String>.valueOf(prefix: String): String =
        firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix)?.trim()?.takeIf { it.isNotEmpty() }
            ?: error("약관 파일 맨 위에 '$prefix' 값이 없다")

    private fun parseSections(lines: List<String>): List<TermsSection> {
        val sections = mutableListOf<TermsSection>()
        val paragraphs = mutableListOf<String>()
        val paragraphLines = mutableListOf<String>()
        var title: String? = null

        fun closeParagraph() {
            if (paragraphLines.isEmpty()) return
            paragraphs += paragraphLines.joinToString(separator = "\n")
            paragraphLines.clear()
        }

        fun closeSection() {
            closeParagraph()
            if (title != null || paragraphs.isNotEmpty()) {
                sections += TermsSection(title = title, body = paragraphs.joinToString(separator = "\n\n"))
            }
            paragraphs.clear()
        }

        lines.forEach { line ->
            when {
                line.startsWith(TITLE_PREFIX) -> {
                    closeSection()
                    title = line.removePrefix(TITLE_PREFIX).trim()
                }

                line.isEmpty() -> closeParagraph()

                else -> paragraphLines += line
            }
        }
        closeSection()

        return sections
    }
}
