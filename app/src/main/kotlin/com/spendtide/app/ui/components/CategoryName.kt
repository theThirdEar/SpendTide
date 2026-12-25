package com.spendtide.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerCategory

@Composable
internal fun categoryDisplayName(category: LedgerCategory?): String {
    val customName = category?.name
    val builtinKey = category?.builtinKey
    return when {
        customName != null -> customName
        builtinKey != null -> stringResource(CATEGORY_NAME_RES[builtinKey] ?: R.string.unknown_category)
        else -> stringResource(R.string.unknown_category)
    }
}

private val CATEGORY_NAME_RES =
    mapOf(
        "Other" to R.string.category_other,
        "OtherIncome" to R.string.category_other,
        "CanYin" to R.string.category_food,
        "JiaoTong" to R.string.category_transport,
        "GouWu" to R.string.category_shopping,
        "FuShi" to R.string.category_clothing,
        "RiYongPin" to R.string.category_daily,
        "YuLe" to R.string.category_entertainment,
        "ShiCai" to R.string.category_ingredients,
        "LingShi" to R.string.category_snacks,
        "YanJiuCha" to R.string.category_drinks,
        "XueXi" to R.string.category_education,
        "YiLiao" to R.string.category_medical,
        "ZhuFang" to R.string.category_housing,
        "ShuiDianMei" to R.string.category_utilities,
        "TongXun" to R.string.category_communication,
        "RenQing" to R.string.category_gift,
        "XinZi" to R.string.category_salary,
        "JiangJin" to R.string.category_bonus,
        "JieRu" to R.string.category_borrowing,
        "ShouZhai" to R.string.category_collection,
        "LiXiShouRu" to R.string.category_interest,
        "TouZiHuiShou" to R.string.category_investment_return,
        "TouZiShouYi" to R.string.category_investment_income,
        "YiWaiSuoDe" to R.string.category_windfall,
    )
