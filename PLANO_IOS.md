# Plano iOS do Muvo

Objetivo: levar o app nativo ao iPhone com o mesmo visual e comportamento do Android, reaproveitando o código
em vez de reescrever. Caminho escolhido: **Compose Multiplatform** (Kotlin compartilhado, UI em Compose nas duas plataformas).

## Restrições

- O app iOS só compila em macOS com Xcode. O desenvolvimento diário é no Windows, então o build de iOS roda no
  **GitHub Actions (runner macOS)**. No Windows o Gradle ignora os alvos iOS e o Android continua compilando normal.
- Rodar no iPhone, usar TestFlight e publicar exigem conta **Apple Developer** (US$ 99/ano). Sem ela dá para
  compilar no CI e usar o simulador, mas não instalar no aparelho.
- Minutos de macOS no GitHub custam 10x os de Linux em repositório privado; o workflow só roda sob demanda ou na branch `ios-kmp`.
- Enquanto o app iOS não existe, o **PWA** atende o iPhone (Safari → Compartilhar → Adicionar à Tela de Início).

## Versões

| Peça | Versão | Por quê |
|---|---|---|
| Kotlin | 2.1.21 | o que o Compose Multiplatform 1.8.2 usa; plugin do Compose na mesma versão |
| Compose Multiplatform | 1.8.2 | iOS estável desde a 1.8. A 1.12 exige AGP 9.1 e compileSdk 37, o que forçaria migrar o app Android |
| Android Gradle Plugin | 8.7.3 | mantido; compileSdk 35 |
| Ktor client | 3.1.3 | usa OkHttp 4.12 (as versões novas exigem OkHttp 5 e compileSdk 37) |
| kotlinx-serialization-json | 1.8.1 | compatível com Kotlin 2.1 |
| kotlinx-datetime | 0.6.2 | compatível com Kotlin 2.1 |
| Coil 3 | 3.2.0 | compileSdk 35 |

Quando o app Android migrar para AGP 9 e compileSdk 37, dá para subir tudo junto (Kotlin 2.3+, Compose Multiplatform 1.12+).

## Arquitetura

```
muvo-android/
  shared/            módulo Kotlin Multiplatform
    commonMain/        telas (Compose), dados, rede (Ktor), JSON, datas, formatação, recursos
    androidMain/       o que só existe no Android (armazenamento, PDF, abrir links)
    iosMain/           o equivalente no iOS e o MainViewController
    commonTest/        testes que rodam no Android e no iOS
  app/               só o app Android: MainActivity, manifesto, FileProvider
  iosApp/            projeto Xcode (gerado com XcodeGen a partir de project.yml): casca em SwiftUI
```

Regra: tudo o que puder fica em `commonMain`. O que depende da plataforma entra por `expect/actual`, com uma
interface pequena em `com.muvo.app.plataforma`: `Armazenamento`, `abrirLink`, `abrirPdf`, `mostrarAviso`, `DispatcherIO`.

Bibliotecas próprias em Kotlin comum, com os nomes que o código já usava:
`com.muvo.app.json` (JSONObject e JSONArray), `com.muvo.app.tempo` (LocalDate, YearMonth), `com.muvo.app.formato` (números e moeda em pt-BR).

## Fases

Cada fase termina com o Android compilando e testado, e com um commit próprio.

| Fase | Estado |
|---|---|
| 1. PWA no iPhone (ícone da tela inicial de 180x180) | feito |
| 2. Módulo `shared` | feito |
| 3. Código em Kotlin comum (JSON, rede, datas, formatação, plataforma, recursos, fontes, Coil 3) | feito; `compileCommonMainKotlinMetadata`, build do Android e 13 testes passam |
| 4. CI do iOS (`.github/workflows/ios.yml`) | escrito, ainda não rodou |
| 5. App iOS: projeto Xcode, ícone e tela de abertura, simulador | casca escrita (`iosApp/`), falta validar no macOS |
| 6. Distribuição: assinatura, TestFlight, App Store | depende da conta Apple Developer |

## O que só o macOS vai confirmar

O código de `iosMain` e a compilação do `commonMain` para Kotlin/Native não rodam no Windows. O CI valida:
testes comuns no simulador, o framework `Shared` e o build do app no Xcode. Itens a olhar no simulador:

- fontes variáveis (DM Sans e Funnel Display) com os pesos certos;
- teclado, área segura (notch) e rolagem;
- relatório em PDF pela folha de compartilhar;
- miniaturas de vídeo (Coil com Ktor/Darwin).

## Riscos e como lidar

- **Sessão no iOS** fica no `NSUserDefaults`. Antes de publicar, mover para o Keychain.
- **Notificações push**: no iOS precisam de APNs, que exige a conta Apple. Fica para depois da fase 6.
- **Chamadas de rede bloqueantes** (`runBlocking` no Ktor): rodam fora da thread principal, como no Android. No iOS o pool é o `Dispatchers.Default`.
- **Tamanho do app**: o runtime do Compose pesa mais no iOS. Medir na fase 5.

## Ver o app no computador

O módulo `shared` tem um alvo desktop (`desktopMain`) que abre o mesmo app (`MuvoRoot`) numa janela do tamanho de um celular.
Usa o mesmo motor de desenho (Skia) do iOS, então serve para conferir layout, fontes e fluxo sem celular nem simulador.
Teclado, área do notch e a folha de compartilhar são coisas do aparelho e não aparecem aqui.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :shared:run
```
