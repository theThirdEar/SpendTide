package com.spendtide.app.domain.category

data class DefaultCategory(
    val builtinKey: String,
    val zhName: String,
    val englishName: String,
    val type: CategoryType,
    val iconKey: String,
    val isSystem: Boolean,
)

object DefaultCategories {
    val entries: List<DefaultCategory> =
        listOf(
            DefaultCategory("Other", "其他", "Other", CategoryType.EXPENSE, "other", true),
            DefaultCategory("CanYin", "餐饮", "Dining", CategoryType.EXPENSE, "food", false),
            DefaultCategory("JiaoTong", "交通", "Transport", CategoryType.EXPENSE, "transport", false),
            DefaultCategory("GouWu", "购物", "Shopping", CategoryType.EXPENSE, "shopping", false),
            DefaultCategory("FuShi", "服饰", "Clothing", CategoryType.EXPENSE, "clothing", false),
            DefaultCategory("RiYongPin", "日用品", "Daily essentials", CategoryType.EXPENSE, "daily", false),
            DefaultCategory("YuLe", "娱乐", "Entertainment", CategoryType.EXPENSE, "entertainment", false),
            DefaultCategory("ShiCai", "食材", "Groceries", CategoryType.EXPENSE, "ingredients", false),
            DefaultCategory("LingShi", "零食", "Snacks", CategoryType.EXPENSE, "snacks", false),
            DefaultCategory("YanJiuCha", "烟酒茶", "Drinks & tobacco", CategoryType.EXPENSE, "drinks", false),
            DefaultCategory("XueXi", "学习", "Education", CategoryType.EXPENSE, "education", false),
            DefaultCategory("YiLiao", "医疗", "Health", CategoryType.EXPENSE, "medical", false),
            DefaultCategory("ZhuFang", "住房", "Housing", CategoryType.EXPENSE, "housing", false),
            DefaultCategory("ShuiDianMei", "水电煤", "Utilities", CategoryType.EXPENSE, "utilities", false),
            DefaultCategory("TongXun", "通讯", "Communication", CategoryType.EXPENSE, "communication", false),
            DefaultCategory("RenQing", "人情往来", "Gifts & social", CategoryType.EXPENSE, "gift", false),
            DefaultCategory("OtherIncome", "其他", "Other", CategoryType.INCOME, "other", true),
            DefaultCategory("XinZi", "薪资", "Salary", CategoryType.INCOME, "salary", false),
            DefaultCategory("JiangJin", "奖金", "Bonus", CategoryType.INCOME, "bonus", false),
            DefaultCategory("JieRu", "借入", "Borrowed", CategoryType.INCOME, "borrowing", false),
            DefaultCategory("ShouZhai", "收债", "Debt collected", CategoryType.INCOME, "collection", false),
            DefaultCategory("LiXiShouRu", "利息收入", "Interest", CategoryType.INCOME, "interest", false),
            DefaultCategory(
                "TouZiHuiShou",
                "投资回收",
                "Investment recovery",
                CategoryType.INCOME,
                "investment_return",
                false,
            ),
            DefaultCategory(
                "TouZiShouYi",
                "投资收益",
                "Investment income",
                CategoryType.INCOME,
                "investment_income",
                false,
            ),
            DefaultCategory("YiWaiSuoDe", "意外所得", "Windfall", CategoryType.INCOME, "windfall", false),
        )

    val byKey: Map<String, DefaultCategory> = entries.associateBy { it.builtinKey }

    private val extraIconKeys = setOf("card", "parking", "train", "travel", "trend", "wine")

    val knownIconKeys: Set<String> = entries.mapTo(mutableSetOf()) { it.iconKey } + extraIconKeys

    private val legacyIconKeys: Map<String, String> =
        buildMap {
            this@DefaultCategories.entries.forEach { entry ->
                put(entry.builtinKey, entry.iconKey)
            }
            put("LixiShouRu", "interest")
            put("Card", "card")
            put("Park", "parking")
            put("Train", "train")
            put("Travel", "travel")
            put("Trend", "trend")
            put("Wine", "wine")
        }

    fun iconKeyForLegacyIcon(legacyIcon: String): String? = legacyIconKeys[legacyIcon]
}
