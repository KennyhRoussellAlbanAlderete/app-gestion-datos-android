# kotlinx.serialization: conservar los serializadores generados de los DTO.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class pe.kennyh.registrocampo.data.remote.**$$serializer { *; }
-keepclassmembers class pe.kennyh.registrocampo.data.remote.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit usa reflexión sobre las interfaces de servicio.
-keep,allowobfuscation interface pe.kennyh.registrocampo.data.remote.ApiService
-keepattributes Signature, Exceptions
