# Rota de paridade visual: Muvo Android x PWA

Objetivo: o app Android deve ter o mesmo visual do PWA (`C:\Users\Italo\IBANK`): cores, bordas, raios, espaçamentos,
tipografia, cards, ícones e imagens. A lógica de dados não muda; esta rota trata só de aparência e de textos
que estão na tela.

Este arquivo é o roteiro. Ele é atualizado a cada etapa (checkboxes e data). O histórico detalhado fica em `PARIDADE.md`.

## 1. Regras de execução (sem confirmação a cada passo)

1. **Ordem das fases:** seguir a ordem da seção 4. Não pular fase enquanto a anterior não estiver verificada.
2. **Por tela, nesta sequência:** ler o componente do site → listar classes e ícones → aplicar no Compose →
   build (`assembleDebug`) → instalar (`install -r`) → verificar no celular → comparar → commit e push.
3. **Fonte da verdade:** o código do site. Nunca inventar copy, cor ou ícone. Se o site não tem, não criar.
4. **Dados e cálculos:** não mudar. Só aparência e disposição dos blocos. Se o site mostra um bloco que o app não tem
   (por falta de dados), registrar em "Pendências de dados" e não inventar valores.
5. **Commit e push:** um commit por tela ou por bloco coerente, com a autoria da linha de co-autor do projeto.
6. **Nada destrutivo:** não apagar dados do celular, não sair da conta, não digitar senha, não enviar mensagens,
   não tocar em botões de salvar/excluir reais sem o usuário pedir.
7. **Celular, antes de cada toque:** confirmar com `dumpsys window` que o `com.muvo.app` está em primeiro plano.
   Se não estiver, reabrir com `am start` (sem toque) e só então tocar. Usar somente coordenadas já validadas
   (barra inferior: Início 96,2220; Plano 320,2220; Investir 540,2220; Metas 760,2220; Mais 980,2220).
8. **Quando parar e esperar o usuário:** (a) precisa de senha ou login; (b) decisão de produto que muda
   funcionalidade; (c) um build quebrado que não se resolve em 2 tentativas; (d) ação que sai do app (envio, pagamento).
   Nesses casos: registrar no plano em "Bloqueios" e seguir para a próxima tarefa que não depende disso.

## 2. Tokens do site para o Compose

| Site (Tailwind / CSS) | Valor | Compose (`SiteStyle.kt`) |
|---|---|---|
| `bg-background` | `#0D0D0D` | `SITE_BACKGROUND` / `siteBackground()` |
| `bg-card` | `#141414` | `SITE_CARD_BG` |
| `border` / `border-border` | `#262626` | `SITE_CARD_BORDER` |
| `bg-muted/30` | `#1F1F1F` a 30% | `Color(0x4D1F1F1F)` |
| `bg-border/60` (trilha) | `#262626` a 60% | `SITE_TRACK` |
| `text-foreground` | `#F5F5F5` | `SITE_FOREGROUND` |
| `text-muted-foreground` | `#999999` | `SITE_MUTED` |
| `text-emerald-600` | `#059669` | `SITE_GREEN` |
| `text-emerald-400` / `500` | `#34D399` / `#10B981` | `Color(0xFF34D399)` / `SITE_EMERALD_500` |
| `text-green-400` | `#4ADE80` | `SITE_GREEN_400` |
| `text-destructive` | `#C32D22` | `SITE_DESTRUCTIVE` |
| `blue-500`, `orange-400` | `#3B82F6`, `#FB923C` | `SITE_BLUE`, `SITE_ORANGE` |
| `rounded-lg` (`--radius`) | 10px | `RoundedCornerShape(10.dp)` (SiteCard) |
| `rounded-xl` | 12px | `RoundedCornerShape(12.dp)` |
| `rounded-2xl` | 16px | `RoundedCornerShape(16.dp)` |
| `rounded-full` | pílula | `CircleShape` |
| `text-[10px] font-bold uppercase tracking-[0.18em]` | rótulo | `SiteLabel` |
| `text-[11px] font-black uppercase tracking-[0.18em]` | título de grupo | `SiteGroupTitle` |
| `text-xs` (12px) | apoio | `SiteSub` |
| `text-sm` (14px) | corpo | `SiteBody` / `SiteBodyStrong` (600) |
| `text-2xl font-bold tabular-nums` | valor | `SiteValue` |
| `text-xl font-bold` | estatística | `SiteStat` |
| `font-display text-2xl font-black` | número de destaque | `SiteNumberXl` |
| `font-display text-xl font-black` | número médio | `SiteNumberLg` |
| `font-display text-base font-black` | número pequeno | `SiteNumberMd` |
| `text-2xl font-semibold tracking-tight` | título de cartão | `SiteCardTitle` |
| `font-display text-2xl font-bold` | título de página | `SiteHeading` |
| Fonte do corpo | DM Sans | `DmSans` |
| Fonte de destaque | Funnel Display | `FunnelDisplay` |

