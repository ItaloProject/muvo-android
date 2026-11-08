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
| 0 | Base: tokens, `SiteCard`, `SiteTabs`, ícones lucide (79) | Ícones prontos; componentes parciais |
| 1 | Início: cabeçalho, planejamento, totais, renda passiva, distribuição, contas, parcelamentos | Feito e verificado no celular (commit e938ee5) |
| 2 | Plano: cabeçalho dos grupos com ícones, chips, tiles, itens | Resumo, tiles e itens prontos |
| 3 | Investir: ações, catálogo, contas, lançamentos, abas | Carteira e abas prontas |
| 4 | Metas: herói, cards, explicação | Feito e verificado (commit de Metas) |
| 5 | Mais, login (logo), vídeos, parcelamentos, avisos | Pendente |

## Fora desta rodada (funcionalidades, não visual)

- Configuração do WhatsApp no app (hoje só mostra status).
- Compartilhar planejamento (imagem, texto, PDF).
- MUVO Live.
- Notificações push para avisos.
- Edição completa de parcelamentos.
- Histórico do assistente.
