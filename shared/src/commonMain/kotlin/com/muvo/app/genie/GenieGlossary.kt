package com.muvo.app.genie

data class TermPoint(val label: String, val value: String)

data class GlossaryTerm(
    val id: String,
    val name: String,
    val category: String,
    val aliases: List<String>,
    val text: String,
    val points: List<TermPoint> = emptyList(),
    val related: List<String> = emptyList(),
)

val GLOSSARY_TERMS: List<GlossaryTerm> = listOf(
    GlossaryTerm(
        id = "aporte",
        name = "Aporte",
        category = "Conceitos básicos",
        aliases = listOf("aporte", "aportes", "aportar"),
        text = "É o dinheiro que você coloca nos investimentos. Fazer aportes todo mês, mesmo pequenos, costuma pesar mais no resultado final do que tentar acertar o melhor investimento.",
        points = listOf(TermPoint("Na prática", "Separar uma parte da renda assim que recebe garante que o aporte aconteça.")),
        related = listOf("juros-compostos", "rebalanceamento"),
    ),
    GlossaryTerm(
        id = "renda-ativa",
        name = "Renda ativa",
        category = "Conceitos básicos",
        aliases = listOf("renda ativa"),
        text = "É o dinheiro que entra pelo seu trabalho: salário, vendas, serviços ou comissões. Se você parar de trabalhar, essa renda para.",
        related = listOf("renda-passiva", "aporte"),
    ),
    GlossaryTerm(
        id = "renda-passiva",
        name = "Renda passiva",
        category = "Conceitos básicos",
        aliases = listOf("renda passiva"),
        text = "É o dinheiro que os seus investimentos geram sem você trabalhar por ele, como juros de renda fixa, dividendos de ações e rendimentos de fundos imobiliários.",
        points = listOf(TermPoint("Meta do Muvo", "A aba Metas calcula quanto falta de patrimônio para a sua renda passiva pagar a renda desejada.")),
        related = listOf("dividendos", "fiis", "renda-ativa"),
    ),
    GlossaryTerm(
        id = "juros-compostos",
        name = "Juros compostos",
        category = "Conceitos básicos",
        aliases = listOf("juros compostos", "juro composto"),
        text = "São os juros que rendem sobre o valor inicial e também sobre os juros dos meses anteriores. Quanto mais tempo o dinheiro fica aplicado, mais rápido o valor cresce.",
        points = listOf(TermPoint("O segredo", "Tempo e constância nos aportes fazem mais diferença do que buscar uma taxa milagrosa.")),
        related = listOf("juros-simples", "aporte", "horizonte"),
    ),
    GlossaryTerm(
        id = "inflacao",
        name = "Inflação (IPCA)",
        category = "Indicadores",
        aliases = listOf("inflacao", "ipca"),
        text = "É a subida geral dos preços ao longo do tempo, que faz o dinheiro comprar menos coisas. O Índice Nacional de Preços ao Consumidor Amplo (IPCA) é o índice oficial da inflação no Brasil.",
        points = listOf(TermPoint("Atenção", "Se um investimento rende menos que a inflação, você está perdendo poder de compra.")),
        related = listOf("tesouro-ipca", "rentabilidade-real"),
    ),
    GlossaryTerm(
        id = "selic",
        name = "Taxa Selic",
        category = "Indicadores",
        aliases = listOf("selic", "taxa selic"),
        text = "É a taxa básica de juros da economia brasileira, definida pelo Banco Central. Quando a Selic sobe, a renda fixa paga mais; quando cai, os investimentos seguros rendem menos e os empréstimos tendem a baratear.",
        related = listOf("cdi", "tesouro-selic", "poupanca"),
    ),
    GlossaryTerm(
        id = "cdi",
        name = "CDI (Certificado de Depósito Interbancário)",
        category = "Indicadores",
        aliases = listOf("cdi", "certificado de deposito interbancario", "porcentagem do cdi"),
        text = "Taxa que os bancos cobram uns dos outros em empréstimos de um dia, que anda sempre muito próxima da Selic. É a principal régua da renda fixa: dizer que um investimento rende 100% do CDI significa que acompanha essa taxa.",
        points = listOf(TermPoint("Referência", "Para a reserva de emergência, busque pelo menos 100% do CDI com liquidez diária.")),
        related = listOf("selic", "cdb", "lci-lca"),
    ),
    GlossaryTerm(
        id = "tesouro-direto",
        name = "Tesouro Direto",
        category = "Renda fixa",
        aliases = listOf("tesouro direto"),
        text = "Programa do governo federal para qualquer pessoa comprar títulos públicos pela internet a partir de valores baixos. São os investimentos mais seguros do país porque quem garante o pagamento é o próprio governo.",
        related = listOf("tesouro-selic", "tesouro-ipca", "custodia"),
    ),
    GlossaryTerm(
        id = "tesouro-selic",
        name = "Tesouro Selic",
        category = "Renda fixa",
        aliases = listOf("tesouro selic", "lft"),
        text = "Título público que acompanha a taxa Selic, com baixa oscilação e resgate em dias úteis. É o lugar clássico da reserva de emergência.",
        points = listOf(TermPoint("Custo", "Isento da taxa de custódia da bolsa para quem tem até R$ 10 mil aplicados nele.")),
        related = listOf("reserva-emergencia", "selic", "liquidez"),
    ),
    GlossaryTerm(
        id = "tesouro-ipca",
        name = "Tesouro IPCA+",
        category = "Renda fixa",
        aliases = listOf("tesouro ipca", "ntn b"),
        text = "Título público que paga a inflação (IPCA) mais uma taxa fixa combinada na compra, protegendo o poder de compra no longo prazo. Ideal para objetivos distantes, como aposentadoria.",
        points = listOf(TermPoint("Cuidado", "Se resgatar antes do vencimento, o preço oscila bastante conforme o mercado.")),
        related = listOf("inflacao", "marcacao-mercado", "horizonte"),
    ),
    GlossaryTerm(
        id = "cdb",
        name = "CDB (Certificado de Depósito Bancário)",
        category = "Renda fixa",
        aliases = listOf("cdb", "cdbs", "certificado de deposito bancario"),
        text = "É um título emitido por um banco: você empresta dinheiro para o banco e recebe de volta com juros. Costuma render uma porcentagem do CDI e tem a proteção do Fundo Garantidor de Créditos.",
        points = listOf(TermPoint("Imposto", "Paga Imposto de Renda sobre o rendimento (de 22,5% a 15% conforme o prazo).")),
        related = listOf("cdi", "fgc", "lci-lca", "imposto-renda"),
    ),
    GlossaryTerm(
        id = "lci-lca",
        name = "LCI e LCA",
        category = "Renda fixa",
        aliases = listOf("lci", "lca", "letra de credito imobiliario", "letra de credito do agronegocio"),
        text = "Títulos de banco ligados ao setor imobiliário (LCI) e ao agronegócio (LCA). Para incentivar esses setores, o rendimento é isento de Imposto de Renda para pessoas físicas, além de contar com a garantia do Fundo Garantidor de Créditos.",
        points = listOf(TermPoint("Como comparar", "Uma LCI a 90% do CDI costuma render o mesmo que um CDB acima de 105% do CDI, porque não paga imposto.")),
        related = listOf("cdb", "fgc", "carencia", "imposto-renda"),
    ),
    GlossaryTerm(
        id = "fgc",
        name = "FGC (Fundo Garantidor de Créditos)",
        category = "Renda fixa",
        aliases = listOf("fgc", "fundo garantidor", "fundo garantidor de creditos"),
        text = "É uma proteção que devolve o seu dinheiro caso o banco quebre, até R$ 250 mil por CPF e por instituição financeira, limitado a R$ 1 milhão a cada 4 anos.",
        points = listOf(
            TermPoint("Cobertos", "Poupança, CDB, RDB, LCI, LCA e LC."),
            TermPoint("Não cobertos", "Fundos de investimento, ações, fundos imobiliários, debêntures, CRI, CRA e Tesouro Direto (que tem garantia do governo)."),
        ),
        related = listOf("cdb", "lci-lca", "diversificacao"),
    ),
    GlossaryTerm(
        id = "poupanca",
        name = "Poupança",
        category = "Renda fixa",
        aliases = listOf("poupanca", "caderneta de poupanca"),
        text = "Aplicação mais tradicional do país, isenta de Imposto de Renda, mas que rende menos que quase toda a renda fixa segura (cerca de 0,5% ao mês + Taxa Referencial quando a Selic está acima de 8,5%) e só credita rendimento no aniversário mensal.",
        points = listOf(TermPoint("Alternativa", "Um CDB de liquidez diária a 100% do CDI ou o Tesouro Selic rendem todo dia útil e pagam bem mais, mesmo depois do imposto.")),
        related = listOf("tesouro-selic", "cdb", "reserva-emergencia"),
    ),
    GlossaryTerm(
        id = "acoes",
        name = "Ações",
        category = "Renda variável",
        aliases = listOf("acao", "acoes"),
        text = "São pequenas partes de uma empresa negociadas na bolsa de valores. Ao comprar ações, você vira sócio: ganha se a empresa crescer e se valorizar ou se ela distribuir parte do lucro em dividendos, mas também pode perder se a empresa for mal.",
        related = listOf("dividendos", "fiis", "etfs", "isencao-acoes"),
    ),
    GlossaryTerm(
        id = "dividendos",
        name = "Dividendos",
        category = "Renda variável",
        aliases = listOf("dividendo", "dividendos", "jcp", "juros sobre capital proprio"),
        text = "É a parte do lucro que uma empresa divide com quem tem suas ações. No Brasil, dividendos hoje são isentos de Imposto de Renda para pessoa física; já os Juros sobre Capital Próprio (JCP) têm desconto de 15% na fonte.",
        related = listOf("acoes", "dividend-yield", "renda-passiva"),
    ),
    GlossaryTerm(
        id = "fiis",
        name = "Fundos imobiliários (FIIs)",
        category = "Renda variável",
        aliases = listOf("fii", "fiis", "fundo imobiliario", "fundos imobiliarios"),
        text = "Fundos que investem em imóveis (galpões, shoppings, escritórios) ou títulos ligados ao setor imobiliário. Costumam pagar rendimentos mensais que, na maioria dos casos para pessoa física, são isentos de Imposto de Renda.",
        points = listOf(TermPoint("Atenção", "O preço da cota sobe e desce na bolsa todo dia, como uma ação.")),
        related = listOf("dividend-yield", "preco-valor-patrimonial", "renda-passiva"),
    ),
    GlossaryTerm(
        id = "etfs",
        name = "ETFs (fundos de índice)",
        category = "Renda variável",
        aliases = listOf("etf", "etfs", "fundo de indice", "fundos de indice"),
        text = "Fundos negociados na bolsa que copiam um índice, como o Ibovespa ou o S&P 500 americano. Com uma única compra, você já fica diversificado em dezenas ou centenas de empresas.",
        related = listOf("ibovespa", "diversificacao", "acoes"),
    ),
    GlossaryTerm(
        id = "reserva-emergencia",
        name = "Reserva de emergência",
        category = "Estratégia e risco",
        aliases = listOf("reserva de emergencia", "reserva", "emergencia"),
        text = "Dinheiro guardado para imprevistos (perda de emprego, doença, conserto urgente), equivalente a 6 meses dos seus gastos — ou 12 meses se sua renda varia muito. Deve ficar em algo seguro e que dê para sacar na hora, como Tesouro Selic ou CDB de liquidez diária a 100% do CDI.",
        points = listOf(TermPoint("Não serve", "LCI, LCA e CDB com carência não servem porque você não consegue sacar em uma urgência.")),
        related = listOf("liquidez", "tesouro-selic", "pos-fixado"),
    ),
    GlossaryTerm(
        id = "diversificacao",
        name = "Diversificação",
        category = "Estratégia e risco",
        aliases = listOf("diversificacao", "diversificar"),
        text = "É não colocar todo o dinheiro em um único investimento, banco ou empresa. Assim, se uma parte cair ou der problema, o restante segura a carteira.",
        related = listOf("rebalanceamento", "etfs", "horizonte"),
    ),
    GlossaryTerm(
        id = "liquidez",
        name = "Liquidez",
        category = "Estratégia e risco",
        aliases = listOf("liquidez", "liquidez diaria"),
        text = "É a facilidade e a velocidade para transformar um investimento em dinheiro na conta sem perder valor. Liquidez diária (D+0 ou D+1) quer dizer que cai no mesmo dia ou no dia útil seguinte.",
        related = listOf("reserva-emergencia", "carencia", "tesouro-selic"),
    ),
    GlossaryTerm(
        id = "horizonte",
        name = "Horizonte de investimento",
        category = "Estratégia e risco",
        aliases = listOf("horizonte de investimento", "horizonte do investimento", "horizonte"),
        text = "É o tempo que o dinheiro vai ficar investido antes de você precisar dele. Objetivos de curto prazo pedem renda fixa conservadora; objetivos de longo prazo aceitam mais renda variável.",
        related = listOf("renda-fixa", "renda-variavel", "diversificacao"),
    ),
    GlossaryTerm(
        id = "perfil-investidor",
        name = "Perfil de investidor",
        category = "Estratégia e risco",
        aliases = listOf("perfil de investidor", "perfil do investidor", "suitability", "perfil de risco"),
        text = "É a classificação do quanto de risco e oscilação você aceita: conservador, moderado ou arrojado. Bancos e corretoras são obrigados a perguntar antes de oferecer investimentos.",
        points = listOf(TermPoint("No Muvo", "O assistente de investimentos usa o seu perfil para sugerir a divisão da carteira.")),
        related = listOf("diversificacao", "rebalanceamento"),
    ),
    GlossaryTerm(
        id = "rebalanceamento",
        name = "Rebalanceamento",
        category = "Estratégia e risco",
        aliases = listOf("rebalanceamento", "rebalancear carteira", "rebalancear", "rebalanceio", "rebalancear a carteira"),
        text = "É ajustar a carteira de volta para a divisão planejada quando uma parte cresce demais ou de menos. O jeito mais barato é direcionar os próximos aportes para o que ficou abaixo, sem vender.",
        related = listOf("diversificacao", "perfil-investidor", "aporte"),
    ),
    GlossaryTerm(
        id = "juros-simples",
        name = "Juros simples",
        category = "Conceitos básicos",
        aliases = listOf("juros simples", "juro simples"),
        text = "Juros calculados sempre sobre o valor inicial, sem render sobre os juros anteriores. Quase nenhum investimento usa; é útil para entender a diferença para os juros compostos.",
        related = listOf("juros-compostos"),
    ),
    GlossaryTerm(
        id = "rentabilidade-real",
        name = "Rentabilidade real",
        category = "Conceitos básicos",
        aliases = listOf("rentabilidade real", "rendimento real", "ganho real", "juro real", "juros reais"),
        text = "É quanto o investimento rendeu acima da inflação, ou seja, quanto o seu poder de compra cresceu de verdade.",
        points = listOf(TermPoint("Conta", "(1 + rendimento) ÷ (1 + inflação) − 1. Rendendo 12% com inflação de 4,5%, o ganho real é de 7,18%.")),
        related = listOf("inflacao", "tesouro-ipca"),
    ),
    GlossaryTerm(
        id = "rentabilidade-liquida",
        name = "Rentabilidade bruta e líquida",
        category = "Impostos e custos",
        aliases = listOf("rentabilidade liquida", "rentabilidade bruta", "rendimento liquido", "rendimento bruto"),
        text = "A rentabilidade bruta é o que o investimento rende antes de impostos e taxas; a líquida é o que realmente fica com você depois do Imposto de Renda e das taxas.",
        points = listOf(TermPoint("Por que importa", "Para comparar um CDB com uma LCI, compare sempre o líquido.")),
        related = listOf("imposto-renda", "lci-lca", "cdb"),
    ),
    GlossaryTerm(
        id = "imposto-renda",
        name = "Imposto de Renda nos investimentos",
        category = "Impostos e custos",
        aliases = listOf("imposto de renda", "tabela regressiva", "imposto regressivo"),
        text = "Na renda fixa, o imposto incide só sobre o rendimento e cai quanto mais tempo o dinheiro fica aplicado: 22,5% até 180 dias, 20% até 360 dias, 17,5% até 720 dias e 15% acima disso. É descontado automaticamente no resgate.",
        points = listOf(
            TermPoint("Isentos", "LCI, LCA, poupança, debêntures incentivadas e a maioria dos rendimentos de fundos imobiliários."),
            TermPoint("Ações", "15% sobre o lucro nas vendas, com isenção se as vendas de ações no mês somarem até R$ 20 mil."),
        ),
        related = listOf("iof", "rentabilidade-liquida", "isencao-acoes"),
    ),
    GlossaryTerm(
        id = "iof",
        name = "IOF (Imposto sobre Operações Financeiras)",
        category = "Impostos e custos",
        aliases = listOf("iof", "imposto sobre operacoes financeiras"),
        text = "Imposto sobre o rendimento de várias aplicações de renda fixa (CDB, Tesouro, fundos DI etc.) quando o resgate é em menos de 30 dias. Começa em 96% do rendimento no primeiro dia e chega a zero no trigésimo. LCI, LCA e poupança em geral não cobram IOF sobre o rendimento.",
        points = listOf(TermPoint("Dica", "Para não pagar IOF nos produtos sujeitos a ele, deixe o dinheiro aplicado pelo menos 30 dias.")),
        related = listOf("imposto-renda", "liquidez", "lci-lca", "poupanca"),
    ),
    GlossaryTerm(
        id = "come-cotas",
        name = "Come-cotas",
        category = "Impostos e custos",
        aliases = listOf("come cotas", "comecotas"),
        text = "Antecipação do Imposto de Renda em maio e novembro em fundos de renda fixa e multimercado (não vale para fundos de ações, FIIs e ETFs de ações): o fundo reduz cotas para pagar o imposto sobre o rendimento do semestre (alíquota de 15% ou 20% conforme o prazo do fundo).",
        points = listOf(TermPoint("Efeito", "Como parte do rendimento sai antes, sobra menos dinheiro rendendo juros compostos.")),
        related = listOf("fundos-investimento", "imposto-renda"),
    ),
    GlossaryTerm(
        id = "taxa-administracao",
        name = "Taxa de administração",
        category = "Impostos e custos",
        aliases = listOf("taxa de administracao", "taxa de adm"),
        text = "Percentual ao ano cobrado pelos fundos de investimento para pagar a gestão, descontado todo dia do valor das cotas, mesmo quando o fundo não rende.",
        points = listOf(TermPoint("Referência", "Em fundos de renda fixa simples, taxas acima de 1% ao ano costumam comer boa parte do rendimento.")),
        related = listOf("taxa-performance", "fundos-investimento"),
    ),
    GlossaryTerm(
        id = "taxa-performance",
        name = "Taxa de performance",
        category = "Impostos e custos",
        aliases = listOf("taxa de performance", "taxa de desempenho"),
        text = "Parte do lucro cobrada pelo gestor do fundo quando ele rende acima de uma meta, como o CDI ou o Ibovespa. É comum ser 20% do que passar da meta.",
        related = listOf("taxa-administracao", "fundos-investimento"),
    ),
    GlossaryTerm(
        id = "custodia",
        name = "Taxa de custódia",
        category = "Impostos e custos",
        aliases = listOf("taxa de custodia", "custodia"),
        text = "Taxa pela guarda dos seus títulos e ativos. No Tesouro Direto é de 0,20% ao ano; no Tesouro Selic, só sobre o que passar de R$ 10 mil. Muitas corretoras não cobram nada pela custódia de ações.",
        related = listOf("tesouro-direto"),
    ),
    GlossaryTerm(
        id = "isencao-acoes",
        name = "Isenção na venda de ações",
        category = "Impostos e custos",
        aliases = listOf("isencao de acoes", "isencao das acoes", "isencao para acoes", "isencao na venda de acoes", "isencao de vinte mil"),
        text = "Quem vende ações no mercado à vista somando até R$ 20 mil em vendas no mês não paga Imposto de Renda sobre o lucro. Acima disso, paga 15% sobre o lucro.",
        points = listOf(TermPoint("Não vale para", "Day trade, fundos imobiliários e ETFs, que pagam imposto sobre qualquer lucro.")),
        related = listOf("acoes", "darf", "day-trade"),
    ),
    GlossaryTerm(
        id = "darf",
        name = "DARF (Documento de Arrecadação de Receitas Federais)",
        category = "Impostos e custos",
        aliases = listOf("darf", "documento de arrecadacao de receitas federais"),
        text = "Guia para pagar impostos à Receita Federal. Na bolsa, você mesmo emite e paga o DARF até o último dia útil do mês seguinte à venda com lucro tributável.",
        related = listOf("isencao-acoes", "imposto-renda"),
    ),
    GlossaryTerm(
        id = "prefixado",
        name = "Prefixado",
        category = "Renda fixa",
        aliases = listOf("prefixado", "pre fixado", "prefixados"),
        text = "Investimento com taxa definida no dia da aplicação, como 12% ao ano. No vencimento você recebe a taxa contratada; se vender antes, o preço oscila (marcação a mercado) — sobe se os juros caírem e cai se os juros subirem.",
        related = listOf("pos-fixado", "tesouro-prefixado", "marcacao-mercado"),
    ),
    GlossaryTerm(
        id = "pos-fixado",
        name = "Pós-fixado",
        category = "Renda fixa",
        aliases = listOf("pos fixado", "posfixado", "pos fixados"),
        text = "Investimento que acompanha um indicador, como o CDI ou a Selic: se os juros sobem, rende mais; se caem, rende menos. Para a reserva de emergência, use só pós-fixado com liquidez diária (Tesouro Selic ou CDB ~100% do CDI D+0/D+1) — LCI, LCA e CDB com carência não servem para imprevisto.",
        related = listOf("prefixado", "cdi", "tesouro-selic", "liquidez"),
    ),
    GlossaryTerm(
        id = "tesouro-prefixado",
        name = "Tesouro Prefixado",
        category = "Renda fixa",
        aliases = listOf("tesouro prefixado", "tesouro pre fixado", "ltn"),
        text = "Título público com taxa fixa definida na compra. Combina com objetivos com data marcada que coincida com o vencimento.",
        points = listOf(TermPoint("Atenção", "Vender antes do vencimento pode dar prejuízo se os juros tiverem subido (marcação a mercado).")),
        related = listOf("prefixado", "marcacao-mercado", "tesouro-direto"),
    ),
    GlossaryTerm(
        id = "marcacao-mercado",
        name = "Marcação a mercado",
        category = "Renda fixa",
        aliases = listOf("marcacao a mercado", "marcacao de mercado"),
        text = "É a atualização diária do preço de um título pelo valor que o mercado pagaria por ele hoje. Por isso o saldo do Tesouro IPCA+ ou Prefixado pode cair de um dia para o outro, mesmo sendo renda fixa.",
        points = listOf(TermPoint("No vencimento", "Quem leva o título até o fim recebe exatamente a taxa contratada.")),
        related = listOf("tesouro-ipca", "tesouro-prefixado", "vencimento"),
    ),
    GlossaryTerm(
        id = "carencia",
        name = "Carência",
        category = "Renda fixa",
        aliases = listOf("carencia", "periodo de carencia"),
        text = "Prazo mínimo em que o dinheiro fica preso antes de poder ser resgatado. LCI e LCA, por exemplo, costumam ter carência de alguns meses.",
        related = listOf("liquidez", "vencimento", "lci-lca"),
    ),
    GlossaryTerm(
        id = "vencimento",
        name = "Vencimento",
        category = "Renda fixa",
        aliases = listOf("vencimento", "data de vencimento"),
        text = "Data em que o título termina e o dinheiro, com o rendimento combinado, volta para a sua conta.",
        related = listOf("carencia", "marcacao-mercado"),
    ),
    GlossaryTerm(
        id = "debentures",
        name = "Debêntures",
        category = "Renda fixa",
        aliases = listOf("debenture", "debentures", "debenture incentivada", "debentures incentivadas"),
        text = "Títulos emitidos por empresas para captar dinheiro: você empresta para a empresa e recebe juros. As debêntures incentivadas, de infraestrutura, são isentas de Imposto de Renda.",
        points = listOf(TermPoint("Risco", "Não têm a garantia do FGC: se a empresa quebrar, você pode perder o dinheiro.")),
        related = listOf("cri-cra", "fgc"),
    ),
    GlossaryTerm(
        id = "cri-cra",
        name = "CRI e CRA (Certificados de Recebíveis Imobiliários e do Agronegócio)",
        category = "Renda fixa",
        aliases = listOf("cri", "cra", "certificado de recebiveis imobiliarios", "certificado de recebiveis do agronegocio"),
        text = "Títulos de empresas lastreados em dívidas do setor imobiliário (CRI) e do agronegócio (CRA). São isentos de Imposto de Renda para pessoas físicas.",
        points = listOf(TermPoint("Risco", "Não têm a garantia do FGC.")),
        related = listOf("debentures", "lci-lca"),
    ),
    GlossaryTerm(
        id = "lc",
        name = "LC (Letra de Câmbio)",
        category = "Renda fixa",
        aliases = listOf("lc", "letra de cambio", "letras de cambio"),
        text = "Título emitido por financeiras, parecido com o CDB. Costuma pagar taxas maiores e tem a garantia do FGC.",
        related = listOf("cdb", "fgc"),
    ),
    GlossaryTerm(
        id = "rdb",
        name = "RDB (Recibo de Depósito Bancário)",
        category = "Renda fixa",
        aliases = listOf("rdb", "rdbs", "recibo de deposito bancario"),
        text = "Título de banco parecido com o CDB, mas que não pode ser vendido para outra pessoa antes do vencimento. Tem a garantia do FGC e paga Imposto de Renda.",
        related = listOf("cdb", "fgc"),
    ),
    GlossaryTerm(
        id = "ibovespa",
        name = "Ibovespa",
        category = "Renda variável",
        aliases = listOf("ibovespa", "ibov", "indice bovespa"),
        text = "Principal índice da bolsa brasileira: mostra o desempenho médio das ações mais negociadas. Serve de régua para comparar a sua carteira de ações.",
        related = listOf("acoes", "etfs"),
    ),
    GlossaryTerm(
        id = "dividend-yield",
        name = "Dividend yield",
        category = "Renda variável",
        aliases = listOf("dividend yield", "dy", "rendimento de dividendos"),
        text = "Quanto uma ação ou fundo imobiliário pagou de dividendos ou rendimentos nos últimos 12 meses, em relação ao preço atual. Um dividend yield de 8% quer dizer que pagou 8% do preço em um ano.",
        points = listOf(TermPoint("Cuidado", "Um número muito alto pode vir de um pagamento extraordinário ou de uma queda forte no preço.")),
        related = listOf("dividendos", "fiis"),
    ),
    GlossaryTerm(
        id = "preco-lucro",
        name = "P/L (preço sobre lucro)",
        category = "Renda variável",
        aliases = listOf("p l", "preco lucro", "preco sobre lucro"),
        text = "Divide o preço da ação pelo lucro por ação da empresa. Indica em quantos anos o lucro atual pagaria o preço: um P/L baixo pode indicar ação barata, ou uma empresa com problemas.",
        related = listOf("preco-valor-patrimonial", "acoes"),
    ),
    GlossaryTerm(
        id = "preco-valor-patrimonial",
        name = "P/VP (preço sobre valor patrimonial)",
        category = "Renda variável",
        aliases = listOf("p vp", "pvp", "preco sobre valor patrimonial", "preco valor patrimonial"),
        text = "Compara o preço na bolsa com o valor patrimonial (o que a empresa ou o fundo tem de bens menos dívidas). Muito usado em fundos imobiliários: abaixo de 1 indica cota negociada abaixo do valor dos imóveis.",
        related = listOf("preco-lucro", "fiis"),
    ),
    GlossaryTerm(
        id = "bdr",
        name = "BDR (Brazilian Depositary Receipt)",
        category = "Renda variável",
        aliases = listOf("bdr", "bdrs"),
        text = "Certificado negociado na bolsa brasileira que representa ações de empresas estrangeiras, como Apple ou Amazon. É um jeito de investir lá fora em reais.",
        related = listOf("investimento-exterior", "acoes"),
    ),
    GlossaryTerm(
        id = "investimento-exterior",
        name = "Investimento no exterior",
        category = "Renda variável",
        aliases = listOf("investimento no exterior", "investir no exterior", "investimentos no exterior", "investir fora do brasil"),
        text = "Aplicar em ativos de outros países, diretamente por corretoras internacionais ou daqui, por BDRs e ETFs. Diversifica a carteira e protege parte do patrimônio da alta do dólar.",
        related = listOf("bdr", "etfs", "diversificacao"),
    ),
    GlossaryTerm(
        id = "volatilidade",
        name = "Volatilidade",
        category = "Estratégia e risco",
        aliases = listOf("volatilidade", "volatil"),
        text = "É o quanto o preço de um investimento sobe e desce. Ações e criptomoedas são muito voláteis; o Tesouro Selic quase não oscila.",
        related = listOf("horizonte", "perfil-investidor"),
    ),
    GlossaryTerm(
        id = "preco-medio",
        name = "Preço médio",
        category = "Renda variável",
        aliases = listOf("preco medio"),
        text = "É o valor médio pago por ação ou cota somando todas as suas compras, incluindo as taxas. É ele que define se você teve lucro ou prejuízo ao vender, e o imposto a pagar.",
        related = listOf("acoes", "darf"),
    ),
    GlossaryTerm(
        id = "day-trade",
        name = "Day trade e swing trade",
        category = "Renda variável",
        aliases = listOf("day trade", "daytrade", "swing trade"),
        text = "Day trade é comprar e vender o mesmo ativo no mesmo dia; swing trade é segurar por dias ou semanas. São operações de curto prazo, de alto risco, e a maioria das pessoas físicas perde dinheiro com elas.",
        points = listOf(TermPoint("Imposto", "Day trade paga 20% sobre o lucro, sem isenção.")),
        related = listOf("volatilidade", "isencao-acoes"),
    ),
    GlossaryTerm(
        id = "criptomoedas",
        name = "Criptomoedas",
        category = "Renda variável",
        aliases = listOf("criptomoeda", "criptomoedas", "cripto", "criptoativos", "bitcoin"),
        text = "Moedas digitais, como o bitcoin, sem governo ou banco central por trás. São extremamente voláteis: podem subir ou cair mais de 50% em pouco tempo.",
        points = listOf(TermPoint("Se for investir", "Use só uma parte pequena da carteira, que você aceite perder.")),
        related = listOf("volatilidade", "diversificacao"),
    ),
    GlossaryTerm(
        id = "fundos-investimento",
        name = "Fundos de investimento",
        category = "Fundos e previdência",
        aliases = listOf("fundo de investimento", "fundos de investimento", "cotas de fundo"),
        text = "Um condomínio de investidores: o dinheiro de todos é juntado e um gestor profissional decide onde aplicar. Você compra cotas e paga taxa de administração.",
        points = listOf(TermPoint("Compare", "Rendimento líquido, taxa de administração, prazo de resgate e se tem come-cotas.")),
        related = listOf("taxa-administracao", "come-cotas", "multimercado"),
    ),
    GlossaryTerm(
        id = "multimercado",
        name = "Fundo multimercado",
        category = "Fundos e previdência",
        aliases = listOf("multimercado", "fundo multimercado", "fundos multimercado"),
        text = "Fundo que pode investir em várias classes ao mesmo tempo: juros, ações, câmbio e mercado internacional. O resultado depende muito da habilidade do gestor.",
        related = listOf("fundos-investimento", "taxa-performance"),
    ),
    GlossaryTerm(
        id = "previdencia",
        name = "Previdência privada (PGBL e VGBL)",
        category = "Fundos e previdência",
        aliases = listOf("previdencia", "previdencia privada", "pgbl", "vgbl"),
        text = "Fundos para a aposentadoria. No PGBL você deduz até 12% da renda bruta do Imposto de Renda, mas paga imposto sobre todo o valor no resgate; no VGBL não deduz e paga imposto só sobre o rendimento.",
        points = listOf(
            TermPoint("PGBL", "Para quem faz a declaração completa do Imposto de Renda e contribui para o INSS."),
            TermPoint("VGBL", "Para quem faz a declaração simplificada ou já passou do limite de 12%."),
        ),
        related = listOf("imposto-renda", "taxa-administracao", "horizonte"),
    ),
    GlossaryTerm(
        id = "rotativo",
        name = "Rotativo do cartão",
        category = "Dívidas e crédito",
        aliases = listOf("rotativo", "rotativo do cartao", "credito rotativo"),
        text = "É o que acontece quando você paga menos que o total da fatura: o restante vira um empréstimo com os juros mais caros do país. Por lei, só pode ficar no rotativo por um mês, e os juros não podem passar do valor original da dívida.",
        points = listOf(TermPoint("Saída", "Parcelar a fatura ou trocar por um empréstimo mais barato custa menos.")),
        related = listOf("cheque-especial", "cet"),
    ),
    GlossaryTerm(
        id = "cheque-especial",
        name = "Cheque especial",
        category = "Dívidas e crédito",
        aliases = listOf("cheque especial", "limite da conta"),
        text = "Limite que o banco libera quando a conta fica negativa. É cobrado juros desde o primeiro dia, com teto de 8% ao mês por lei, o que passa de 150% ao ano.",
        points = listOf(TermPoint("Saída", "Use a reserva de emergência ou troque por um empréstimo pessoal ou consignado.")),
        related = listOf("rotativo", "consignado", "reserva-emergencia"),
    ),
    GlossaryTerm(
        id = "cet",
        name = "CET (Custo Efetivo Total)",
        category = "Dívidas e crédito",
        aliases = listOf("cet", "custo efetivo total"),
        text = "É o custo real de um empréstimo ou financiamento, somando juros, tarifas, seguros e impostos. Os bancos são obrigados a informar; compare sempre o CET, não só a taxa de juros.",
        related = listOf("consignado", "sac-price"),
    ),
    GlossaryTerm(
        id = "sac-price",
        name = "SAC e Tabela Price",
        category = "Dívidas e crédito",
        aliases = listOf("sac", "tabela sac", "price", "tabela price", "sistema de amortizacao constante"),
        text = "São os dois jeitos mais comuns de pagar um financiamento. No SAC as parcelas começam maiores e caem todo mês; na Price as parcelas são iguais do começo ao fim, mas o total de juros é maior.",
        points = listOf(TermPoint("Calcule", "Pergunte, por exemplo, \"SAC ou Price para 200 mil em 360 meses a 0,8% ao mês\".")),
        related = listOf("cet", "consorcio"),
    ),
    GlossaryTerm(
        id = "consorcio",
        name = "Consórcio",
        category = "Dívidas e crédito",
        aliases = listOf("consorcio", "consorcios"),
        text = "Grupo de pessoas que paga parcelas mensais para comprar um bem; todo mês alguns são contemplados por sorteio ou lance. Não tem juros, mas cobra taxa de administração, e você não sabe quando vai receber.",
        points = listOf(TermPoint("Comparado ao financiamento", "Costuma sair mais barato, mas só serve para quem pode esperar.")),
        related = listOf("sac-price", "cet"),
    ),
    GlossaryTerm(
        id = "consignado",
        name = "Empréstimo consignado",
        category = "Dívidas e crédito",
        aliases = listOf("consignado", "emprestimo consignado", "credito consignado"),
        text = "Empréstimo com as parcelas descontadas direto do salário ou da aposentadoria. Por ter menos risco para o banco, tem um dos juros mais baixos do mercado.",
        points = listOf(TermPoint("Atenção", "A parcela sai antes de o dinheiro chegar na sua conta: não comprometa o orçamento do mês.")),
        related = listOf("cheque-especial", "rotativo", "cet"),
    ),
    GlossaryTerm(
        id = "piramide",
        name = "Pirâmide financeira e golpes",
        category = "Estratégia e risco",
        aliases = listOf("piramide financeira", "piramide", "esquema ponzi", "golpe financeiro", "golpes financeiros"),
        text = "Esquema que promete ganhos altos e garantidos, mas paga os antigos participantes com o dinheiro dos novos, até quebrar. Promessa de retorno garantido muito acima do CDI é o principal sinal de golpe.",
        points = listOf(TermPoint("Como checar", "Veja se a empresa tem registro na Comissão de Valores Mobiliários ou no Banco Central e desconfie de pressa para investir.")),
        related = listOf("fgc", "perfil-investidor"),
    ),
)

