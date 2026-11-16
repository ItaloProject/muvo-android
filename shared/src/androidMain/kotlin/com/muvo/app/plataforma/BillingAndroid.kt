package com.muvo.app.plataforma

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Google Play Billing. O app só abre a compra e entrega o token: quem decide o acesso é o servidor,
 * que confere a compra direto com o Google (veja /api/billing/google-play).
 */
private object LojaAndroid {
    private var cliente: BillingClient? = null
    private var compraEmAndamento: CompletableDeferred<ResultadoCompra>? = null
    private val detalhes = mutableMapOf<String, ProductDetails>()

    private val ouvinte = PurchasesUpdatedListener { resultado, compras ->
        val espera = compraEmAndamento ?: return@PurchasesUpdatedListener
        val saida = when (resultado.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val compra = compras?.firstOrNull()
                when {
                    compra == null -> ResultadoCompra.Erro("A compra não foi concluída.")
                    compra.purchaseState == Purchase.PurchaseState.PENDING -> ResultadoCompra.Pendente
                    compra.purchaseState == Purchase.PurchaseState.PURCHASED ->
                        ResultadoCompra.Ok(compra.products.firstOrNull().orEmpty(), compra.purchaseToken)
                    else -> ResultadoCompra.Erro("A compra não foi concluída.")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> ResultadoCompra.Cancelada
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> ResultadoCompra.Erro("Você já assina este plano. Toque em \"Restaurar compra\".")
            else -> ResultadoCompra.Erro("Não foi possível comprar agora. Tente de novo em instantes.")
        }
        espera.complete(saida)
    }

    /** Conecta à loja (uma vez) e devolve o cliente pronto, ou null se a Play Store não estiver disponível. */
    suspend fun conectar(): BillingClient? {
        cliente?.takeIf { it.isReady }?.let { return it }
        val novo = BillingClient.newBuilder(PlataformaAndroid.contexto)
            .setListener(ouvinte)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
        val pronto = suspendCancellableCoroutine { continuacao ->
            novo.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(resultado: BillingResult) {
                    if (continuacao.isActive) continuacao.resume(resultado.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    cliente = null
                }
            })
        }
        if (!pronto) return null
        cliente = novo
        return novo
    }

    suspend fun planos(ids: List<String>): List<PlanoDaLoja> {
        val c = conectar() ?: return emptyList()
        val produtos = ids.map {
            QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.SUBS).build()
        }
        val resultado = c.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(produtos).build())
        if (resultado.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        return resultado.productDetailsList.orEmpty().mapNotNull { produto ->
            detalhes[produto.productId] = produto
            val oferta = ofertaSemTeste(produto) ?: return@mapNotNull null
            val fase = oferta.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
            PlanoDaLoja(produto.productId, produto.name, fase.formattedPrice)
        }.sortedBy { ids.indexOf(it.produtoId) }
    }

    /** A oferta normal (sem período de teste da loja: o teste do Muvo é controlado por nós). */
    private fun ofertaSemTeste(produto: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val ofertas = produto.subscriptionOfferDetails.orEmpty()
        return ofertas.firstOrNull { it.pricingPhases.pricingPhaseList.size == 1 } ?: ofertas.firstOrNull()
    }

    suspend fun comprar(produtoId: String, contaId: String): ResultadoCompra {
        val atividade = PlataformaAndroid.atividade?.get() ?: return ResultadoCompra.Erro("Não foi possível abrir a loja agora.")
        val c = conectar() ?: return ResultadoCompra.Erro("A Google Play não está disponível neste aparelho.")
        if (detalhes[produtoId] == null) planos(listOf(produtoId))
        val produto = detalhes[produtoId] ?: return ResultadoCompra.Erro("Plano indisponível na loja.")
        val oferta = ofertaSemTeste(produto) ?: return ResultadoCompra.Erro("Plano indisponível na loja.")
        val espera = CompletableDeferred<ResultadoCompra>()
        compraEmAndamento = espera
        val parametros = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(produto).setOfferToken(oferta.offerToken).build()),
            )
            // O Google devolve este identificador junto com a compra; o servidor só libera se for o da conta que pediu.
            .setObfuscatedAccountId(contaId)
            .build()
        val abriu = c.launchBillingFlow(atividade, parametros)
        if (abriu.responseCode != BillingClient.BillingResponseCode.OK) {
            compraEmAndamento = null
            return ResultadoCompra.Erro("Não foi possível abrir a compra agora.")
        }
        return try {
            espera.await()
        } finally {
            compraEmAndamento = null
        }
    }

    suspend fun ativas(): List<ResultadoCompra.Ok> {
        val c = conectar() ?: return emptyList()
        val resultado = c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        if (resultado.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        return resultado.purchasesList
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            .mapNotNull { compra -> compra.products.firstOrNull()?.let { ResultadoCompra.Ok(it, compra.purchaseToken) } }
    }
}

actual fun lojaDisponivel(): Boolean = true

actual suspend fun planosDaLoja(produtoIds: List<String>): List<PlanoDaLoja> = LojaAndroid.planos(produtoIds)

actual suspend fun comprarPlano(produtoId: String, contaId: String): ResultadoCompra = LojaAndroid.comprar(produtoId, contaId)

actual suspend fun comprasAtivasDaLoja(): List<ResultadoCompra.Ok> = LojaAndroid.ativas()
