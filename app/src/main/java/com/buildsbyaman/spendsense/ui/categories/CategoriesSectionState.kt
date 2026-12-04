package com.buildsbyaman.spendsense.ui.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.buildsbyaman.spendsense.finance.EntryGroup
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.finance.TransactionType
import com.buildsbyaman.spendsense.ui.components.CategoryColorChoices
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.resolveCategoryColorArgb
import java.util.Locale

internal data class CategoryManagerItem(
    val name: String,
    val type: TransactionType,
    val iconKey: String?,
    val colorArgb: Long,
    val isCustom: Boolean,
    val isBuiltIn: Boolean,
    val totalTransactionCount: Int,
    val totalAmount: Long,
)

internal fun buildCategoryItems(
    ledger: Ledger,
    type: TransactionType,
    groups: List<EntryGroup>? = null,
): List<CategoryManagerItem> {
    val builtInSet = Ledger.builtInCategories(type).toSet()
    val totalsByCategory = if (groups == null) ledger.transactions.asSequence()
        .filter { it.type == type }
        .groupingBy { it.category.ifBlank { Ledger.FallbackCategory }.lowercase(Locale.ROOT) }
        .fold(0L to 0L) { (count, total), entry -> count + 1 to total + entry.amount }
    else groups.asSequence()
        .filter { it.type == type }
        .groupingBy { it.category.ifBlank { Ledger.FallbackCategory }.lowercase(Locale.ROOT) }
        .fold(0L to 0L) { (count, total), group -> count + group.count to total + group.amount }

    return ledger.categoryOptions(type).map { categoryName ->
        val (count, amount) = totalsByCategory[categoryName.lowercase(Locale.ROOT)] ?: (0L to 0L)
        CategoryManagerItem(
            name = categoryName,
            type = type,
            iconKey = ledger.categoryIconKey(categoryName, type),
            colorArgb = resolveCategoryColorArgb(
                name = categoryName,
                customColorArgb = ledger.categoryColorArgb(categoryName, type),
            ),
            isCustom = ledger.isCustomCategory(categoryName, type),
            isBuiltIn = categoryName in builtInSet,
            totalTransactionCount = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            totalAmount = amount,
        )
    }
}

internal data class CategoryEditorTarget(
    val existingName: String?,
    val initialType: TransactionType,
    val initialIconKey: String,
    val initialColorArgb: Long,
)

@androidx.compose.runtime.Stable
internal class CategoriesSectionState(
    initialType: TransactionType = TransactionType.Expense,
) {
    var selectedType by mutableStateOf(initialType)
    var expandedCategory by mutableStateOf<String?>(null)
    var editorTarget by mutableStateOf<CategoryEditorTarget?>(null)
    var pendingDelete by mutableStateOf<CategoryManagerItem?>(null)

    var reordering by mutableStateOf(false)
    var draftOrder by mutableStateOf(emptyList<String>())
    var draggingName by mutableStateOf<String?>(null)
    var draggingOffsetY by mutableFloatStateOf(0f)

    val hasBackAction: Boolean
        get() = reordering || editorTarget != null || pendingDelete != null || expandedCategory != null

    fun handleBack(saving: Boolean) {
        when {
            pendingDelete != null -> pendingDelete = null
            editorTarget != null -> if (!saving) editorTarget = null
            reordering -> cancelReorder()
            expandedCategory != null -> expandedCategory = null
        }
    }

    fun openAddEditor() {
        expandedCategory = null
        editorTarget = CategoryEditorTarget(
            existingName = null,
            initialType = selectedType,
            initialIconKey = HomeGlyph.Categories.name,
            initialColorArgb = CategoryColorChoices.first().first,
        )
    }

    fun enterReorderMode(items: List<CategoryManagerItem>) {
        expandedCategory = null
        draftOrder = items.map { it.name }
        draggingName = null
        draggingOffsetY = 0f
        reordering = true
    }

    fun cancelReorder() {
        reordering = false
        draggingName = null
        draggingOffsetY = 0f
    }

    fun moveDraftItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex || fromIndex !in draftOrder.indices || toIndex !in draftOrder.indices) return
        val mutable = draftOrder.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        draftOrder = mutable
    }
}

@Composable
internal fun rememberCategoriesSectionState(): CategoriesSectionState = rememberSaveable(
    saver = androidx.compose.runtime.saveable.listSaver(
        save = { s ->
            listOf(
                s.selectedType.name,
                s.expandedCategory,
            )
        },
        restore = { saved ->
            CategoriesSectionState(
                initialType = TransactionType.valueOf(saved[0]!!),
            ).apply {
                expandedCategory = saved[1]
            }
        },
    ),
) {
    CategoriesSectionState()
}
