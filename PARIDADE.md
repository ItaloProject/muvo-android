# Paridade visual: Muvo Android x PWA (site)

Referência: CSS e componentes do site em `C:\Users\Italo\IBANK` (`src/app/globals.css`, `tailwind.config.ts`,
`src/components/ui/card.tsx`, `src/components/planejamento/*`, `src/components/investimentos/*`).

## Regras de trabalho

- Cores, bordas, raios, espaçamentos e tamanhos de texto seguem as classes Tailwind do site.
- Ícones: lucide-react do próprio site, gerados em `ui/icons/LucideIcons.kt` (`Lucide.*`), com o mesmo traço de 2px.
- Cada fase: build (`assembleDebug`), instalação no celular, captura de tela, comparação com o código do site,
  commit e push.
- Celular: antes de qualquer toque, confirmar que o Muvo está em primeiro plano (`dumpsys window`).

## Fases

| Fase | Escopo | Estado |
|---|---|---|
| 0 | Base: tokens, `SiteCard`, `SiteTabs`, `SiteRow`, ícones lucide (85) em todo o app e barra inferior | Feito e verificado (commit a11daa7; ícone RotateCcw em 2a79441) |
| 1 | Início: cabeçalho, planejamento, totais, renda passiva, distribuição, contas, parcelamentos | Feito e verificado no celular (commit e938ee5) |
| 2 | Plano: cabeçalho dos grupos com ícones, chips, tiles, itens | Resumo, tiles, itens, diálogos de grupo, item e receitas em folha no estilo do site, estados vazios tracejados. Verificado no celular (0a1e9f9) |
| 3 | Investir (Live): Carteira, Ajustar saldo, Catálogo, Lançamentos, Rebalancear, Simulador, nova caixinha, folha de desfazer, opções de conta | Feito e verificado no celular: hub, caixinhas Turbo e Emergência, lista de movimentações, folhas de conta, detalhe da Bolsa e do ativo. As folhas de operação foram só abertas e fechadas, sem confirmar nada |
| 4 | Metas: herói, cards, explicação, editar meta | Feito e verificado no celular (commits de Metas e 2264fda) |
| 5 | Mais: trocar senha em folha (088ef9f); Vídeos com busca no estilo do site (04c0aa2); Parcelamentos com cartões, passos − e +, nova parcela e exclusão em folha (f1e85ec); avisos com cartões e textos do site | Mais, vídeos e parcelamentos verificados no celular. Avisos compilados, não verificados na tela |
| 6 | Login (logo e campos) | Compilado com o logo do site (af68ae8). Não verificado na tela porque exige sair da conta |
| 7 | Assistente: cabeçalho com avatar e anel, saudação, respostas sem balão, perguntas em balão branco, sugestões e campo no estilo do site (2a79441) | Casca e bolhas verificadas no celular. Cartões de análise ainda não existem no app |
| 8 | Revisão final: remoção de funções sem uso (8207704), atualização deste arquivo | Parcial. Revisão tela por tela pendente |

## Pendências de visual (próxima rodada)

- Revisão tela por tela no celular: Avisos e Login ainda não conferidos depois das últimas mudanças.
- Rebalancear e Simulador: ainda "em breve".
- Verificar o login na tela (sair da conta e entrar de novo, com a senha digitada por você).
- Decisão de produto pendente: a folha de aplicar e resgatar deve debitar do saldo em conta ou aceitar "dinheiro de fora"?


## Plano: Investimentos (visão Live) e Assistente

### Diagnóstico

- **Investimentos:** no celular, o site abre a visão "Live" (`src/components/investimentos/investor-live-view.tsx`, 1770 linhas), com `live-holdings-panel.tsx` (362), `live-money-sheets.tsx` (949), `live-actions.ts` (418), `live-ui.tsx` (124) e `live-icons-3d.tsx` + `.css` (183). O app não tem essa tela: a aba Investir mostra só as sub-abas (Carteira, Contas, Catálogo, Lançamentos), que correspondem às seções secundárias do site.
- **Assistente:** o site usa `src/components/investor-bot.tsx` (1617 linhas), com texto em `text-white/xx`, cartões de análise com barras (`h-1.5 bg-white/[0.08]`), rankings em listas com `divide-y`, avatar com `ring-1 ring-white/15` e títulos em Funnel Display. O app (`ui/BotScreen.kt`, 222 linhas) é um chat simples com bolhas em cores do Material e chips de sugestão.

### Decisão necessária

A aba Investir deve virar a visão Live (como no site) e manter as sub-abas dentro dela, ou continuar como está com a Live como tela separada? Recomendo a primeira opção, para ficar igual ao PWA.

### Fase A: Investimentos (Live)

1. Ler `investor-live-view.tsx` e mapear seções, props e cálculos. Reaproveitar os dados que o app já carrega (contas, lançamentos, trades, cotações, CDI).
2. Cabeçalho e resumo: patrimônio com contagem animada, cards de totais, caixinha.
3. Lista de posições (`HoldingList`, `RealAccountList`): ícones 3D portados como `ImageVector` ou `Canvas`, com os mesmos cantos e bordas.
4. Ações e folhas de dinheiro (`live-money-sheets.tsx`, `live-actions.ts`): aplicar, resgatar, comprar e vender como `ModalBottomSheet`.
5. Verificação: build, instalação, captura de tela de cada seção, comparação com o site, commit e push.

### Fase B: Assistente

1. Casca do chat: cabeçalho com avatar de 36dp e anel fino, título em Funnel Display, subtítulo cinza, fundo e separadores com as cores do site.
2. Bolhas: usuário e assistente com `bg-white/[0.04]` e `text-white/80`, mesmas bordas e espaçamentos.
3. Cartões de análise: barras de 6dp (`bg-white/[0.08]`, preenchimento `bg-white/85`), listas com `divide-y` e números em Funnel Display.
4. Chips de sugestão e botões de ação no mesmo estilo de pílula dos filtros (`SiteControls.kt`).
5. Verificação: conversa de teste no celular, captura de tela, comparação com o site, commit e push.

### Ordem dos botões nas folhas de Investir

No site (`live-money-sheets.tsx`), as folhas de Investir (aplicar, resgatar, compra e venda, atualizar valor, saldo em conta, desfazer) põem o botão principal antes do Cancelar. O `RodapeFolha` do app segue essa ordem de propósito. Já as folhas do Plano, de Parcelamentos e de Metas seguem o site com Cancelar primeiro.

### Fora desta rodada

- Histórico do assistente (persistência) e o restante das funcionalidades listadas acima.

## Fora desta rodada (funcionalidades, não visual)

- Configuração do WhatsApp no app (hoje só mostra status).
- Compartilhar planejamento (imagem, texto, PDF).
- MUVO Live.
- Notificações push para avisos.
- Edição completa de parcelamentos.
- Histórico do assistente.
