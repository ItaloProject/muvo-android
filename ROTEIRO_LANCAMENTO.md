# Roteiro para o lançamento do Muvo

Levantamento de 16/11/2026, feito sobre o código do app (muvo-android) e do site (ibank), com medições reais.
Prioridades: **P0** antes de divulgar, **P1** nas primeiras semanas, **P2** depois.

## 1. Onde estamos

| Frente | Estado |
|---|---|
| Site e PWA (ibank) | no ar, funções em São Paulo (gru1), Supabase em sa-east-1 |
| App Android | funcional, paridade alta com o PWA; instalado por APK de teste (assinado com chave de debug) |
| App iOS | compila no CI (macOS); nunca rodou em iPhone nem simulador |
| Versão desktop | janela de conferência do mesmo código (`./gradlew :shared:run`) |
| Carregamento | ratinho correndo do PWA agora também no app (Android, iOS e desktop) |

## 2. Desempenho

### Medido no celular (Investir → Carteira, a frio, rede móvel)

| Chamada | Tempo |
|---|---|
| `GET /api/investments` | 224 ms |
| `GET /api/market-rates` | 282 ms |
| `GET /api/market-quotes` (catálogo, 16 tickers) | 522 ms |
| `GET /api/stock-trades` | 532 ms |
| `GET /api/investment-accounts` | 543 ms |
| `GET /api/market-quotes` (ativos da carteira) | 539 ms, **só começa depois de stock-trades** |
| `GET /api/bot/analysis` (ajustes do rebalanceamento) | **1.318 ms** |

Depois da mudança de região: `auth/me` 0,35 s, `plan-items` 0,2 a 0,45 s, `DELETE` 0,2 a 0,37 s (antes 0,55 a 0,99 s).

### Causas

1. **Cadeia de duas chamadas:** o app lê `stock-trades` e só então pede as cotações dos ativos. Dá cerca de 1,1 s até a tela montar.
2. **`bot/analysis` pesa 1,3 s** e roda toda vez que se abre o Investir, só para mostrar "5 ajustes pendentes".
3. **Cotações do catálogo** são buscadas ao abrir, mesmo com o menu fechado, duplicando as da carteira.
4. **Uma ida ao banco por requisição só para validar a sessão** (`requireUserId` consulta `app_users` em toda chamada).
5. **Muitas chamadas pequenas:** em rede móvel cada ida e volta custa 100 a 250 ms.
6. **Nada fica guardado no aparelho:** cada abertura espera a rede, mesmo com os dados iguais aos da última vez.

### O que fazer (em ordem de ganho)

| # | Ação | Ganho esperado | Pri. |
|---|---|---|---|
| 1 | Mostrar o último dado guardado no aparelho na hora e atualizar por trás (stale-while-revalidate) | tela com conteúdo em menos de 100 ms | P1 |
| 2 | Endpoint único `GET /api/investir/resumo` (contas, aplicações, operações, CDI e cotações juntos, no servidor em paralelo) | corta a cadeia e 3 idas e voltas: de ~1,1 s para ~0,5 s | P1 |
| 3 | Guardar a validação de sessão em memória por 20 a 30 s no servidor | tira ~100 ms de toda chamada | P1 |
| 4 | `bot/analysis` sob demanda ou calculado em segundo plano e guardado; o tile mostra o último valor | tira 1,3 s do Investir e das Metas | P1 |
| 5 | Cotações do catálogo só quando a pessoa abre o catálogo | uma chamada a menos ao abrir | P1 |
| 6 | Cotações no banco com cron (como o Tesouro), em vez de buscar no Yahoo a cada pedido | respostas estáveis, menos dependência externa | P2 |
| 7 | Índices e revisão das consultas mais usadas (`plan_items`, `investments`, `stock_trades`) | depende do volume | P2 |
| 8 | Perfil do Plano: janelas lentas ainda em 13% (jank); achatar fundos empilhados | rolagem mais suave | P2 |

## 3. Carregamento com o ratinho (feito)

