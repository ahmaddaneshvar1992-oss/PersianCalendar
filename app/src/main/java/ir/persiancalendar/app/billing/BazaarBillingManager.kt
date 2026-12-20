package ir.persiancalendar.app.billing

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.request.PurchaseRequest
import ir.persiancalendar.app.R
import ir.persiancalendar.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * مدیریت خرید درون‌برنامه‌ای «حذف تبلیغات (حمایت از برنامه)» در کافه‌بازار با Poolakey.
 *
 * - شناسه محصول در پنل توسعه‌دهندگان کافه‌بازار: premium_unlock (غیرمصرفی / یک‌بار خرید)
 * - اگر کلید عمومی RSA پنل کافه‌بازار در string resource `bazaar_rsa_public_key` تنظیم
 *   شده باشد، اعتبارسنجی امضای محلی به‌صورت خودکار فعال می‌شود.
 * - روی گوشی‌هایی که کافه‌بازار نصب نیست، هیچ استثنا یا کرشی رخ نمی‌دهد.
 */
object BazaarBillingManager {

    private const val TAG = "BazaarBilling"
    const val BAZAAR_PACKAGE = "com.farsitel.bazaar"

    private var payment: Payment? = null
    private var connection: Connection? = null

    @Volatile
    var isConnected: Boolean = false
        private set

    private var onPremiumGranted: (() -> Unit)? = null

    fun isBazaarInstalled(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(BAZAAR_PACKAGE, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(BAZAAR_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    fun setOnPremiumGranted(callback: (() -> Unit)?) {
        onPremiumGranted = callback
    }

    fun start(context: Context) {
        if (!isBazaarInstalled(context)) return
        if (payment != null && isConnected) return
        runCatching {
            val appContext = context.applicationContext
            val rsaKey = appContext.getString(R.string.bazaar_rsa_public_key).trim()
            val securityCheck = if (rsaKey.isNotBlank()) {
                SecurityCheck.Enable(rsaPublicKey = rsaKey)
            } else {
                SecurityCheck.Disable
            }
            val instance = Payment(
                context = appContext,
                config = PaymentConfiguration(localSecurityCheck = securityCheck)
            )
            payment = instance
            connection?.disconnect()
            connection = instance.connect {
                connectionSucceed {
                    isConnected = true
                    Log.d(TAG, "Bazaar billing connected")
                    restorePurchases(appContext)
                }
                connectionFailed { throwable ->
                    isConnected = false
                    Log.w(TAG, "Bazaar billing connection failed", throwable)
                }
                disconnected {
                    isConnected = false
                    Log.w(TAG, "Bazaar billing disconnected")
                }
            }
        }.onFailure { e ->
            isConnected = false
            Log.w(TAG, "Bazaar billing start failed", e)
        }
    }

    fun restorePurchases(context: Context, onResult: ((Boolean) -> Unit)? = null) {
        val p = payment
        if (p == null || !isConnected) {
            onResult?.invoke(false)
            return
        }
        runCatching {
            p.getPurchasedProducts {
                querySucceed { purchases ->
                    val unlocked = purchases.any { it.productId == BillingManager.PREMIUM_PRODUCT_ID }
                    if (unlocked) {
                        grantBazaarPremium(context.applicationContext, notifyUi = false)
                    }
                    onResult?.invoke(unlocked)
                }
                queryFailed { throwable ->
                    Log.w(TAG, "Bazaar restore query failed", throwable)
                    onResult?.invoke(false)
                }
            }
        }.onFailure {
            onResult?.invoke(false)
        }
    }

    fun launchPremiumPurchase(
        activity: ComponentActivity,
        onStatusMessage: (String) -> Unit = {}
    ): Boolean {
        if (!isBazaarInstalled(activity)) {
            onStatusMessage("برنامه کافه‌بازار روی این دستگاه نصب نیست.")
            return false
        }
        val p = payment
        if (p == null || !isConnected) {
            start(activity)
            onStatusMessage("در حال اتصال به کافه‌بازار... چند لحظه دیگر دوباره امتحان کنید.")
            return false
        }
        return runCatching {
            val request = PurchaseRequest(
                productId = BillingManager.PREMIUM_PRODUCT_ID,
                payload = "badkhan_ad_free"
            )
            p.purchaseProduct(
                registry = activity.activityResultRegistry,
                request = request
            ) {
                purchaseFlowBegan {
                    Log.d(TAG, "Bazaar purchase flow began")
                }
                failedToBeginFlow { throwable ->
                    Log.w(TAG, "Bazaar failed to begin flow", throwable)
                    onStatusMessage("امکان باز کردن صفحه پرداخت کافه‌بازار فراهم نشد.")
                }
                purchaseSucceed { purchaseInfo ->
                    if (purchaseInfo.productId == BillingManager.PREMIUM_PRODUCT_ID) {
                        grantBazaarPremium(activity.applicationContext, notifyUi = true)
                    }
                }
                purchaseCanceled {
                    onStatusMessage("پرداخت لغو شد.")
                }
                purchaseFailed { throwable ->
                    Log.w(TAG, "Bazaar purchase failed", throwable)
                    onStatusMessage("پرداخت با خطا مواجه شد. دوباره تلاش کنید.")
                }
            }
            true
        }.getOrElse { e ->
            Log.w(TAG, "Bazaar purchase launch error", e)
            onStatusMessage("خطا در شروع پرداخت کافه‌بازار.")
            false
        }
    }

    private fun grantBazaarPremium(appContext: Context, notifyUi: Boolean) {
        val repo = AppContainer.accountRepo(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                repo.grantDevicePremium("bazaar")
                if (notifyUi) onPremiumGranted?.invoke()
            }
        }
    }
}
