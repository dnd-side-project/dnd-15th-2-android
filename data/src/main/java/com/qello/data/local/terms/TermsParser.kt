package com.qello.data.local.terms

import com.qello.domain.model.TermsSection

/**
 * 약관 원문 텍스트를 조항 단위로 나눈다.
 *
 * 파일 형식
 * - "## "로 시작하는 줄: 새 조항의 제목
 * - 빈 줄: 문단 구분. 여러 줄이 이어져도 하나로 본다. 문단 사이는 빈 줄 하나("\n\n")로 잇는다.
 * - 그 외 줄: 본문. 같은 문단 안의 줄바꿈은 그대로 둔다.
 *
 * 첫 제목 앞에 본문이 있으면 제목이 null인 조항이 된다. 제목만 있고 본문이 없는 조항은 본문이 빈 문자열이다.
 * 줄마다 앞뒤 공백을 지우고, 파일 맨 앞의 BOM은 무시한다.
 */
internal object TermsParser {
    private const val TITLE_PREFIX = "## "
    private const val BYTE_ORDER_MARK = "﻿"

    fun parse(text: String): List<TermsSection> {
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

        text.removePrefix(BYTE_ORDER_MARK).lineSequence().map { it.trim() }.forEach { line ->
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