Mesma animação do PWA (`public/loading.gif`: 50 quadros a 10 por segundo) e a barra que enche embaixo.
Entra no lugar dos indicadores redondos em login, Início, Plano, Metas, Investir, Tesouro, Parcelamentos, Avisos, Ficha e Mais.
Ainda falta: conferir no iPhone (mistura "screen" sobre o fundo) e usar o ratinho como tela de abertura nativa (hoje o Android mostra o fundo padrão por um instante).

## 4. Segurança (P0)

| Item | Situação | Ação |
|---|---|---|
| Segredos fora do lugar | Senha do banco e a chave secreta do Supabase apareceram em conversa; `scripts/migrate.mjs` tem uma URL com senha no git | **Trocar a senha do banco e rotacionar a chave**, apagar a credencial do arquivo e do histórico, usar só variáveis de ambiente |
| Senha de teste | `italo` / `ibank2026` foi usada e escrita em conversa | Trocar a senha; usar uma conta de teste separada |
| Tentativas de login | Não há limite nem bloqueio no `/api/auth/login` | Limite por IP e por usuário, atraso crescente, aviso por e-mail |
| Mensagens de erro | 40 rotas devolvem `String(err)` ao cliente | Mensagem genérica ao cliente e detalhe só no log |
| Sessão guardada no aparelho | JWT em texto no SharedPreferences (Android) e no UserDefaults (iOS) | Android Keystore e iOS Keychain |
| Sessão única | Entrar em outro aparelho derruba o anterior; foi a causa de várias quedas durante os testes | Manter, mas avisar melhor na tela e listar aparelhos |
| Expiração | JWT de 7 dias, sem renovação | Renovar a cada uso; revogar ao trocar a senha |
| Cabeçalhos e CORS | não revisados | Revisar CSP, HSTS, CORS e cookies (`Secure`, `SameSite`) |

## 5. Dados e confiabilidade (P0)

- **Dados sumiram:** os itens de novembro e um dos grupos do Plano de `italo` não estão mais no banco. Não sei quem apagou. Antes de divulgar é preciso ter **backup restaurável** e **log de quem apagou o quê**.
- Confirmar o plano do **Supabase**: projeto gratuito pausa por inatividade e não tem backup diário. Para produção, plano Pro com backup diário e restauração a qualquer instante (PITR).
- Confirmar o plano da **Vercel**: o Hobby não permite uso comercial. Para lançar, Pro.
- Exclusão lógica (lixeira por 30 dias) para itens, grupos, aplicações e operações. Hoje o excluir apaga de vez.
- Pool de conexões: cada instância abre até 8; com muitos usuários, usar sempre a porta do pooler (6543) e acompanhar o limite do Supabase.
- Cópia do mês duplicou itens uma vez (causa não achada): reproduzir e cobrir com teste.

## 6. App Android (P0)

- **Assinatura de release:** hoje o APK de teste usa a chave de debug. Criar keystore de release e guardá-la com segurança (perder a chave impede atualizar o app). Usar o Play App Signing.
- **R8/minify** ligado (hoje `isMinifyEnabled = false`), com regras para Ktor, serialização e Coil. Reduz tamanho e dificulta engenharia reversa.
- **Orientação:** sem trava, o app gira e o login fica cortado na horizontal. Travar em retrato ou adaptar o layout.
- **Ícone adaptativo, tela de abertura (Android 12) e nome**: conferir em vários aparelhos.
- `versionCode`/`versionName` por versão, e atualização obrigatória quando a API mudar (versão mínima).
- Testar em: Android 8 a 15, telas pequenas (360 dp) e grandes, fonte grande, modo escuro do sistema e economia de bateria.
- Notificações push (FCM): o PWA já tem; o app ainda não.
- CI do Android no GitHub (build e testes) em Linux, que é barato.

## 7. App iOS (P1)

- Rodar no simulador e em um iPhone real: fontes variáveis, teclado, área do notch, miniaturas, PDF, ratinho.
- Conta Apple Developer (US$ 99/ano), ícone de 1024x1024, tela de abertura, assinatura, TestFlight.
- Push por APNs; sessão no Keychain.
- Regras da Apple: exclusão de conta dentro do app, link da política de privacidade, "Privacy Nutrition Label".

## 8. Lojas, legal e cobrança (P0)

