package com.muvo.app.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector

/** Vídeo público do YouTube da curadoria do site. */
data class Video(val title: String, val description: String, val youtubeId: String, val duration: String, val channel: String, val channelUrl: String)

/** Trilha de aprendizado com seus vídeos. */
data class Track(val id: String, val title: String, val subtitle: String, val icon: ImageVector, val videos: List<Video>)

/** Até 10 minutos é resumo; acima disso vai para Aulas completas. */
const val QUICK_MAX_SECONDS = 600

/** Duração "mm:ss" ou "h:mm:ss" em segundos. */
fun durationSeconds(duration: String): Int = duration.split(":").fold(0) { total, part -> total * 60 + (part.toIntOrNull() ?: 0) }

/** Catálogo gerado a partir de src/app/videos/catalog.ts do site. Mantenha os dois em sincronia. */
val TRACKS: List<Track> = listOf(
    Track("comece", "Comece por aqui", "O básico para dar o primeiro passo", Icons.Filled.School, listOf(
        Video("O que saber antes de começar a investir", "Os conceitos que evitam os erros mais comuns de quem está começando.", "NMTmXh4855c", "8:10", "O Primo Rico", "https://www.youtube.com/@primorico"),
        Video("Renda fixa e renda variável: qual a diferença?", "Os dois grandes grupos de investimento em pouco mais de 2 minutos.", "_2ofTSJX13Y", "2:16", "B3", "https://www.youtube.com/@bolsadobrasil"),
        Video("Como funcionam os juros compostos", "Por que o tempo é o maior aliado de quem investe.", "SpyWH9U15Ek", "7:32", "Investidor Sardinha l Raul Sena", "https://www.youtube.com/@investidorsardinha"),
        Video("Descubra o seu perfil de investidor", "Conservador, moderado ou arrojado: o que muda na hora de escolher.", "8V71ilZWkVI", "5:29", "Suno", "https://www.youtube.com/@GrupoSuno"),
        Video("Diversificação de investimentos", "Por que não colocar todos os ovos na mesma cesta.", "MvQCrfqMC5c", "6:46", "André Bona", "https://www.youtube.com/@andrebona"),
        Video("O que é uma corretora e como ela funciona", "O papel da corretora entre você e os investimentos.", "fCbjTTqjrUc", "4:55", "Universidade Financeira", "https://www.youtube.com/@univfinanceira"),
        Video("Poupança ou CDB a 100% do CDI?", "A comparação de rendimento para o dinheiro que precisa de resgate rápido.", "JlB2MOuheEg", "6:57", "André Bona", "https://www.youtube.com/@andrebona"),
        Video("Os 3 maiores erros do investidor iniciante", "O que evitar nos primeiros meses investindo.", "15-Y6LZ4bPw", "7:04", "Tiago Reis", "https://www.youtube.com/@TiagoReisYT"),
        Video("Como definir objetivos financeiros", "Transformar sonhos em metas com valor e prazo.", "CPeQs7CAaZQ", "9:20", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Dá para investir todo mês no mesmo lugar?", "Como funcionam os aportes mensais no CDB, na LCI e no Tesouro Direto.", "Dz-PmIONG6U", "8:57", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Os 8 passos para a independência financeira", "O caminho do primeiro orçamento até viver de renda.", "I3PWmziav6E", "7:46", "SejaUmaPessoaMelhor", "https://www.youtube.com/@sejaumapessoamelhor"),
        Video("Como investir com pouco dinheiro", "Por onde começar quando o valor disponível é pequeno.", "qBgK1tRAPzA", "9:18", "O Primo Rico", "https://www.youtube.com/@primorico"),
        Video("Aula completa para quem não sabe por onde começar a investir", "Do zero: reserva, renda fixa, renda variável e a ordem certa para começar.", "Q6x0xnI0uCg", "20:21", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Guia básico para começar a investir com pouco dinheiro", "O caminho para sair da poupança mesmo com valores pequenos.", "JtDrb2BPBf4", "10:08", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Como montar uma carteira de investimentos para iniciantes", "Diversificação na prática: quanto colocar em cada tipo de investimento.", "eMDgWLWOX84", "24:08", "O Primo Rico", "https://www.youtube.com/@primorico"),
    )),
    Track("organize", "Organize seu dinheiro", "Orçamento, economia e reserva antes de investir", Icons.Filled.AccountBalanceWallet, listOf(
        Video("Educação financeira para iniciantes: o que é e como começar", "Pilares básicos: receitas, despesas, reserva e uso consciente do crédito.", "7NNsg7N6__Q", "3:51", "Alfa | Safra Financeira", "https://www.youtube.com/@AlfaConsignado"),
        Video("O que é educação financeira", "Uma introdução ilustrada sobre como usar melhor o dinheiro.", "CB5zuxQl5ro", "9:13", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Como construir um orçamento inteligente", "Os passos para saber quanto entra, quanto sai e quanto sobra.", "UxKLoTbskyM", "4:46", "Gustavo Cerbasi", "https://www.youtube.com/@GustavocerbasiBr"),
        Video("A regra mais simples para gerenciar seu dinheiro", "Um jeito fácil de dividir a renda entre gastos, lazer e investimentos.", "6jPetoI0PLY", "8:09", "Breno Perrucho - Jovens de Negócios", "https://www.youtube.com/@jovensdenegocios"),
        Video("Regra 50/30/20 e outras dicas para sobrar dinheiro", "Necessidades, desejos e investimentos em proporções simples.", "gs5sIpCZ1K8", "4:42", "BTG Pactual", "https://www.youtube.com/@btgpactual"),
        Video("Como administrar e organizar o dinheiro", "Métodos tirados dos principais livros de finanças pessoais.", "V7z5bC4GOQI", "9:20", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Controle financeiro pessoal no caderno", "Como anotar os gastos sem planilha nem aplicativo.", "vSalOkoX9G8", "5:06", "Ju Oliveira Finanças", "https://www.youtube.com/@juoliveirafinancas"),
        Video("Como economizar mudando a mentalidade", "Hábitos que fazem o dinheiro durar até o fim do mês.", "bnMIu5e3H2Q", "5:52", "SejaUmaPessoaMelhor", "https://www.youtube.com/@sejaumapessoamelhor"),
        Video("Uma dica para quem não consegue economizar", "Um método prático para começar a poupar todo mês.", "5URGPNVLcT0", "6:17", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Como economizar ganhando pouco", "As lições do livro O Homem Mais Rico da Babilônia.", "3OjcYFEhlrQ", "6:09", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Educação financeira para adolescentes", "Conceitos de dinheiro explicados para quem está começando a vida.", "uiUp3DpU8pI", "5:47", "Moneytoons", "https://www.youtube.com/@Moneytoons-fi7pq"),
        Video("Tudo sobre reserva de emergência", "Para que serve, quanto guardar e quando usar.", "shfYMvEXqm4", "6:55", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Quanto ter na reserva de emergência", "Uma conta simples para saber o tamanho certo da sua reserva.", "RBpvCwvshnc", "6:38", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Melhor lugar para a reserva de emergência", "Segurança e resgate rápido: onde deixar o dinheiro guardado.", "m9tKdU1Vh-g", "8:47", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Orçamento familiar de forma simples", "Como montar um orçamento e comparar o planejado com o realizado.", "_LetMq26HJU", "10:10", "Taí Souza", "https://www.youtube.com/@Taisouzaaaa"),
        Video("Onde investir a reserva de emergência", "Tesouro Selic, CDB de liquidez diária ou fundo DI: qual rende mais.", "HgubixK-zbI", "19:54", "Bruno Perini - Você MAIS Rico", "https://www.youtube.com/@brunoperini"),
        Video("Como formar a reserva de emergência em 3 fases", "Do primeiro valor guardado até a reserva completa, com exemplos ilustrados.", "Dnl6Y4jghbo", "12:26", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
    )),
    Track("dividas", "Dívidas e crédito", "Cartão, cheque especial, financiamento e como sair do vermelho", Icons.Filled.CreditCard, listOf(
        Video("Crédito rotativo: o que é e como funciona", "O que acontece quando a fatura do cartão não é paga inteira.", "MKNq57ERk1k", "4:59", "Brayan Souza", "https://www.youtube.com/@brayansouza6209"),
        Video("Juros do cartão de crédito: como calcular", "Quanto a dívida do cartão cresce mês a mês.", "aMOb6GC5B1U", "3:12", "Inter", "https://www.youtube.com/@interbr"),
        Video("Cheque especial: como funciona e quanto custa", "Os juros do limite da conta e quando ele vira armadilha.", "ByiNh1qmM14", "5:30", "Serasa Ensina", "https://www.youtube.com/@serasa"),
        Video("Custo Efetivo Total: o que é", "O número que mostra o preço real de um empréstimo, além dos juros.", "A7LzmWagNrs", "4:40", "Serasa Ensina", "https://www.youtube.com/@serasa"),
        Video("Financiamento: tabela SAC ou Price?", "A diferença entre as parcelas e o total pago em cada sistema.", "3Q28IqAsaIU", "6:09", "100 Conto", "https://www.youtube.com/@100Conto"),
        Video("Empréstimo consignado: o que é", "Como funciona o desconto direto no salário ou na aposentadoria.", "cZrAedVDTrE", "4:43", "App Renda Fixa", "https://www.youtube.com/@AppRendaFixa"),
        Video("Consórcio vale a pena?", "Como funciona e quando compensa mais do que financiar ou investir.", "iSzeXoFuxJk", "3:23", "Irmãos Dias Podcast", "https://www.youtube.com/@irmaosdiaspodcast"),
        Video("Análise de crédito: como funciona", "O que os bancos olham antes de liberar um empréstimo ou cartão.", "P0yP0M9st2s", "5:09", "Serasa Ensina", "https://www.youtube.com/@serasa"),
        Video("Como sair das dívidas", "Por onde começar quando as contas não fecham.", "CX_DQKthhig", "6:29", "Gustavo Cerbasi", "https://www.youtube.com/@GustavocerbasiBr"),
        Video("Dicas para dar adeus às dívidas", "Negociação, prioridades e como não voltar a se endividar.", "Lt_4QDjNDxc", "9:03", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Cartão de crédito sem ser refém da fatura", "Seis cuidados para usar o cartão a seu favor.", "GtR7O0vApK4", "9:44", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Comprar à vista ou parcelado?", "Quando o desconto à vista vale mais que deixar o dinheiro rendendo.", "QQ4hY6Iup_A", "8:02", "O Primo Primata", "https://www.youtube.com/@OPrimoPrimata"),
        Video("Quando comprar à vista e quando parcelar", "Uma regra prática para decidir sem se enrolar.", "2HhddMqscd0", "5:41", "Gustavo Cerbasi", "https://www.youtube.com/@GustavocerbasiBr"),
        Video("Como sair das dívidas com um plano realista", "Cortes, renegociação e a ordem certa para pagar o que deve.", "8zj0GJKTWwE", "13:07", "O Primo Rico", "https://www.youtube.com/@primorico"),
        Video("Aula sobre cartão de crédito", "Fatura, limite, rotativo e como usar o cartão sem cair em dívida.", "SFVMh69Roas", "17:13", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
    )),
    Track("juros", "Selic, CDI e inflação", "As taxas e índices que movem todos os investimentos", Icons.Filled.Percent, listOf(
        Video("O que é a taxa Selic", "A explicação oficial do Banco Central sobre a taxa básica de juros.", "00DbSCX96wU", "4:22", "Banco Central do Brasil", "https://www.youtube.com/@BancoCentralBR"),
        Video("O que é a taxa Selic e como ela funciona", "Como a Selic afeta o crédito, a inflação e o seu bolso.", "WBNkhIaY7gc", "4:32", "Nexo Jornal", "https://www.youtube.com/@NexojornalBr"),
        Video("Como a Selic afeta a economia", "Por que a taxa sobe ou desce e o efeito nos investimentos.", "pOLfcwCX30k", "7:19", "InfoMoney", "https://www.youtube.com/@infomoney"),
        Video("O que é a taxa CDI", "A taxa que serve de referência para CDB, LCI, LCA e fundos.", "6hDHvr-8Ofo", "5:11", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Selic e CDI: entenda e pare de perder dinheiro", "A diferença entre as duas taxas e o que significa render 100% do CDI.", "R0AQyTIvcvI", "8:24", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Juros simples e juros compostos", "A diferença entre os dois cálculos, com exemplos.", "Uth75BB0ASU", "5:13", "Descomplica", "https://www.youtube.com/@descomplica"),
        Video("Taxa de juros real e nominal", "Quanto o dinheiro rende de verdade depois de descontar a inflação.", "d8A0ra-rKiY", "5:30", "Economia para Iniciantes – com Gabriel Braga", "https://www.youtube.com/@econotime"),
        Video("O que é inflação", "Por que os preços sobem e como isso corrói o seu dinheiro parado.", "GaE_ZiQ3N50", "8:02", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Inflação em menos de 3 minutos", "O Banco Central explica o que é inflação.", "l7znThOnfOM", "2:51", "Banco Central do Brasil", "https://www.youtube.com/@BancoCentralBR"),
        Video("IPCA e INPC: como a inflação é medida", "O IBGE mostra como calcula o índice oficial de inflação do país.", "JVcDZOlIMBk", "5:39", "IBGE", "https://www.youtube.com/@ibgeoficial"),
        Video("IPCA, INPC e IGP-M: os índices de inflação", "O que cada índice mede e onde cada um aparece no dia a dia.", "s0HNfduCidI", "9:07", "InvestNews BR", "https://www.youtube.com/@InvestNewsBR"),
        Video("Diferença entre IGP-M e IPCA", "Por que o aluguel e os investimentos usam índices diferentes.", "o6oZLTouuTQ", "3:52", "Nord Research", "https://www.youtube.com/@nordinvestimentos"),
        Video("O que é a política monetária", "Como o Banco Central usa os juros para controlar a inflação.", "0iUuaJr9EdI", "3:24", "Banco Central do Brasil", "https://www.youtube.com/@BancoCentralBR"),
        Video("Qual é o papel do Banco Central", "As funções do Banco Central e por que ele importa para o seu dinheiro.", "LPGPpj_ZYtI", "3:21", "Banco Central do Brasil", "https://www.youtube.com/@BancoCentralBR"),
        Video("PIB: o que é e como é calculado", "O IBGE explica o indicador que mede o tamanho da economia.", "lVjPv33T0hk", "4:47", "IBGE", "https://www.youtube.com/@ibgeoficial"),
        Video("Aula fácil sobre a taxa Selic", "Quem define a Selic, por que ela muda e como chega ao seu bolso.", "GgBfeGdGZdM", "10:42", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("IPCA e o poder destruidor da inflação", "Como o índice oficial é medido e quanto a inflação corrói o dinheiro parado.", "LLANnZaSdQ0", "10:54", "Clube do Valor", "https://www.youtube.com/@ClubedoValor"),
        Video("Quanto rendem CDI, Selic e IPCA em dinheiro", "Como transformar as porcentagens dos investimentos em reais, passo a passo.", "dss4yx6HVl0", "16:54", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Como funciona a economia", "Juros, inflação, crédito e crescimento ligados em uma explicação só.", "EA2aFfOXPA8", "14:39", "O Primo Rico", "https://www.youtube.com/@primorico"),
    )),
    Track("renda-fixa", "Renda fixa", "CDB, LCI, LCA, Tesouro Direto, debêntures e FGC", Icons.Filled.AccountBalance, listOf(
        Video("O que é renda fixa", "Como funciona emprestar dinheiro em troca de juros.", "NER6scqNqAc", "5:52", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("CDB explicado de forma simples", "O que é, quanto rende e por que tem a garantia do FGC.", "qskeCTIsias", "3:08", "O Primo Primata", "https://www.youtube.com/@OPrimoPrimata"),
        Video("Diferença entre CDB e CDI", "Um é investimento, o outro é taxa: entenda de uma vez.", "pQg47rASBD4", "6:10", "Luciana Fiaux | dominesuasfinancas", "https://www.youtube.com/@lucianafiauxdomine"),
        Video("Tudo sobre renda fixa: LCI, LCA, CDB e LC", "As letras de crédito isentas de imposto e como se comparam ao CDB.", "ysm9ZJ6O67w", "9:34", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("O que é Letra de Câmbio", "O título das financeiras, que também tem a garantia do FGC.", "3RcpnVTr2O4", "3:20", "Rico", "https://www.youtube.com/@Ricocomvc"),
        Video("O que é o FGC e quais investimentos ele protege", "A garantia do Fundo Garantidor de Créditos, os limites e o que fica de fora.", "6bc5vM_XwfA", "4:57", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Liquidez diária ou no vencimento?", "A diferença entre poder resgatar a qualquer dia e esperar o prazo.", "BUXrtS10veI", "4:38", "App Renda Fixa", "https://www.youtube.com/@AppRendaFixa"),
        Video("Carência e vencimento no CDB", "Até quando o dinheiro fica preso e quando o título termina.", "X7pkec-hE-Q", "4:28", "André Bona", "https://www.youtube.com/@andrebona"),
        Video("Prefixado ou pós-fixado: qual escolher?", "Comparação entre CDB, Tesouro e LCI nos dois formatos.", "Pe8o49H13Iw", "9:55", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("O que é o Tesouro Direto", "Como emprestar dinheiro ao governo e os tipos de título.", "K4sq_lKV8H8", "4:52", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Tesouro Selic, Prefixado ou IPCA+?", "Para que serve cada título do Tesouro Direto.", "lv1KnBZHQJw", "6:00", "C6 Bank", "https://www.youtube.com/@C6BankOficial"),
        Video("Como funciona o Tesouro Prefixado", "A taxa combinada na compra e o que acontece no vencimento.", "e5CmRbXFNHI", "6:58", "De Matos Ensina", "https://www.youtube.com/@DeMatos"),
        Video("Tesouro IPCA+: o que é e como funciona", "O título que protege o dinheiro da inflação no longo prazo.", "keLTQioi0WE", "8:48", "Excelência no Bolso", "https://www.youtube.com/@excel%C3%AAncianobolso"),
        Video("Tesouro Renda+ para a aposentadoria", "O título que paga uma renda mensal depois de aposentado.", "Y1Z7PRvXngE", "6:45", "Nath Finanças", "https://www.youtube.com/@nathfinancas"),
        Video("Renda fixa é fixa mesmo?", "Marcação a mercado: por que o valor do título oscila antes do vencimento.", "XZlntkdovfc", "4:37", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("O que são debêntures", "Quando você empresta dinheiro diretamente para uma empresa.", "shj-8dVzU9s", "4:53", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("CRI e CRA explicados de forma simples", "Os títulos ligados a imóveis e ao agronegócio, isentos de imposto.", "hBiDbZUw-Wo", "3:06", "O Primo Primata", "https://www.youtube.com/@OPrimoPrimata"),
        Video("Fundos de renda fixa e fundos DI", "Como funcionam e o que observar antes de investir.", "uhhpYwp2kL0", "8:55", "O Primo Rico", "https://www.youtube.com/@primorico"),
        Video("Tesouro Selic ou fundo DI?", "Rentabilidade, taxas e liquidez lado a lado.", "J6eGgajrVpM", "8:15", "André Bona", "https://www.youtube.com/@andrebona"),
        Video("Como calcular o rendimento da poupança", "A regra de rendimento da poupança, passo a passo.", "nXYnifOxSYA", "4:14", "Prof. Gil Rodrigues", "https://www.youtube.com/@ProfGilRodrigues"),
        Video("Tesouro, CDB, LCI, LCA ou CRI: como comparar", "Como colocar os títulos lado a lado considerando o imposto.", "xjTvtxQAmiM", "9:49", "Investidor Sardinha l Raul Sena", "https://www.youtube.com/@investidorsardinha"),
        Video("Guia da renda fixa: CDB, CDI, Selic, LCI e LCA", "Entenda as siglas que aparecem nos investimentos de renda fixa.", "LLG2RrpMwkA", "17:54", "Bruno Perini - Você MAIS Rico", "https://www.youtube.com/@brunoperini"),
        Video("O que é CDB e quais são os riscos da renda fixa", "Como o CDB funciona, quanto rende e o que pode dar errado.", "zkcpFhsgOaY", "15:50", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("O que são LCI e LCA", "Os títulos isentos de imposto de renda e quando valem mais que o CDB.", "pW6IHuR5Ugw", "15:24", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Tesouro Direto: guia completo para iniciantes", "Como funciona o Tesouro e por onde começar com segurança.", "bolG9pgxEAU", "18:08", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Tesouro Selic e Tesouro IPCA+ para iniciantes", "Para que serve cada título e qual escolher para cada objetivo.", "Dugg9Eb_mhw", "15:54", "Manual da Evolução", "https://www.youtube.com/@manualdaevolucao"),
        Video("Tesouro Selic: passo a passo para investir", "Ideal para reserva de emergência, com liquidez e baixo risco.", "9q8fWrCR2ZI", "10:07", "Luciana Fiaux | dominesuasfinancas", "https://www.youtube.com/@lucianafiauxdomine"),
    )),
    Track("taxas", "Taxas e impostos", "O que é descontado do seu rendimento", Icons.Filled.Receipt, listOf(
        Video("Imposto de renda e IOF nos investimentos", "A tabela regressiva, o IOF nos primeiros 30 dias e o que é isento.", "U2xOmP9w9t8", "6:03", "Douglas Gambim", "https://www.youtube.com/@DouglasGambim"),
        Video("O que é o IOF", "O imposto sobre operações financeiras e quando ele é cobrado.", "5r7kM6ZkYb8", "3:27", "Cooperativas Ailos", "https://www.youtube.com/@SistemaAilos"),
        Video("Come-cotas: o que é e como funciona", "O imposto antecipado que os fundos cobram em maio e novembro.", "e0cIV-BKK8g", "6:36", "T2 Educação", "https://www.youtube.com/@T2educacao"),
        Video("Taxas e impostos nos fundos de investimento", "Taxa de administração, come-cotas e o que sobra para você.", "kjv8XRLDx3U", "7:35", "XP", "https://www.youtube.com/@XP_Oficial"),
        Video("Taxa de administração e taxa de performance", "Quanto os fundos cobram e como isso pesa no resultado ao longo dos anos.", "xBg1GwdYkl0", "7:55", "Tiago Reis", "https://www.youtube.com/@TiagoReisYT"),
        Video("Taxa de custódia: o que é e por que é cobrada", "A taxa da guarda dos seus títulos, como no Tesouro Direto.", "Kn5terf8wa8", "2:41", "Mais Retorno", "https://www.youtube.com/@MaisRetorno"),
        Video("Isenção de 20 mil por mês na venda de ações", "Quando a venda de ações fica livre de imposto e quando não fica.", "sTWqJQ5ik44", "8:10", "Contadora da Bolsa", "https://www.youtube.com/@ContadoradaBolsa"),
        Video("DARF: o que é, quando emitir e como pagar", "A guia para pagar o imposto sobre lucros na bolsa.", "NTpxyw1FduI", "8:38", "Investindo com Lacôrte", "https://www.youtube.com/@InvestindocomLac%C3%B4rte"),
        Video("Como declarar investimentos no imposto de renda", "Onde informar cada investimento na declaração anual.", "_l0Ib5OgTWo", "5:46", "Bruno OM", "https://www.youtube.com/@canalbrunoom"),
        Video("Impostos na renda fixa: IOF e imposto de renda", "Aula completa sobre como cada imposto é calculado e cobrado.", "LZp0FjamLRo", "14:17", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Imposto de renda para investidores", "O que é tributado, o que é isento e como cada investimento entra na declaração.", "OyMsizSuH_E", "18:02", "Jovens na Bolsa | Caroline Francisco", "https://www.youtube.com/@jovensnabolsa"),
    )),
    Track("renda-variavel", "Ações, fundos e ETFs", "Os primeiros passos na renda variável", Icons.Filled.TrendingUp, listOf(
        Video("O que é renda variável", "Por que o retorno não é garantido e como lidar com o risco.", "O9_7uPt3NMI", "4:38", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Como funciona a bolsa de valores", "O que é uma ação e por que o preço sobe e desce, de forma visual.", "zE3MhwFUpnA", "4:44", "Manual do Mundo", "https://www.youtube.com/@manualdomundo"),
        Video("Como funciona o mercado de ações em 5 minutos", "Empresas, investidores e a bolsa explicados de forma simples.", "QYNrr3Di-D0", "4:53", "EconoFácil", "https://www.youtube.com/@_EconoFacil"),
        Video("O que é o Ibovespa", "O principal índice da bolsa brasileira e o que ele mostra.", "FDwictNaJFs", "2:29", "B3", "https://www.youtube.com/@bolsadobrasil"),
        Video("Ações ordinárias e preferenciais", "A diferença entre ações com direito a voto e com preferência nos dividendos.", "TIvuH0X4D_k", "3:03", "AGF", "https://www.youtube.com/@agf-oficial"),
        Video("Como funciona o livro de ofertas", "Como as ordens de compra e venda se encontram no home broker.", "_oVkvTOQvC0", "9:48", "Bruno Perini - Você MAIS Rico", "https://www.youtube.com/@brunoperini"),
        Video("Volatilidade: o que é e como lidar", "Por que os preços oscilam e como usar isso a seu favor.", "dSXY8k1_zGo", "6:35", "Rico", "https://www.youtube.com/@Ricocomvc"),
        Video("Quando os dividendos são pagos", "Data com, data ex e o dia em que o dinheiro cai na conta.", "SYWeYDKybdI", "4:00", "André Bona", "https://www.youtube.com/@andrebona"),
        Video("O que é dividend yield e como calcular", "O indicador que mostra quanto uma ação paga em proventos.", "LpBT4OUuSVo", "3:44", "InfoMoney", "https://www.youtube.com/@infomoney"),
        Video("O que são juros sobre capital próprio", "A outra forma de as empresas distribuírem lucro aos acionistas.", "prwYJrxwKIg", "2:33", "Genial Investimentos", "https://www.youtube.com/@genialinvestimentos"),
        Video("Indicador preço sobre lucro", "Como o preço sobre lucro ajuda a saber se uma ação está cara ou barata.", "mm6yznMWZAM", "8:02", "Tiago Reis", "https://www.youtube.com/@TiagoReisYT"),
        Video("Preço sobre lucro, preço sobre valor patrimonial e retorno sobre patrimônio", "Os indicadores fundamentalistas mais usados, explicados.", "Op1F3sIS6bc", "8:38", "Canal do Will", "https://www.youtube.com/@CanaldoWillbaroukh"),
        Video("IPO e OPA: o que são", "Quando uma empresa abre ou fecha o capital na bolsa.", "m1UxxeQPWzU", "6:26", "Bruno Perini - Você MAIS Rico", "https://www.youtube.com/@brunoperini"),
        Video("O que são small caps", "As empresas menores da bolsa, com mais potencial e mais risco.", "QqgUGMiM82k", "2:48", "Suno", "https://www.youtube.com/@GrupoSuno"),
        Video("O que são BDRs", "Como investir em empresas estrangeiras pela bolsa brasileira.", "IM8lxKHFpdE", "5:50", "Papo de Bolsa", "https://www.youtube.com/@PapodeBolsa"),
        Video("O que são ETFs", "Fundos que seguem um índice e permitem diversificar com pouco dinheiro.", "8E7reA8gJcQ", "2:49", "B3", "https://www.youtube.com/@bolsadobrasil"),
        Video("ETF para iniciantes: o que é e como investir", "Como comprar um ETF e por que ele é uma porta de entrada na bolsa.", "iEIBMnrpnWk", "5:30", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("O que são fundos imobiliários", "Como ganhar com imóveis sem comprar um imóvel inteiro.", "fc8T4qx34W4", "7:45", "Me Poupe!", "https://www.youtube.com/@MePoupe"),
        Video("Fundos imobiliários de tijolo e de papel", "A diferença entre fundos que têm imóveis e fundos que têm títulos.", "_mOxg2Ay6CM", "3:43", "Sávio Investe", "https://www.youtube.com/@savioinveste"),
        Video("Fundos de investimento", "Como funcionam, quem cuida do dinheiro e os principais tipos.", "CDkSJv-s1aY", "8:43", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Fundos multimercado", "Os fundos que misturam renda fixa, ações, câmbio e outros mercados.", "YzNLufo4Iw0", "3:39", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Guia do ETF: o que são e como escolher", "Fundos que seguem um índice e dicas para escolher na B3.", "z2_3yV3nqgY", "10:40", "Professor Mira", "https://www.youtube.com/@ProfessorMira"),
        Video("10 anos investindo em FIIs: o que aprendi", "Lições práticas sobre carteira, vacância e tese de longo prazo.", "xOWMQloIlGM", "21:49", "Finclass - Aprenda a investir do zero", "https://www.youtube.com/@Finclass"),
        Video("Como investir em ações: aula para iniciantes", "O que é uma ação, como comprar e o que analisar antes de escolher.", "qQ1f8o_zF-o", "11:28", "Jovens na Bolsa | Caroline Francisco", "https://www.youtube.com/@jovensnabolsa"),
        Video("Aula sobre fundos imobiliários (FIIs)", "Tijolo, papel e o essencial para começar.", "xQOWiQMzq3M", "1:05:34", "POP SHOW TV", "https://www.youtube.com/@pobreshow"),
    )),
    Track("previdencia", "Aposentadoria e previdência", "Planejar o futuro e entender a previdência privada", Icons.Filled.Savings, listOf(
        Video("Planeje sua aposentadoria", "Quanto juntar e por que começar cedo faz tanta diferença.", "1qYAd3i2W6M", "4:46", "Gustavo Cerbasi", "https://www.youtube.com/@GustavocerbasiBr"),
        Video("Como construir um plano seguro para a aposentadoria", "Os passos para não depender só do INSS.", "RbPUxJJMVIY", "6:14", "Gustavo Cerbasi", "https://www.youtube.com/@GustavocerbasiBr"),
        Video("Previdência privada explicada de forma simples", "PGBL ou VGBL: qual combina com a sua declaração de imposto.", "fdcBQkyeBi4", "3:14", "O Primo Primata", "https://www.youtube.com/@OPrimoPrimata"),
        Video("PGBL e VGBL descomplicados", "A diferença entre os dois planos e para quem cada um serve.", "lUndwv8MZvo", "4:30", "C6 Bank", "https://www.youtube.com/@C6BankOficial"),
        Video("Previdência VGBL: o que é e como funciona", "Como o plano é tributado e quando faz sentido.", "nbXpvfrp8hU", "5:40", "BTG Pactual", "https://www.youtube.com/@btgpactual"),
        Video("Tabela regressiva ou progressiva na previdência?", "Como escolher o regime de imposto do seu plano.", "x2Vi5DudYIg", "8:33", "Grão Investimentos", "https://www.youtube.com/@Graoinvestimentos"),
        Video("VGBL e PGBL: aula sobre previdência privada", "Como cada plano é tributado, as tabelas de imposto e para quem cada um serve.", "hgT2QZBXTKM", "11:59", "T2 Educação", "https://www.youtube.com/@T2educacao"),
        Video("Como se aposentar em 15 anos", "Quanto investir por mês e quanto juntar para viver de renda.", "GuunpX6hIVg", "11:37", "Investidor Sardinha l Raul Sena", "https://www.youtube.com/@investidorsardinha"),
    )),
    Track("exterior", "Exterior e criptomoedas", "Dólar, investimentos fora do Brasil e os riscos das criptomoedas", Icons.Filled.Public, listOf(
        Video("Como investir nos Estados Unidos de forma simples", "Os caminhos para ter investimentos em dólar.", "nMfkXIYzdME", "6:15", "Os Economistas Podcast", "https://www.youtube.com/@oseconomistas"),
        Video("Renda fixa no exterior, em dólar e euro", "Como proteger parte do patrimônio em outras moedas.", "_-Bv_bGkf_g", "9:55", "Primo Pobre", "https://www.youtube.com/@PrimoPobre"),
        Video("Bitcoin e blockchain: como funcionam", "Por que não dá para copiar e colar um bitcoin.", "0Mt16eeCv78", "8:41", "Manual do Mundo", "https://www.youtube.com/@manualdomundo"),
        Video("Quais são os riscos do bitcoin", "Volatilidade, golpes e cuidados antes de comprar criptomoedas.", "JZhT6Ll23Cs", "3:24", "BTC em Portugues", "https://www.youtube.com/@BTCemPortugues"),
        Video("O que são stablecoins", "As criptomoedas atreladas ao dólar e como elas funcionam.", "PRQFgtFZtGg", "3:06", "BTG Pactual", "https://www.youtube.com/@btgpactual"),
        Video("Taxa de câmbio: como funciona", "Por que o dólar sobe e desce e como isso afeta preços e investimentos.", "ygjjcwZLm_4", "11:52", "Gabriela Mosmann", "https://www.youtube.com/@gabimosmann"),
        Video("Bitcoin para leigos", "O básico sobre o que é o bitcoin, como funciona e quais são os riscos.", "HpfCXch-pno", "16:27", "Breno Perrucho - Jovens de Negócios", "https://www.youtube.com/@jovensdenegocios"),
    )),
    Track("protecao", "Proteja seu dinheiro", "Como reconhecer golpes, pirâmides e promessas falsas", Icons.Filled.Shield, listOf(
        Video("Como reconhecer fraudes em investimentos", "Os sinais de pirâmide e de promessas de ganho fácil.", "HQ6OnZZOvhE", "7:22", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Pirâmide financeira explicada de forma simples", "Como o esquema funciona e por que sempre quebra.", "_sck44AlejY", "3:18", "O Primo Primata", "https://www.youtube.com/@OPrimoPrimata"),
        Video("Como reconhecer pirâmides financeiras", "As características que entregam um esquema fraudulento.", "x1WTG89qUp8", "8:04", "Suno Notícias", "https://www.youtube.com/@SunoNot%C3%ADcias"),
        Video("Golpe do falso investimento", "Como identificar e evitar ofertas falsas de investimento.", "srIYGAJJ-bs", "3:51", "C6 Bank", "https://www.youtube.com/@C6BankOficial"),
        Video("O golpe da falsa corretora", "Como funciona o golpe e como conferir se a empresa é autorizada.", "mQk7Nnls4vI", "6:42", "TV Pajuçara", "https://www.youtube.com/@tvpajucara"),
        Video("O que é a CVM e o que ela faz", "O órgão que fiscaliza o mercado e onde conferir quem é autorizado.", "Itd1BqAWE2g", "4:45", "T2 Educação", "https://www.youtube.com/@T2educacao"),
        Video("Fraudes financeiras: como funcionam", "Pirâmides, falsas promessas e os sinais de alerta, explicados pela Anbima.", "rR6xfooSKkk", "11:13", "Anbima", "https://www.youtube.com/@AnbimaBR"),
        Video("Por que as pessoas caem em fraudes financeiras", "Os atalhos da mente que os golpistas usam e como se defender.", "zmTmGfS9pK4", "10:07", "Anbima", "https://www.youtube.com/@AnbimaBR"),
    )),
)