private val EXAMPLES: Map<String, String> = mapOf(
    "aporte" to "Quem investe R$ 300 todo dia 5, assim que recebe o salário, está fazendo aportes mensais de R$ 300.",
    "renda-ativa" to "O salário de R$ 4.000 que cai todo mês pelo seu trabalho é renda ativa.",
    "renda-passiva" to "Ter R$ 120 mil em fundos imobiliários que pagam 0,8% ao mês gera cerca de R$ 960 por mês sem você trabalhar por eles.",
    "juros-compostos" to "R$ 10 mil a 1% ao mês viram R$ 11.268 em 1 ano e R$ 33.004 em 10 anos. Com juros simples seriam R$ 22 mil em 10 anos.",
    "inflacao" to "Se a inflação do ano foi 5%, o que custava R$ 100 passa a custar R$ 105. Um investimento que rendeu 4% perdeu poder de compra.",
    "tesouro-selic" to "Com a Selic a 13% ao ano, R$ 10 mil no Tesouro Selic rendem cerca de R$ 1.300 brutos em 1 ano, e você pode resgatar em qualquer dia útil.",
    "tesouro-ipca" to "Um Tesouro IPCA+ que paga IPCA + 6%, num ano de inflação de 4,5%, rende cerca de 10,8% no ano.",
    "cdb" to "R$ 10 mil num CDB a 100% do CDI, com CDI de 13% ao ano, rendem R$ 1.300 brutos em 1 ano; descontado o Imposto de Renda de 20%, ficam R$ 1.040.",
    "cdi" to "Um CDB que paga 110% do CDI, com o CDI a 13% ao ano, rende 14,3% ao ano antes do imposto.",
    "fgc" to "Se você tem R$ 300 mil em CDBs de um banco que quebra, o FGC devolve R$ 250 mil. Com R$ 150 mil em dois bancos diferentes, tudo estaria coberto.",
    "lci-lca" to "Uma LCI a 90% do CDI rende o mesmo que um CDB a cerca de 106% do CDI aplicado por mais de 2 anos, porque não paga Imposto de Renda.",
    "acoes" to "Comprar 100 ações de uma empresa a R$ 30 custa R$ 3.000. Se a ação sobe para R$ 36, você ganha R$ 600, fora os dividendos.",
    "dividendos" to "Uma empresa que paga R$ 2 por ação em dividendos no ano rende R$ 200 para quem tem 100 ações.",
    "fiis" to "Um fundo imobiliário com cota de R$ 100 que paga R$ 0,90 por mês: com 100 cotas, você recebe R$ 90 por mês, sem Imposto de Renda.",
    "etfs" to "Comprando uma cota de um ETF que copia o Ibovespa, você passa a investir nas cerca de 80 maiores empresas da bolsa de uma vez.",
    "reserva-emergencia" to "Quem gasta R$ 3.000 por mês deve ter de R$ 18 mil a R$ 36 mil guardados no Tesouro Selic ou num CDB de liquidez diária.",
    "diversificacao" to "Em vez de colocar R$ 10 mil numa única ação, dividir em Tesouro, CDB, fundos imobiliários e um ETF reduz o estrago se uma delas cair.",
    "liquidez" to "O Tesouro Selic cai na conta no mesmo dia ou no seguinte; um imóvel pode levar meses para virar dinheiro.",
    "horizonte" to "Dinheiro para a viagem do ano que vem vai para a renda fixa; dinheiro para a aposentadoria daqui a 25 anos pode ter uma parte em ações.",
    "iof" to "Resgatar no décimo dia um CDB que rendeu R$ 50 faz o IOF levar R$ 33 (66% do rendimento).",
    "sac-price" to "Em 200 mil por 30 anos a 0,8% ao mês, a primeira parcela do SAC é cerca de R$ 2.156 e a da Price R$ 1.696, mas o SAC economiza mais de R$ 120 mil em juros no total.",
    "rotativo" to "R$ 1.000 deixados no rotativo a 14% ao mês viram R$ 1.140 no mês seguinte.",
    "cheque-especial" to "Ficar R$ 2.000 negativo por um mês a 8% custa R$ 160 só de juros.",
)