- **Política de privacidade e termos** (já existem no site): atualizar com o app, os dados coletados e os serviços usados (Supabase, Vercel, Yahoo Finance, Tesouro).
- **LGPD:** base legal, canal do titular, **exportar e excluir os dados** pelo próprio app.
- **Conteúdo financeiro:** o app sugere ações ("Aplicar no Tesouro Selic", "Vender X"). Pedir revisão jurídica sobre o enquadramento (recomendação de investimento, regras da CVM) e deixar o aviso "informação, não recomendação" visível nas telas de sugestão.
- **Cobrança:** hoje a assinatura é marcada na mão (`paid_until`). Definir como cobrar. Vender plano digital dentro do app exige compra pela loja (Apple/Google, com taxa); cobrar fora do app tem regras próprias. Decidir antes de submeter.
- Material das lojas: descrição em português, capturas de tela, ícone, categoria, classificação etária, formulário "Segurança dos dados" (Google).
- Conta de teste para a revisão das lojas.

## 9. Produto e experiência (P1)

- **Paridade com o PWA:** o app é só tema escuro; o site tem claro. Revisar `PARIDADE.md` para ver o que falta.
- Estados vazios e erros de rede com mensagem clara e botão de tentar de novo; comportamento sem internet.
- Onboarding do primeiro acesso (já existe no site).
- Acessibilidade: áreas de toque corrigidas; falta testar com leitor de tela e fonte grande.
- Telas largas (tablet) e horizontal.

## 10. Operação (P0/P1)

- Monitoramento de erros (Sentry ou Crashlytics) no site e nos apps.
- Alerta de disponibilidade (site e `/api`) e do cron do Tesouro e dos avisos.
- Painel simples de uso: novos usuários, ativos por semana, falhas de login.
- Plano de suporte: e-mail, WhatsApp, resposta padrão, quem atende.
- Ensaio de carga leve antes do anúncio (cem usuários abrindo o Investir ao mesmo tempo).

## 11. Ordem sugerida

1. **Esta semana (P0):** trocar segredos e senhas; limite de login; erros genéricos; backup e plano do Supabase/Vercel; saber o que apagou os dados.
2. **Em seguida (P0):** assinatura e R8 do Android; sessão no Keystore; orientação; monitoramento; política, LGPD e exclusão de conta; decidir a cobrança.
3. **Desempenho (P1):** cache no aparelho, endpoint único do Investir, sessão em memória, `bot/analysis` fora do caminho.
4. **iOS (P1):** simulador, conta Apple, TestFlight.
5. **Depois (P2):** cotações no banco, índices, perfil do Plano, tema claro no app, push.

## 12. Cuidados

- **Não divulgue antes de ter backup restaurável.** Dado financeiro perdido é o pior tipo de problema.
- Uma conta, uma sessão: quem testa em vários aparelhos se derruba. Em produção, deixar isso claro.
- A chave de assinatura do Android é insubstituível: guardar em dois lugares.
- Cada rodada de CI no macOS custa 10 vezes uma de Linux em repositório privado.
- O que foi dito aqui sobre as regras das lojas e a lei deve ser conferido com quem faz a publicação e com um advogado; as regras mudam.

## 13. Andamento da segurança (16/11/2026)

Feito, testado e commitado (ainda sem deploy):