Padrões de componentes:
- Cartão do site (`card.tsx`): `SiteCard(padding = 24.dp)` (cabeçalho e conteúdo com `p-6`).
- Cartão compacto (`rounded-xl border p-4`): `SiteCard(padding = 16.dp)`.
- Linha de menu: `SiteRow`.
- Abas com sublinhado (`investimentos-sub-nav`): `SiteTabs`.
- Botão principal (`bg-foreground rounded-xl`): `Button`; secundário (`border rounded-xl`): `OutlinedButton`;
  de texto: `TextButton`.
- Chip / filtro (`rounded-full border text-[11px] font-bold`): `FilterChip` e `AssistChip` (de `SiteControls.kt`).
- Pílula de ação: `SitePillButton`; seletor segmentado: `SiteSegmented`.
- Folha de baixo (`live-ui.tsx`): `SiteSheet`; campo (`INPUT_BOX`): `SiteCampo`.
- Barra de progresso (`h-1.5 rounded-full bg-muted`): `LinearProgressIndicator` com `height(6.dp)`.
- Donut (`innerRadius 62%, outerRadius 95%, paddingAngle 3`): `Donut` em `HomeScreen.kt`.

## 3. Ícones

- Site: `lucide-react` v0.468.0, traço de 2px, cantos arredondados.
- App: `ui/icons/LucideIcons.kt`, gerado por `gerar_lucide.py` a partir de `node_modules/lucide-react`.
- Regra: qualquer ícone novo do site vai para `NAMES` no gerador e é regenerado. Não usar `Icons.Filled.*` do Material.
- Ícones já prontos (84): ver `NAMES` no gerador. Ícones animados do Live (`lucide-animated`) usam a versão estática
  por enquanto (pendência).

## 4. Fases e telas

Legenda: ✅ verificado no celular · 🟡 aplicado e compilado, sem verificação completa · ⬜ pendente.

### Fase 1: base de tokens e componentes
- ✅ Tokens de cor, tipografia, `SiteCard`, `SiteTabs`, `SiteRow`, `SiteControls` (botões e chips), `SiteSheet`.
- ✅ Ícones lucide gerados (84) e usados na barra inferior e nos cartões.
- ⬜ Revisar o `FilterChip` do Live e dos chips de Plano (tamanho e altura conforme `min-h-8`).

### Fase 2: Início (`src/app/page.tsx`)
- ✅ Cabeçalho "Dashboard", KPIs empilhados com ícones, renda passiva detalhada, donut, planejamento por grupo,
  parcelamentos, contas (gráfico).
- ⬜ Conferir cores das fontes de renda (`SOURCE_COLORS`) e o gráfico de contas contra o site.

### Fase 3: Plano (`src/app/planejamento/page.tsx`, `src/components/planejamento/*`)
- ✅ Resumo (renda, tiles, progresso), itens (campo compacto), cabeçalho do grupo com ícones.
- ⬜ Chips de renda: cortar no terceiro chip (rolagem horizontal igual ao site).
- ⬜ Botões "Novo grupo" / "Copiar mês" com `OutlinedButton` do site (já trocados em `SiteControls`, conferir tamanho).
- ⬜ Dialogs de grupo, item e receitas (`group-share-dialog`, `income-dialog`) com `SiteSheet` e `SiteCampo`.
- ⬜ Estado vazio (`Nenhum grupo criado`) com logo do site (`logo-dark.png` / `logo-white.png`).

### Fase 4: Investir (Live) (`investor-live-view.tsx`, `live-*.tsx`)
- ✅ Menu (3 tiles), Carteira (patrimônio, investido, em conta, caixinhas), detalhe das caixinhas.
- ✅ Folhas de aplicar, comprar e nova conta (`SiteSheet`).
- ⬜ Folha de resgate e de ação (`StockOrderSheet`, `WithdrawSheet`, `FixedIncomeSheet`) em `SiteSheet`.
- ⬜ "Ajustar" saldo em conta (`UpdateValueSheet`) e "Nova caixinha" (formulário com taxa e teto).
- ⬜ Subpágina de Movimentações (`MovementsList`) e desfazer (`UndoSheet`).
- ⬜ Ícones 3D do menu: versão animada (pendência; usar o traço estático até lá).
- ⬜ Rebalancear e Simulador (`simulator-invest-flow.tsx`, `simulator-finance-panels.tsx`): hoje são "em breve".

