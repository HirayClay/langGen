package com.felo.translation_processor

import com.google.auto.service.AutoService
import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import org.json.JSONObject
import java.io.File
import javax.annotation.processing.*
import javax.lang.model.SourceVersion
import javax.lang.model.element.TypeElement

@AutoService(Processor::class)
@SupportedSourceVersion(SourceVersion.RELEASE_11)
@SupportedAnnotationTypes("com.felo.translation_processor.GenerateTranslations")
class TranslationProcessor : AbstractProcessor() {

    override fun process(annotations: MutableSet<out TypeElement>, roundEnv: RoundEnvironment): Boolean {
        if (annotations.isEmpty()) return false

        roundEnv.getElementsAnnotatedWith(GenerateTranslations::class.java).forEach { element ->
            val annotation = element.getAnnotation(GenerateTranslations::class.java)
            val jsonFile = File(annotation.jsonPath)

            if (!jsonFile.exists()) {
                processingEnv.messager.printMessage(javax.tools.Diagnostic.Kind.ERROR, "JSON file not found: ${annotation.jsonPath}")
                return@forEach
            }

            val jsonString = jsonFile.readText(Charsets.UTF_8)
            val jsonObject = JSONObject(jsonString)

            val mapInitializer = CodeBlock.builder()
            mapInitializer.add("hashMapOf<String, String>(\n")
            jsonObject.keys().forEach { key ->
                val value = jsonObject.getString(key).replace("\"", "\"")
                mapInitializer.add("    %S to %S,\n", key, value)
            }
            mapInitializer.add(")")

            val languagesProperty = PropertySpec.builder(
                "languages",
                HashMap::class.asClassName().parameterizedBy(String::class.asClassName(), String::class.asClassName())
            )
                .initializer(mapInitializer.build())
                .addKdoc("自动生成的多语言映射")
                .build()

            val objectSpec = TypeSpec.objectBuilder("Languages")
                .addProperty(languagesProperty)
                .addKdoc("此类由 KotlinPoet 自动生成，请勿手动修改\n")
                .build()

            val fileSpec = FileSpec.builder("com.example.translations", "Languages")
                .addType(objectSpec)
                .build()

            // 输出到 kapt 生成目录
            val kaptDir = processingEnv.options["kapt.kotlin.generated"] ?: return@forEach
            fileSpec.writeTo(File(kaptDir))
        }
        return true
    }

    override fun getSupportedOptions(): MutableSet<String> {
        return mutableSetOf("timestamp")
    }


}