- **Login com bloqueio:** 5 falhas por usuário ou 20 por origem em 15 min bloqueiam por 15 min (`429` com `Retry-After`). Estado na tabela `login_attempts`, só com hashes. Usuário inexistente gasta o mesmo tempo de bcrypt.
- **Troca de senha:** mesmo bloqueio, mínimo de 8 caracteres, nova senha diferente da atual.
- **Erros genéricos:** 40 rotas deixaram de devolver o erro interno.
- **Cabeçalhos:** `nosniff`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`.
- **`scripts/migrate.mjs`:** sem URL no código; usa `DATABASE_URL`.
- **Sessão do app Android:** guardada cifrada no Android Keystore (AES-GCM). Quem já estava logado é migrado sem entrar de novo e a cópia em texto é apagada.

Ainda depende de você (só o painel de cada serviço permite):

- Trocar a **senha do banco** e rotacionar a **chave secreta** do Supabase, e atualizar `DATABASE_URL` na Vercel e no `.env.local`.
- Trocar a senha da conta `italo`.
- Opcional: limpar do histórico do git a URL antiga que estava em `scripts/migrate.mjs` (reescrever histórico exige `force push`; como a credencial será trocada, o risco já cai).

Ainda falta:

- Sessão do iOS no Keychain (hoje igual ao Android antigo; precisa de um Mac para testar).
- CSP, revisão de CORS e renovação do token (JWT de 7 dias sem renovar).
- Aviso de bloqueio no app (hoje mostra a mensagem do servidor) e e-mail ao dono da conta quando há muitas falhas.
- Limite parecido nas rotas caras (`bot`, `market-quotes`) e em `/api/auth/setup`.

## 14. Teste de 3 dias, login com Google e Play Store (16/11/2026)

### O que ficou pronto (commits locais, sem deploy)

| Peça | Estado |
|---|---|
| `POST /api/auth/google` | confere o ID token do Google (assinatura, emissor, validade, público e e-mail verificado); entra na conta ligada ou cria uma com 72 h de teste; não liga sozinho a uma conta existente com o mesmo e-mail |
| Teste de 3 dias | colunas `trial_ends_at`, `google_sub` (único) e `terms_accepted_at`; plano `teste`; `/api/auth/me` devolve `trialActive`, `trialDaysLeft`, `trialEndsAt` |
| Bloqueio no servidor | antes só a tela do site bloqueava; agora a API responde `402 ASSINATURA_EXPIRADA` a quem está sem assinatura e sem teste |
| Excluir conta | `DELETE /api/account` apaga a conta e os dados de todas as tabelas com `user_id`; botão em Configurações no app; página pública `/excluir-conta` |
| App Android | botão "Continuar com o Google" (Credential Manager), faixa "Teste grátis: faltam N dias", tela de teste acabado, excluir conta |
| Site | botão do Google (GIS), faixa do teste, texto do bloqueio |

Testado: 460 testes, `tsc`, tokens falsos, de outro app e vencidos recusados, usuário temporário com teste ativo (200) e vencido (402) e exclusão. O login com o Google de ponta a ponta **ainda não foi testado**: precisa dos IDs do Google Cloud.

### O que só você pode fazer: Google Cloud

1. Em console.cloud.google.com, criar o projeto "Muvo" e configurar a **tela de consentimento OAuth** (usuário externo, nome, e-mail de suporte, URL da política de privacidade e domínio). Publicar em **produção**: em modo de teste só 100 usuários entram.
2. Criar um **ID de cliente OAuth do tipo Web**, com a origem `https://ibank-rho.vercel.app` (e o domínio próprio, quando houver).
3. Criar um **ID de cliente OAuth do tipo Android**: pacote `com.muvo.app` e a impressão digital **SHA-1** de cada chave que assinar o app (debug para testar, a chave de upload e a chave de assinatura do Play App Signing, que o Play Console mostra). Sem o SHA-1 certo o seletor de contas falha.
4. Na Vercel, definir `GOOGLE_CLIENT_IDS` (o ID Web) e `NEXT_PUBLIC_GOOGLE_CLIENT_ID` (o mesmo). No app, definir `googleWebClientId=<ID Web>` em `~/.gradle/gradle.properties` ou `-PgoogleWebClientId=...`. Sem isso o botão do Google não aparece.

### Play Store: o que muda (conferido em 16/11/2026)