fun termExample(term: GlossaryTerm): String? = EXAMPLES[term.id]

private val BY_ID = GLOSSARY_TERMS.associateBy { it.id }

fun termById(id: String): GlossaryTerm? = BY_ID[id]

private val RE_NON_ALNUM = Regex("""[^a-z0-9\s]""")
private val RE_WS_G = Regex("""\s+""")

private fun cleanGlossary(raw: String): String =
    normalize(raw).replace(RE_NON_ALNUM, " ").replace(RE_WS_G, " ").trim()

private data class TermAlias(val term: GlossaryTerm, val alias: String)

private val ALIASES: List<TermAlias> = GLOSSARY_TERMS
    .flatMap { t -> t.aliases.map { a -> TermAlias(t, a) } }
    .sortedByDescending { it.alias.length }

private val ASKS_DEFINITION = Regex(
    """^(?:(?:mas|e|entao|genio|muvo)\s+)?(?:o que (?:e|sao|significa|quer dizer|seria|seriam)|oque (?:e|sao)|que e|qual (?:e )?(?:o significado|a definicao)|significado|significa|defin[ae]|explica|explique|me explica|me explique|como funciona|como funcionam|diferenca|qual a diferenca|qual e a diferenca|me fala (?:sobre|de|do|da|o que e)|fale sobre|fala sobre|o que voce sabe sobre|voce sabe o que e|sabe o que e)\b|\b(?:o que e|o que sao|o que significa|significa o que|e o que)$""",
)
private val ASKS_ADVICE = Regex("""\b(?:melhor|pior|vale a pena|compensa|rende mais|devo|deveria|quanto|onde|quando|recomenda|indica)\b""")
private val FILLER = setOf("o", "a", "os", "as", "e", "ou", "um", "uma", "de", "do", "da", "dos", "das", "entre", "sobre", "que", "eh", "isso", "vs", "versus", "x")
private val VOCAB: Set<String> = GLOSSARY_TERMS
    .flatMap { t -> t.aliases.flatMap { a -> a.split(" ") } }
    .filter { it.length >= 4 }
    .toSet()
