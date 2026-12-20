package ir.persiancalendar.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.R
import ir.persiancalendar.app.billing.BazaarBillingManager
import ir.persiancalendar.app.billing.BillingManager
import ir.persiancalendar.app.ui.theme.PersianGoldOnPrimary
import ir.persiancalendar.app.ui.theme.persianGoldColor

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun launchAdFreePurchase(
    context: Context,
    onFeedback: (String) -> Unit
) {
    val appCtx = context.applicationContext
    val grantedCallback: () -> Unit = {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                appCtx,
                "نسخه بدون تبلیغ فعال شد — سپاس از حمایت شما!",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    BazaarBillingManager.setOnPremiumGranted(grantedCallback)
    BillingManager.setOnPremiumGranted(grantedCallback)

    val activity = context.findActivity()
    if (activity == null) {
        onFeedback("امکان باز کردن صفحه خرید در این وضعیت وجود ندارد.")
        return
    }

    if (BazaarBillingManager.isBazaarInstalled(context) && activity is ComponentActivity) {
        val launched = BazaarBillingManager.launchPremiumPurchase(
            activity = activity,
            onStatusMessage = onFeedback
        )
        if (launched) return
    }

    if (BillingManager.isReady() && BillingManager.launchPremiumPurchase(activity)) {
        return
    }

    if (!BazaarBillingManager.isBazaarInstalled(context)) {
        BazaarBillingManager.start(appCtx)
        BillingManager.start(appCtx)
        onFeedback("برای خرید از کافه‌بازار باید برنامه کافه‌بازار روی گوشی نصب باشد (یا از گوگل‌پلی متصل شوید).")
    }
}

fun restoreAdFreePurchases(
    context: Context,
    onFeedback: (String) -> Unit
) {
    val appCtx = context.applicationContext
    if (BazaarBillingManager.isBazaarInstalled(context)) {
        BazaarBillingManager.restorePurchases(appCtx) { unlocked ->
            Handler(Looper.getMainLooper()).post {
                if (unlocked) {
                    onFeedback("خرید قبلی شما از کافه‌بازار بازیابی و فعال شد ✓")
                } else {
                    BillingManager.restorePurchases()
                    onFeedback("بررسی خریدهای قبلی انجام شد.")
                }
            }
        }
    } else {
        BillingManager.restorePurchases()
        onFeedback("درخواست بازیابی خریدهای فروشگاهی ارسال شد.")
    }
}

@Composable
fun RemoveAdsSupportCard(
    isPremium: Boolean,
    premiumSource: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gold = persianGoldColor()
    val bazaarInstalled = BazaarBillingManager.isBazaarInstalled(context)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("remove_ads_support_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isPremium) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else gold.copy(alpha = 0.45f)
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(gold.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPremium) Icons.Filled.CheckCircle else Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isPremium) MaterialTheme.colorScheme.primary else gold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.remove_ads_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPremium) stringResource(R.string.remove_ads_subtitle_active)
                        else stringResource(R.string.remove_ads_subtitle_free),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (isPremium) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sourceLabel = when (premiumSource) {
                        "bazaar" -> "فعال‌شده از طریق کافه‌بازار"
                        "billing" -> "فعال‌شده از طریق فروشگاه"
                        else -> "فعال‌شده روی این دستگاه"
                    }
                    Text(
                        text = "نسخه بدون تبلیغ فعال است ($sourceLabel) — سپاس از حمایت شما!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                Text(
                    text = "• حذف دائمی تبلیغات صفحه اصلی تقویم\n• تجربه سریع‌تر و خلوت‌تر\n• حمایت مستقیم از توسعه و به‌روزرسانی بادخزان",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            launchAdFreePurchase(context) { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gold,
                            contentColor = PersianGoldOnPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("remove_ads_purchase_button")
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                bazaarInstalled -> "حذف تبلیغات (کافه‌بازار)"
                                BillingManager.premiumPrice != null -> "حذف تبلیغات — ${BillingManager.premiumPrice}"
                                else -> "حذف تبلیغات و حمایت"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            restoreAdFreePurchases(context) { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("remove_ads_restore_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = "بازیابی خرید قبلی", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun RemoveAdsDialog(
    isPremium: Boolean,
    premiumSource: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val gold = persianGoldColor()
    val bazaarInstalled = BazaarBillingManager.isBazaarInstalled(context)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = if (isPremium) Icons.Filled.CheckCircle else Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = if (isPremium) MaterialTheme.colorScheme.primary else gold,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.remove_ads_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isPremium) {
                    val sourceLabel = when (premiumSource) {
                        "bazaar" -> "خرید از کافه‌بازار"
                        "billing" -> "خرید فروشگاهی"
                        else -> "فعال"
                    }
                    Text(
                        text = "نسخه بدون تبلیغ برای شما فعال است ($sourceLabel). هیچ بنر یا کارت تبلیغاتی در صفحه اصلی نمایش داده نمی‌شود.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "با یک‌بار حمایت از برنامه، تمام بنرها و کاشی‌های تبلیغاتی از صفحه اصلی تقویم برای همیشه حذف می‌شوند.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• بدون نیاز به اشتراک ماهانه (پرداخت یک‌باره)\n• قابلیت بازیابی خودکار پس از نصب مجدد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (!isPremium) {
                Button(
                    onClick = {
                        launchAdFreePurchase(context) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gold,
                        contentColor = PersianGoldOnPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dialog_remove_ads_buy")
                ) {
                    Text(
                        text = if (bazaarInstalled) "خرید از کافه‌بازار" else "پرداخت و حذف تبلیغات",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                TextButton(onClick = onDismiss) { Text("بستن") }
            }
        },
        dismissButton = {
            if (!isPremium) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            restoreAdFreePurchases(context) { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) { Text("بازیابی خرید") }
                    TextButton(onClick = onDismiss) { Text("فعلاً نه") }
                }
            }
        }
    )
}