| Tema | O que vale | Impacto no Muvo |
|---|---|---|
| **Versão alvo do Android** | desde 31/08/2026, apps novos e atualizações precisam mirar o Android 16 (API 36) ([política do Google](https://support.google.com/googleplay/android-developer/answer/11926878)) | hoje o app mira a 35: **não dá para publicar assim**. Subir `targetSdk`/`compileSdk` para 36 exige AGP 8.9 ou mais novo. Com a 36, a trava de orientação deixa de valer em telas grandes (tablets e dobráveis): o layout precisa se adaptar |
| **Conta de desenvolvedor** | conta pessoal criada depois de 13/11/2023 precisa de teste fechado com **12 testadores por 14 dias seguidos** antes de pedir produção ([Google](https://support.google.com/googleplay/android-developer/answer/14151465)); contas de organização, ao que indicam as fontes, ficam isentas | o lançamento tem pelo menos 14 dias de espera, ou o cadastro como empresa |
| **Pagamento** | assinatura de conteúdo digital dentro do app passa pelo Google Play Billing; o Brasil ainda não tem programa de cobrança alternativa confirmado ([Google](https://support.google.com/googleplay/answer/11174377), [PagBrasil](https://www.pagbrasil.com/blog/markets/gaming/google-play-alternative-billing-in-brazil-a-guide-to-d2c-monetization-on-android/)); as fontes divergem, confirme no Play Console | **o site manda pagar pelo WhatsApp; isso não pode estar no app da Play**. A tela de teste acabado do app já não tem botão de pagamento. Falta decidir e ligar o Play Billing (com verificação no servidor) |
| **Exclusão de conta** | quem cria conta no app precisa oferecer exclusão no app **e** um link na web, declarado no formulário "Segurança dos dados" ([Google](https://support.google.com/googleplay/android-developer/answer/13327111)) | feito: botão no app e página `/excluir-conta` (informar essa URL no formulário) |
| **Formulário "Segurança dos dados"** | declarar tudo que é coletado e compartilhado | e-mail, nome, ID do Google, dados financeiros digitados, notificações; revisar com o texto da política de privacidade |
| **Acesso para revisão** | o revisor precisa de uma conta funcional | criar uma conta de demonstração com usuário e senha e assinatura ativa (o login só com Google não serve ao revisor) |
| **Funções financeiras** | declaração de funções financeiras e classificação etária | responder com cuidado; o app mostra sugestões de investimento |

### Decisões que ficam com você

1. **Quem cobra e como:** Google Play Billing com a oferta de teste grátis de 3 dias do próprio Google (o Google controla o teste por conta e a renovação) **ou** teste controlado por nós (como está agora) e Play Billing só para pagar. Recomendo o segundo agora e o Play Billing depois, mas nos dois casos o pagamento dentro do app precisa do Billing.
2. **Conta de organização** (com CNPJ, evita os 14 dias de teste fechado) ou pessoal.
3. **Quanto tempo guardar os dados de quem não assinou** depois do teste (sugestão: 30 dias e depois apagar, com aviso por e-mail).
4. **Ligar conta antiga ao Google:** hoje quem já tem usuário e senha e entra com o Google com o mesmo e-mail recebe um aviso e usa a senha. Dá para criar a ligação por dentro da conta, se quiser.

### Outros pontos para a Play Store

- **Android App Bundle (.aab)** e assinatura do Play App Signing; chave de upload guardada em dois lugares.
- Ícone de 512x512, imagem de destaque 1024x500, capturas de tela em retrato, descrição curta e longa em português, categoria "Finanças".
- Política de privacidade e termos atualizados com: login pelo Google (dados recebidos), teste grátis de 72 h, exclusão de conta e retenção.
- Prévia no Play Console (teste interno primeiro), taxa de falhas e travamentos acompanhada nas primeiras semanas.
- E-mail ao final do teste (dia 2) e depois dele; sem e-mail o usuário só descobre quando o app bloqueia.
- iOS: a Apple exige também "Entrar com a Apple" quando há login de terceiros; por isso o botão do Google não aparece no iOS ainda.
- Abuso do teste: cada conta Google ganha um teste, mas dá para criar várias contas Google. Acompanhar os cadastros e, se preciso, limitar por aparelho ou exigir um número de telefone.

## 15. Decisões tomadas (16/11/2026)

| Tema | Decisão | Como ficou |
|---|---|---|
| Guarda dos dados de quem não assinou | **1 semana e meia** (usei **10 dias**; 1,5 semana são 10,5) | Rotina diária (`/api/cron/limpar-testes`, 03:00 de Brasília) apaga a conta e os dados 10 dias depois do fim do teste. Só pega plano `teste`, sem data de assinatura e fora da administração: quem já pagou nunca é apagado. A tela de teste acabado e a política de privacidade avisam o dia exato. Para mudar o prazo: `RETENCAO_DIAS` em `src/lib/trial.ts` |
| Cobrança | **Teste controlado por nós; Google Play Billing só para pagar** | O teste de 72 h continua no nosso servidor. O pagamento dentro do app passa pelo Billing (ainda por fazer, ver abaixo) |
| Conta de desenvolvedor | **Pessoal** | Exige teste fechado com **12 testadores por 14 dias seguidos** antes de pedir a produção |

### Google Play Billing: o que falta construir

1. No Play Console: criar o app, as **assinaturas** (ex.: `muvo_assinante` R$ 30/mês e `muvo_completo` R$ 45/mês, com o Bot), e uma conta de serviço com acesso à API de publicação.
2. No app: Google Play Billing Library (`BillingClient`): listar o preço, abrir a compra, devolver o `purchaseToken`. O app só chama o servidor; quem decide o acesso é o servidor.
3. No servidor: `POST /api/billing/google-play` recebe o token, **verifica na Google Play Developer API**, grava `paid_until` e `plan` (como o painel de administração faz hoje) e **confirma a compra (acknowledge)** em até 3 dias, ou o Google devolve o dinheiro.
4. Renovações e cancelamentos chegam por **notificações do Google (RTDN, via Pub/Sub)**: um endpoint que atualiza `paid_until`. Sem isso, quem cancela continua com acesso até o fim do período e quem renova não é estendido.
5. Vincular a compra à conta (`obfuscatedAccountId`) para uma assinatura nunca liberar outra pessoa.
6. A cobrança pelo WhatsApp continua valendo no site/PWA. Só não pode aparecer dentro do app da Play.
7. Teste com contas de licença do Play Console antes de abrir ao público.

### Linha do tempo realista para a Play Store (conta pessoal)

| Quando | O quê |
|---|---|
| Agora | criar a conta de desenvolvedor (taxa única de US$ 25; verificação de identidade), reunir **12 pessoas** com Gmail e um grupo do Google para convidá-las ao teste fechado |
| Antes de subir o primeiro app | AGP e `targetSdk` 36; assinatura de release e R8; ícone, capturas de tela e textos; política e termos (feito em parte); IDs do Google Cloud |
| Dia 0 | enviar o **.aab** ao teste fechado e convidar os 12 testadores (todos precisam aceitar e ficar inscritos) |
| Dia 0 a 14 | os 12 ficam no teste **sem sair**; o Billing e o Google login podem ser terminados nesse período |
| Dia 14 | pedir o acesso à produção no Play Console; a revisão leva alguns dias |
| Depois | publicação, acompanhamento de falhas e primeiras avaliações |

Total realista: **3 a 4 semanas** a partir do momento em que o primeiro .aab estiver pronto. A conta de organização (com CNPJ) elimina os 14 dias, mas exige outros documentos.

### Próximos passos, em ordem

1. **AGP e API 36** (bloqueia publicar).
2. **Google Cloud** (IDs do Web e do Android) para testar o login com Google.
3. **Play Billing**: app, endpoint de verificação e RTDN.
4. Assinatura de release, R8, ícone e capturas.
5. Conta do Play Console e os 12 testadores.

## 16. Andamento (16/11/2026)

| Item | Estado |
|---|---|
| AGP 8.10.1 / compileSdk e targetSdk 36 | Pronto |
| Play Billing no app (planos, compra, restaurar, gerenciar) | Pronto |
| Play Billing no servidor (verificação, RTDN) | Pronto no código; **inativo até configurar** conta de serviço, Pub/Sub e produtos no Play Console |
| Assinatura de release, R8, .aab, ícone, capturas e textos da loja | Pronto (conferido em aparelho real) |
| Investir/Plano abrem na hora (cache em disco, atualiza por trás) | Pronto e conferido no aparelho |
| Limite de uso em rotas caras (cotações) e renovação do token | Pronto, **ainda não publicado** no servidor |
| Login com Google ponta a ponta | Bloqueado: faltam os IDs do Google Cloud (Web e Android com SHA-1) |
| iOS: guardar sessão no Keychain | Pendente: precisa de execuções no macOS do GitHub (minutos pagos) |

Cuidados com a chave de upload: ela fica em `~/.android/muvo-upload.jks` e as senhas em `~/.gradle/gradle.properties`. Faça cópia em local seguro; sem ela, atualizar o app na Play Store exige um processo de redefinição com o Google.
