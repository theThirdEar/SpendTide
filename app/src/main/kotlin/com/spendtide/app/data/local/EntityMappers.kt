package com.spendtide.app.data.local

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.backup.PlannedCategory
import com.spendtide.app.domain.category.CategoryType
import java.time.Instant

internal fun CategoryEntity.toDomain(): LedgerCategory =
    LedgerCategory(
        id = id,
        type = CategoryType.valueOf(type),
        iconKey = iconKey,
        sortOrder = sortOrder,
        isSystem = isSystem,
        builtinKey = builtinKey,
        name = name,
        legacyUniqueName = legacyUniqueName,
        archivedAt = archivedAt?.let(Instant::ofEpochMilli),
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
    )

internal fun LedgerCategory.toEntity(now: Instant): CategoryEntity =
    CategoryEntity(
        id = id,
        builtinKey = builtinKey,
        name = name,
        legacyUniqueName = legacyUniqueName,
        iconKey = iconKey,
        type = type.name,
        sortOrder = sortOrder,
        isSystem = isSystem,
        archivedAt = archivedAt?.toEpochMilli(),
        createdAt = (createdAt ?: now).toEpochMilli(),
        updatedAt = (updatedAt ?: now).toEpochMilli(),
    )

internal fun PlannedCategory.toEntity(now: Instant): CategoryEntity =
    CategoryEntity(
        id = id,
        builtinKey = builtinKey,
        name = name,
        legacyUniqueName = legacyUniqueName,
        iconKey = iconKey,
        type = type.name,
        sortOrder = sortOrder,
        isSystem = isSystem,
        archivedAt = archivedAt?.toEpochMilli(),
        createdAt = now.toEpochMilli(),
        updatedAt = now.toEpochMilli(),
    )

internal fun RecordEntity.toDomain(): LedgerRecord =
    LedgerRecord(
        id = id,
        categoryId = categoryId,
        type = CategoryType.valueOf(type),
        amountMinor = amountMinor,
        note = note,
        occurredAt = Instant.ofEpochMilli(occurredAt),
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        externalRef = externalRef,
    )

internal fun LedgerRecord.toEntity(): RecordEntity =
    RecordEntity(
        id = id,
        categoryId = categoryId,
        type = type.name,
        amountMinor = amountMinor,
        note = note,
        occurredAt = occurredAt.toEpochMilli(),
        createdAt = requireNotNull(createdAt) { "Record $id has no createdAt" }.toEpochMilli(),
        updatedAt = requireNotNull(updatedAt) { "Record $id has no updatedAt" }.toEpochMilli(),
        externalRef = externalRef,
    )
