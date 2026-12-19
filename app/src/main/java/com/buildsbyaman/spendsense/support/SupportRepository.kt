package com.buildsbyaman.spendsense.support

import android.app.Activity
import com.android.billingclient.api.BillingClient.BillingResponseCode as Code
import com.android.billingclient.api.Purchase.PurchaseState
import kotlinx.coroutines.flow.StateFlow

internal val supportIds = listOf("support_small", "support_medium", "support_large", "support_xlarge")

internal enum class Notice {
    Cancelled, Pending, Thanks, Owned, Retrying, Unavailable, Configuration, Failed
}

internal data class SupportState(
    val prices: Map<String, String> = emptyMap(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val notice: Notice? = null,
    val pendingPurchase: Boolean = false,
    val purchasesChecked: Boolean = false,
)

internal fun SupportState.loadingCatalog(): SupportState = copy(
    loading = true,
    prices = emptyMap(),
    notice = notice.takeIf { it == Notice.Pending },
)

internal fun SupportState.afterQuery(pending: Boolean, consuming: Boolean): SupportState = copy(
    busy = consuming,
    pendingPurchase = pending,
    purchasesChecked = true,
    notice = when {
        pending -> Notice.Pending
        notice == Notice.Pending || notice == Notice.Owned || notice == Notice.Retrying -> null
        else -> notice
    },
)

internal interface SupportRepository {
    val state: StateFlow<SupportState>
    fun recover()
    fun load()
    fun buy(activity: Activity, id: String)
}

internal enum class Action { Ignore, Pending, Consume }

internal fun purchaseAction(products: List<String>, state: Int): Action {
    if (products.isEmpty() || !products.all { it in supportIds }) return Action.Ignore
    return when (state) {
        PurchaseState.PURCHASED -> Action.Consume
        PurchaseState.PENDING -> Action.Pending
        else -> Action.Ignore
    }
}

internal fun retryDelay(attempt: Int): Long? = if (attempt in 0..4) 1000L shl attempt else null

internal fun failure(code: Int) = when (code) {
    Code.USER_CANCELED -> Notice.Cancelled
    Code.ITEM_ALREADY_OWNED -> Notice.Owned
    Code.BILLING_UNAVAILABLE, Code.ITEM_UNAVAILABLE, Code.FEATURE_NOT_SUPPORTED -> Notice.Unavailable
    Code.DEVELOPER_ERROR -> Notice.Configuration
    Code.NETWORK_ERROR, Code.SERVICE_DISCONNECTED, Code.SERVICE_UNAVAILABLE, Code.ERROR -> Notice.Retrying
    else -> Notice.Failed
}