### Fase 5: Metas (`investimentos` seção metas, `investor-mode-view.tsx`)
- ✅ Herói, cards de rendimento e CDI, seletor Hoje/Nominal, botões em pílula.
- ✅ Diálogo de editar meta com `SiteSheet` e `SiteCampo` (rótulos e placeholders do site; botão Salvar meta com ícone e botão de fechar quadrado).
- ✅ Explicação da conta com `SiteSheet` e botão Entendi.

### Fase 6: Mais (`src/components/configuracoes`, `perfil`, nav em `src/lib/nav.ts`)
- ✅ Conta, perfil de investidor, WhatsApp (status), linhas de menu com ícones.
- ✅ Trocar senha em `SiteSheet`, com campos de senha no estilo do site (olho para mostrar, placeholders do site) e botão Alterar Senha. Login não testado: exige sair da conta.
- ⬜ Lista de navegação do site (`nav.ts`): Relatórios, Proventos, Imposto de Renda, Simular, Configurações
  (telas que o app ainda não tem; registrar como pendência de funcionalidade, não criar agora).

### Fase 7: Vídeos, Parcelamentos, Avisos
- ✅ Vídeos (cartões e títulos), Avisos (cartões e textos), Parcelamentos (cartões e textos).
- ✅ Parcelamentos: pagar e desfazer parcela viraram os passos + e − com barra no meio (como o cartão do site); "Novo parcelamento" em `Button` com ícone.
- ✅ Dialog de novo parcelamento (Adicionar) e de excluir em `SiteSheet`.
- ✅ Vídeos: barra de busca no estilo do site (`Pesquisar por assunto ou canal…`, com botão para limpar). Os chips de aba continuam como FilterChip do site.

### Fase 8: Login (`src/components/login-screen.tsx`)
- 🟡 Logo do site (`muvo-lockup-dark.png`), cartão, campos e botão em pílula. Compilado.
- ⬜ Verificar na tela (exige sair da conta; só com o usuário presente).

### Fase 9: Assistente (`src/components/investor-bot.tsx`)
- ⬜ Cabeçalho com avatar (36dp, anel fino), título em Funnel Display, subtítulo.
- ⬜ Bolhas: usuário e assistente com as cores `white/[0.04]` e `white/80`.
- ⬜ Cartões de análise (barras de 6dp, rankings `divide-y`).
- ⬜ Chips de sugestão e botões de ação em `AssistChip` e `SitePillButton`.
- ⬜ Verificação com conversa de teste no celular.

### Fase 10: Revisão final
- ⬜ Percorrer todas as telas no celular, uma a uma, comparando com o site (captura lado a lado com o código).
- ✅ Funções sem uso removidas: `SummaryCard`, `MovementRow` e `MiniStat` (InvestirScreen.kt). `CheckMark` e `LiveEmBreve` continuam em uso (Plano e fallback da Live).
- ⬜ Atualizar `PARIDADE.md` com o estado final.

## 5. Verificação (critério de "feito")

Uma tela está feita quando:
1. O build passa sem erro.
2. A captura de tela no celular mostra: cores, raio de cantos, bordas, tipografia e ícones iguais ao site.
3. Os textos da tela são os mesmos do site (sem copy inventada).
4. Não há Material (`Icons.Filled`, `OutlinedTextField`, `Card` padrão) visível na tela.
5. Commit e push feitos.

## 6. Pendências de dados e funcionalidades (não são visuais)

- Configuração do WhatsApp no app (hoje só status).
- Compartilhar planejamento (imagem, texto, PDF).
- MUVO Live completo: ajuste de saldo, rebalanceamento e simulador.
- Notificações push para avisos.
- Edição completa de parcelamentos.
- Histórico do assistente.
- Telas que o app não tem: Proventos, Relatórios, Imposto de Renda, Simular, Configurações completas.

## 7. Bloqueios

(preenchido durante a execução)

## 8. Registro de execução

| Data | Etapa | Resultado | Commit |
|---|---|---|---|
| 2026-11-08 | Plano de rota criado | Este arquivo | (este commit) |
