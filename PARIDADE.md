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
| 0 | Base: tokens, `SiteCard`, `SiteTabs`, `SiteRow`, ícones lucide (81) em todo o app e barra inferior | Feito e verificado (commit a11daa7) |
| 1 | Início: cabeçalho, planejamento, totais, renda passiva, distribuição, contas, parcelamentos | Feito e verificado no celular (commit e938ee5) |
| 2 | Plano: cabeçalho dos grupos com ícones, chips, tiles, itens | Resumo, tiles e itens prontos |
| 3 | Investir: ações, catálogo, contas, lançamentos, abas | Carteira e abas prontas |
| 4 | Metas: herói, cards, explicação | Feito e verificado (commit de Metas) |
| 5 | Mais, login (logo), vídeos, parcelamentos, avisos | Mais e vídeos verificados no celular; parcelamentos com cartões e textos do site (botões ainda do Material); login compilado com o logo do site (af68ae8), não verificado na tela porque exige sair da conta; avisos com cartões e textos do site, não verificado na tela |

## Pendências de visual (próxima rodada)

- Botões do Material que ainda não seguem o site: "Novo parcelamento", "Pagar parcela" / "Desfazer parcela", botões de ação do Investir ("Aplicar / resgatar", "Comprar / vender", "Nova conta") e "Novo grupo" / "Copiar mês" do Plano.
- Chips do Material (FilterChip) em filtros de Vídeos, Investir (Ações/FIIs) e Mais (perfil de investidor).
- Abas Contas, Catálogo e Lançamentos do Investir: não conferidas na tela depois da troca de estilo.
- Cabeçalho dos grupos do Plano: conferir o alinhamento dos ícones à direita.
- Verificar o login na tela (sair da conta e entrar de novo, com a senha digitada por você).

## Fora desta rodada (funcionalidades, não visual)

- Configuração do WhatsApp no app (hoje só mostra status).
- Compartilhar planejamento (imagem, texto, PDF).
- MUVO Live.
- Notificações push para avisos.
- Edição completa de parcelamentos.
- Histórico do assistente.
