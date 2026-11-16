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
