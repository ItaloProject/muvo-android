# Muvo Android

App nativo (Kotlin + Jetpack Compose) do Muvo. Usa as rotas `/api` do site em
https://ibank-rho.vercel.app. Pelo site e pelo app a mesma conta fica conectada em um aparelho por vez.

## Como abrir e rodar

1. Abra o **Android Studio** e conclua o assistente de configuração (ele baixa o SDK do Android e aceita as licenças).
2. Em **File > Open**, escolha esta pasta.
3. Aguarde o *Gradle Sync* terminar.
4. Conecte o celular com a **depuração USB** ativada (ou use um emulador) e clique em **Run ▶**.

## Estado atual

- Login com a mesma conta do site, com aviso quando a conta já está em outro aparelho.
- Sessão guardada no aparelho; ao abrir o app, confere se ela ainda vale.
- Tela inicial com saudação. Plano, Metas, Investir, Vídeos e Bot ainda não foram feitos.
