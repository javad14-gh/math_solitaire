package com.math.solitaire.presentation.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.math.solitaire.presentation.viewmodel.GameViewModel

object LocaleHelper {

    fun isPersian(context: Context): Boolean {
        return context.packageName.contains("persian", ignoreCase = true) ||
                (try {
                    val buildConfigClass = Class.forName("com.math.solitaire.BuildConfig")
                    val flavorField = buildConfigClass.getField("FLAVOR")
                    val flavor = flavorField.get(null) as? String
                    flavor == "bazaar" || flavor == "myket"
                } catch (e: Exception) {
                    false
                })
    }

    fun toPersianDigits(text: String): String =
        text.map { char ->
            when (char) {
                '0' -> '۰'
                '1' -> '۱'
                '2' -> '۲'
                '3' -> '۳'
                '4' -> '۴'
                '5' -> '۵'
                '6' -> '۶'
                '7' -> '۷'
                '8' -> '۸'
                '9' -> '۹'
                else -> char
            }
        }.joinToString("")

    fun formatNumber(number: Int, isPersian: Boolean): String =
        if (isPersian) toPersianDigits(number.toString()) else number.toString()

    fun formatNumber(text: String, isPersian: Boolean): String =
        if (isPersian) toPersianDigits(text) else text


    fun levelTitle(level: Int, isPersian: Boolean): String =
        if (isPersian) "مرحله ${formatNumber(level, true)}" else "LEVEL $level"

    fun difficulty(diff: String, isPersian: Boolean): String =
        if (!isPersian) diff else when (diff) {
            "Easy" -> "آسان"
            "Medium" -> "متوسط"
            "Hard" -> "سخت"
            "VeryHard" -> "خیلی سخت"
            else -> diff
        }

    fun remainingMovesTitle(isPersian: Boolean): String =
        if (isPersian) "حرکات باقی‌مانده" else "MOVES LEFT"

    fun emptySlot(isPersian: Boolean): String =
        if (isPersian) "خالی" else "Empty"

    fun settingsTitle(isPersian: Boolean): String =
        if (isPersian) "تنظیمات" else "Settings"

    fun privacyPolicy(isPersian: Boolean): String =
        if (isPersian) "حریم خصوصی" else "Privacy Policy"

    fun storeTitle(isPersian: Boolean): String =
        if (isPersian) "فروشگاه" else "Store"

    fun removeAdsTitle(isPersian: Boolean): String =
        if (isPersian) "حذف دائمی تبلیغات" else "REMOVE ADS"


    // Gameplay Dialogs
    fun outOfMovesTitle(isPersian: Boolean): String =
        if (isPersian) "فرصتی دوباره!\u200F" else "Out of Moves!"

    fun outOfMovesPrompt(isPersian: Boolean): String =
        if (isPersian) "${formatNumber(GameViewModel.EXTRA_MOVES_FOR_COINS,true)} حرکت اضافه با دیدن ویدیو یا پرداخت سکه "
        else "${GameViewModel.EXTRA_MOVES_COIN_COST} Altın harcayarak ${GameViewModel.EXTRA_MOVES_FOR_COINS} ek hamle almak ister misiniz?"

    fun restartHourlyPrompt(isPersian: Boolean): String =
        if (isPersian) "ریست رایگان ساعتی‌ات آماده‌ست! بعد از استفاده باید یک ساعت صبر کنی یا سکه بدی یا ویدیو ببینی."
        else "Your hourly free restart is ready! After using it you'll need to wait 1 hour or use coins/a video."

    fun restartNextFreeIn(time: String, isPersian: Boolean): String =
        if (isPersian) "ریست رایگان بعدی: ${formatNumber(time, true)}" else "Next free restart: $time"

    fun giveUp(isPersian: Boolean): String =
        if (isPersian) "انصراف" else "Give Up"

    fun mainMenu(isPersian: Boolean): String =
        if (isPersian) "منوی اصلی" else "Main Menu"

    fun victoryTitle(isPersian: Boolean): String =
        if (isPersian) "عالی بود!\u200F" else "Awesome!"

    fun restartDialogTitle(isPersian: Boolean): String =
        if (isPersian) "شروع مجدد مرحله" else "Restart Level"


    fun restartFreePrompt(isPersian: Boolean): String =
        if (isPersian) "اولین شروع مجدد در هر مرحله رایگان است. دفعات بعد باید سکه بپردازی یا ویدیو ببینی."
        else "Her seviyede ilk yeniden başlatma ücretsizdir. Sonrakiler için altın ödemeniz veya video izlemeniz gerekir."

    fun restartFreeBtn(isPersian: Boolean): String =
        if (isPersian) "شروع مجدد" else "Yeniden Başlat"

    fun continueBtn(isPersian: Boolean): String =
        if (isPersian) "برگشت به بازی" else "Oyuna Devam Et"
    fun restartDialogPrompt(isPersian: Boolean): String =
        if (isPersian) "شروع مجدد اول رایگان بود! برای شروع دوباره این مرحله یکی از روش‌های زیر را انتخاب کنید:" else "First restart was free! Choose an option to restart this level:"

    fun exitDialogTitle(isPersian: Boolean): String =
        if (isPersian) "خروج از مرحله" else "Exit Level"

    fun exitDialogPrompt(isPersian: Boolean): String =
        if (isPersian) "آیا می‌خواهید از این مرحله خارج شوید؟" else "Do you want to exit this level?"

    fun exitDialogDesc(isPersian: Boolean): String =
        if (isPersian) "پیشرفت کلی و سکه‌های شما ذخیره است." else "Your overall progress and coins are saved."

    fun exitStayBtn(isPersian: Boolean): String =
        if (isPersian) "ادامه بازی" else "Continue"

    fun exitLeaveBtn(isPersian: Boolean): String =
        if (isPersian) "خروج" else "Exit"
}

@Composable
fun rememberAppFont(): FontFamily {
    val context = LocalContext.current
    val isPersian = remember(context) { LocaleHelper.isPersian(context) }
    return remember(isPersian) {
        com.math.solitaire.presentation.ui.theme.getAppFontFamily(isPersian)
    }
}
