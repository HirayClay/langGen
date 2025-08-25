package com.felo.translation_processor

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class GenerateTranslations(
    val jsonPath: String // 指定 JSON 文件路径
)