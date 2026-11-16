# Plano iOS do Muvo

Objetivo: levar o app nativo ao iPhone com o mesmo visual e comportamento do Android, reaproveitando o código
em vez de reescrever. Caminho escolhido: **Compose Multiplatform** (Kotlin compartilhado, UI em Compose nas duas plataformas).

## Restrições

- O app iOS só compila em macOS com Xcode. O desenvolvimento diário é no Windows, então o build de iOS roda no
  **GitHub Actions (runner macOS)**. No Windows o Gradle ignora os alvos iOS e o Android continua compilando normal.
- Rodar no iPhone, usar TestFlight e publicar exigem conta **Apple Developer** (US$ 99/ano). Sem ela dá para
  compilar no CI e usar o simulador, mas não instalar no aparelho.
- Enquanto o app iOS não existe, o **PWA** atende o iPhone (Safari → Compartilhar → Adicionar à Tela de Início).

## Versões (conferidas no Maven Central em 15/11/2026)

| Peça | Versão |
|---|---|
| Compose Multiplatform | 1.12.2 |
| Kotlin | 2.3.21 (plugin do Compose na mesma versão) |
| Ktor client | 3.6.1 |
| Coil 3 (multiplataforma) | 3.6.3 |
| kotlinx-serialization-json | 1.13.0 |
| kotlinx-datetime | 0.8.0 |

## Arquitetura

```
muvo-android/
  shared/            módulo Kotlin Multiplatform (commonMain, androidMain, iosMain)
    commonMain/        dados, cálculos e toda a UI em Compose
    androidMain/       o que só existe no Android (armazenamento, PDF, abrir links)
    iosMain/           o equivalente no iOS
  app/               só o app Android: MainActivity, manifesto, FileProvider
  iosApp/            projeto Xcode (gerado com XcodeGen) que hospeda a tela do Compose
```

Regra: tudo o que puder fica em `commonMain`. O que depende da plataforma entra por `expect/actual`, com uma
interface pequena (ex.: `Armazenamento`, `AbrirLink`, `CompartilharArquivo`).

## Código preso ao Android (levantado no projeto atual)

| Peça atual | Onde | Troca multiplataforma |
|---|---|---|
| `org.json` | 13 arquivos em `data/` e `ui/` | `kotlinx-serialization-json` |
| OkHttp | `MuvoApi.kt`, `TesouroRates.kt` | Ktor client (OkHttp no Android, Darwin no iOS) |
| `SharedPreferences` | sessão em `MuvoApi`, mês do Plano | interface `Armazenamento` |
| `java.time` | ~10 arquivos | `kotlinx-datetime` |
| `Locale` / `NumberFormat` | formatação de moeda e data | formatador próprio em pt-BR |
| Coil 2 | `AsyncImage` em Vídeos | Coil 3 |
| `Context`, `Intent`, `Toast`, `FileProvider` | `MetasScreen` (PDF), `VideosScreen` (links), `MainActivity` | `expect/actual` |
| Fontes e imagens em `res/` | tema, avatar do bot | recursos do Compose Multiplatform |
| `AtomicInteger`, `ConcurrentHashMap` | `MuvoApi` | `kotlinx-atomicfu` ou `Mutex` |

Telas (Material 3, ~28 arquivos), cálculos e ícones Lucide já são Kotlin/Compose puros e passam quase sem mudança.

## Fases

Cada fase termina com o Android compilando e testado no celular, e com um commit próprio.

1. **PWA no iPhone.** Ajustes de Safari (ícone da tela inicial, status bar). Feito: ícone de 180x180 correto.
2. **Módulo compartilhado.** Criar `shared`, mover `data/` e `ui/` para `commonMain` sem trocar nenhuma
   biblioteca ainda. O Android continua igual.
3. **Trocar as bibliotecas presas ao Android**, uma por commit: JSON, rede, datas e formatação, armazenamento,
   imagens, recursos, PDF e links.
4. **CI de iOS.** Workflow no GitHub Actions que compila o framework iOS e roda os testes comuns no macOS.
5. **App iOS.** Projeto Xcode (`iosApp`) com XcodeGen, ícones e tela de abertura. Rodar no simulador no CI.
6. **Distribuição.** Assinatura, TestFlight e publicação. Depende da conta Apple Developer.

## Riscos e como lidar

- **Visual diferente no iOS** (fontes, toque, teclado, área segura): conferir no simulador e depois no aparelho.
- **Notificações push**: no iOS precisam de APNs, que exige a conta Apple. Fica para depois da fase 6.
- **Tamanho do app**: o runtime do Compose pesa mais no iOS. Aceitável, medir na fase 5.
- **Versões**: o Compose Multiplatform exige o plugin do Compose na mesma versão do Kotlin. Atualizar os dois juntos.
