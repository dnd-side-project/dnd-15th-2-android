package com.qello.presentation.model

import com.qello.domain.model.TermsType

/**
 * 가입할 때 동의받는 항목. 모두 필수이고, 선언한 순서대로 화면에 보인다.
 *
 * @property termsType 상세 화면으로 볼 수 있는 약관. 약관 문서가 없는 확인 항목은 null이다.
 */
enum class AgreementItem(val termsType: TermsType?) {
    SERVICE(TermsType.SERVICE),
    PRIVACY(TermsType.PRIVACY),
    LOCATION(TermsType.LOCATION),
    AGE_OVER_14(null),
}
