# Regras do R8 (encolhe e ofusca o app de release). Cada regra aqui existe por um motivo; não apague sem testar o app de release.

# Os relatórios de erro precisam das linhas do código. O mapping.txt segue dentro do .aab para o Play Console desofuscar.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Ktor escolhe o motor de rede (OkHttp) por ServiceLoader: sem isto o R8 remove o motor e a rede para de funcionar.
-keep class io.ktor.client.engine.okhttp.OkHttpEngineContainer { *; }
-keepclassmembers class io.ktor.** { volatile <fields>; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# Dependências opcionais do OkHttp 4 que não usamos.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coroutines: despachante da thread principal descoberto por ServiceLoader.
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
