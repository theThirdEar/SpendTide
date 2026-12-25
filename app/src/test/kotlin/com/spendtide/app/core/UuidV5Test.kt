package com.spendtide.app.core

import com.spendtide.app.domain.category.BuiltinCategoryIds
import com.spendtide.app.domain.category.DefaultCategories
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class UuidV5Test {
    @Test
    fun matchesRfc4122V5TestVector() {
        val namespace = UUID.fromString("6ba7b810-9dad-11d1-80b4-00c04fd430c8")

        assertEquals(
            "2ed6657d-e927-568b-95e1-2665a8aea6a2",
            UuidV5.generate(namespace, "www.example.com").toString(),
        )
    }

    @Test
    fun builtinCategoryIdsAreFrozenUuidV5Values() {
        val expected =
            mapOf(
                "Other" to "addab635-b905-595e-a1d8-3337682f1ce3",
                "CanYin" to "c73d3f2b-a31b-5d72-85eb-65009216bd5b",
                "JiaoTong" to "4f56f3cd-af0b-59ef-b575-42826f081942",
                "GouWu" to "59e4a05e-a473-56f3-84d0-017b9dff9856",
                "FuShi" to "b40b130c-e085-552f-bea0-029aad9edd2b",
                "RiYongPin" to "fd0a62d8-58aa-5cca-a65c-7c879cf452d7",
                "YuLe" to "fc73cf8a-6221-5d47-ae1d-29306680c9e0",
                "ShiCai" to "011852f5-18ad-55f4-9419-8f6d5fc4af6d",
                "LingShi" to "89565e78-dd77-589e-b3da-45e1b4df77c9",
                "YanJiuCha" to "e01b7a70-0346-5edd-b225-686720715dac",
                "XueXi" to "6162c863-cbc9-5666-87a1-e91a1aeb32ff",
                "YiLiao" to "0db06dad-4e59-5d40-bf85-8392c19951f9",
                "ZhuFang" to "0c0deeac-f96a-53a6-a717-d9ac0bf60de5",
                "ShuiDianMei" to "7020f78b-f693-5166-814e-bf6aca6d6f53",
                "TongXun" to "9d85b17d-9d74-5883-b530-c84d9c6a7e59",
                "RenQing" to "810a8d0c-378f-5019-94da-a8cc229ebe22",
                "OtherIncome" to "9282827d-9d06-5589-9efe-1d277bb8f507",
                "XinZi" to "42d84192-2903-5eb4-880b-29a7d918498d",
                "JiangJin" to "2487858b-aab6-5fa7-8784-1e2b5843a3d5",
                "JieRu" to "20d29c61-7a03-5218-9eb9-8ca674368bd9",
                "ShouZhai" to "665041db-12f4-58e4-9bbe-d68d6b0c512e",
                "LiXiShouRu" to "05ba3391-5d59-5932-961a-81b184b0e203",
                "TouZiHuiShou" to "5189f928-8329-555c-9042-c2e57686e35e",
                "TouZiShouYi" to "1c6ef365-2075-5d34-801d-266ed7ed4c25",
                "YiWaiSuoDe" to "592925cd-97f3-5499-94c6-c633d5d3deae",
            )

        assertEquals(25, expected.size)
        assertEquals(
            expected,
            DefaultCategories.entries.associate { entry ->
                entry.builtinKey to BuiltinCategoryIds.forKey(entry.builtinKey)
            },
        )
        expected.values.forEach { id ->
            assertEquals(5, UUID.fromString(id).version())
        }
    }
}
