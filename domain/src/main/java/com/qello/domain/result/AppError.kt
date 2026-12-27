package com.qello.domain.result

sealed class AppError(
    message: String?,
    cause: Throwable? = null,
) : Exception(message, cause) {
    /**
     * 서버가 응답한 실패. 공통 에러 JSON을 그대로 담는다.
     */
    class Server(
        val status: Int,
        val code: String?,
        val field: String?,
        val reason: String?,
        message: String?,
    ) : AppError(message)

    /** 서버 응답을 받지 못함 (연결 실패, 타임아웃) */
    class Network(cause: Throwable) : AppError(cause.message, cause)

    /** 응답은 받았지만 약속한 형식으로 읽을 수 없음 (필드 누락, 타입 불일치, JSON이 아닌 본문) */
    class InvalidResponse(cause: Throwable) : AppError(cause.message, cause)

    /** 기기 안에서 데이터를 읽거나 쓰지 못함 (사진 파일, 앱 저장소) */
    class Local(cause: Throwable) : AppError(cause.message, cause)
}
