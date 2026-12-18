package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.EntryKind
import com.example.ui.components.BudgetProgressCard
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.categoryIcon
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.MoneyTrackUiState

@Composable
fun BudgetsScreen(
    uiState: MoneyTrackUiState,
    onAddBudgetClick: () -> Unit,
    onEditBudget: (Budget) -> Unit,
    onDeleteBudget: (Budget) -> Unit,
    onAddCategoryClick: () -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onSeedStarterCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoryMap = uiState.categories.associateBy { it.id }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "budgets_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Budgets", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Track spending caps against category limits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = onAddBudgetClick,
                        modifier = Modifier.testTag("add_budget_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Budget")
                    }
                }
            }

            if (uiState.budgets.isEmpty()) {
                item(key = "empty_budgets") {
                    EmptySectionCard(
                        icon = Icons.Rounded.PieChart,
                        title = "No budgets configured",
                        subtitle = "Create a monthly or weekly cap for any category.",
                        actionLabel = "Add Budget",
                        onActionClick = onAddBudgetClick,
                    )
                }
            } else {
                items(uiState.budgets, key = { it.id }) { budget ->
                    val spent = uiState.transactions
                        .filter { it.categoryId == budget.categoryId && it.type == EntryKind.EXPENSE.name }
                        .sumOf { it.amountCents }
                    BudgetProgressCard(
                        budget = budget,
                        category = categoryMap[budget.categoryId],
                        spentCents = spent,
                        currencyCode = uiState.settings.currencyCode,
                        onClick = { onEditBudget(budget) },
                        onDelete = { onDeleteBudget(budget) },
                    )
                }
            }

            item(key = "categories_header") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Categories", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${uiState.categories.size} active categories",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onAddCategoryClick,
                        modifier = Modifier.testTag("add_category_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Category")
                    }
                }
            }

            if (uiState.categories.isEmpty()) {
                item(key = "empty_categories") {
                    EmptySectionCard(
                        icon = Icons.Rounded.Category,
                        title = "No categories yet",
                        subtitle = "Add custom categories or restore the default starter set.",
                        actionLabel = "Add Starter Categories",
                        onActionClick = onSeedStarterCategories,
                    )
                }
            } else {
                items(uiState.categories, key = { it.id }) { category ->
                    val color = FormatUtils.parseColorHex(category.colorHex, MaterialTheme.colorScheme.primary)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category.iconKey),
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(category.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = EntryKind.fromRaw(category.kind).label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteCategory(category) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete category",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