private val KEEP_GLOSSARY = setOf(
    "o", "que", "sao", "significa", "quer", "dizer", "seria", "seriam",
    "qual", "significado", "definicao", "defina", "define", "explica",
    "explique", "como", "funciona", "funcionam", "diferenca", "fala",
    "fale", "sobre", "voce", "sabe", "isso", "esse", "essa", "rende",
    "rendem", "rendeu", "minha", "minhas",
)

private fun fixTermTypos(t: String): String = t.split(" ").joinToString(" ") { w ->
    if (w.length < 4 || w in KEEP_GLOSSARY || w in FILLER || w in VOCAB) return@joinToString w
    VOCAB.filter { similar(w, it) }.minByOrNull { distance(w, it) } ?: w
}

private val RE_HAS_DIGIT = Regex("""\d""")

private fun matchTerms(t: String, bare: Boolean): List<GlossaryTerm> {
    if (t.isEmpty() || RE_HAS_DIGIT.containsMatchIn(t)) return emptyList()
    val words = t.split(" ").filter { it.isNotEmpty() }
    if (words.size > 14 || ASKS_ADVICE.containsMatchIn(t)) return emptyList()

    var rest = " $t "
    val hits = mutableListOf<Pair<GlossaryTerm, Int>>()
    for ((term, alias) in ALIASES) {
        val at = rest.indexOf(" $alias ")
        if (at < 0) continue
        rest = rest.substring(0, at) + " " + " ".repeat(alias.length) + " " + rest.substring(at + alias.length + 2)
        if (hits.none { it.first.id == term.id }) hits.add(term to at)
    }
    if (hits.isEmpty()) return emptyList()
    val leftover = rest.trim().split(RE_WS_G).filter { it.isNotEmpty() && it !in FILLER }
    val isBare = leftover.isEmpty()
    if (!ASKS_DEFINITION.containsMatchIn(t) && !(bare && isBare)) return emptyList()
    return hits.sortedBy { it.second }.take(3).map { it.first }
}

fun findTerms(raw: String, bare: Boolean = true): List<GlossaryTerm> {
    val t = cleanGlossary(raw)
    val fixed = fixTermTypos(t)
    val typed = if (fixed != t) matchTerms(fixed, bare) else emptyList()
    return typed.ifEmpty { matchTerms(t, bare) }
}

private val FOLLOW_EXAMPLE = Regex(
    """^(?:(?:me |pode |poderia )?(?:da|de|dar|mostra|mostre|tem|traz)\s+(?:um |uns |algum )?exemplos?|exemplos?|um exemplo|por exemplo|como assim|explica melhor|explique melhor|explica de novo|explica mais simples|mais simples|de um jeito mais simples|nao entendi|nao entendi direito|na pratica|e na pratica|como (?:fica|e) na pratica|tipo o que)(?: genio| muvo)?$""",
)

fun asksExample(raw: String): Boolean = FOLLOW_EXAMPLE.matches(cleanGlossary(raw))

private val RE_PAREN_SUFFIX = Regex("""\s*\(.*\)$""")

fun askAbout(term: GlossaryTerm): String =
    "o que é ${term.name.replace(RE_PAREN_SUFFIX, "")}?"
