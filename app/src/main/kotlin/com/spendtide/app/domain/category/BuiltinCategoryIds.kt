package com.spendtide.app.domain.category

import com.spendtide.app.core.UuidV5
import java.util.UUID

object BuiltinCategoryIds {
    private val namespace: UUID = UUID.fromString("6ba7b811-9dad-11d1-80b4-00c04fd430c8")

    fun forKey(builtinKey: String): String = UuidV5.generate(namespace, "spendtide:category:$builtinKey").toString()
}
