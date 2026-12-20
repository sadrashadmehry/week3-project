package com.mse.expensesplit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.ui.components.*
import com.mse.expensesplit.ui.theme.Dimens
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(groupId: String, onBack: () -> Unit = {}) {
    val group = GroupStore.groupById(groupId)
    var editing by rememberSaveable(groupId) { mutableStateOf(false) }
    val goBack = { if (editing) editing = false else onBack() }
    BackHandler(editing) { editing = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(if (editing) "Add expense" else "Receipt") },
                navigationIcon = {
                    IconButton(onClick = goBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (group == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Group not found")
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(Dimens.ScreenPadding)) {
                if (editing) {
                    ExpenseForm(group, onSaved = { editing = false })
                } else {
                    Receipt(group, onAddExpense = { editing = true })
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ExpenseForm(group: Group, onSaved: () -> Unit) {
    var title by rememberSaveable(group.id) { mutableStateOf("") }
    var amount by rememberSaveable(group.id) { mutableStateOf("") }
    var payerId by rememberSaveable(group.id) { mutableStateOf<String?>(null) }
    var participants by rememberSaveable(group.id) { mutableStateOf(arrayListOf<String>()) }
    var memberName by rememberSaveable(group.id) { mutableStateOf("") }
    var submitted by rememberSaveable(group.id) { mutableStateOf(false) }
    var memberSubmitted by rememberSaveable(group.id) { mutableStateOf(false) }

    val numericAmount = amount.toLongOrNull()
    val payer = group.members.firstOrNull { it.id == payerId }
    val selected = group.members.filter { it.id in participants }
    val titleError = submitted && title.isBlank()
    val amountError = submitted && (numericAmount == null || numericAmount <= 0)
    val payerError = submitted && payer == null
    val participantsError = submitted && selected.isEmpty()
    val memberError = memberSubmitted && memberName.isBlank()

    // SelectInput accepts strings, so distinguish duplicate names while retaining IDs.
    val labels = group.members.mapIndexed { index, member ->
        if (group.members.count { it.name == member.name } > 1) "${member.name} (${index + 1})" else member.name
    }

    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(group.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Dimens.spacingSm))
        FieldError(titleError, "Enter an expense title.") {
            TextInput("Expense title", title, { title = it })
        }
        Spacer(Modifier.height(Dimens.spacingSm))
        FieldError(amountError, "Enter a whole amount greater than zero.") {
            NumberInput("Amount (tomans)", amount, { amount = it })
        }
        Spacer(Modifier.height(Dimens.spacingSm))
        FieldError(payerError, "Select who paid.") {
            SelectInput("Payer", labels, payer?.let { labels[group.members.indexOf(it)] },
                { label -> payerId = group.members[labels.indexOf(label)].id }, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(Dimens.spacingMd))
        Text("Split among", style = MaterialTheme.typography.titleMedium)
        Text("Split equally among selected members.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (group.members.isEmpty()) {
            Text("Add members to split an expense.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        group.members.forEach { member ->
            val checked = member.id in participants
            Row(
                Modifier.fillMaxWidth().height(Dimens.ButtonHeight).toggleable(
                    value = checked, role = Role.Checkbox,
                    onValueChange = { on -> participants = ArrayList(if (on) participants + member.id else participants - member.id) }
                ), verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(
                    uncheckedColor = if (participantsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                ))
                Spacer(Modifier.width(Dimens.spacingMd))
                Text(member.name, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (participantsError) ErrorText("Select at least one participant.")
        Spacer(Modifier.height(Dimens.spacingMd))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                FieldError(memberError, "Enter a name to add a member.") {
                    TextInput("Member name", memberName, { memberName = it })
                }
            }
            SecondaryButton("Add member", modifier = Modifier.padding(top = Dimens.spacingXs), onClick = {
                memberSubmitted = true
                if (memberName.isNotBlank()) {
                    GroupStore.addMember(group.id, memberName.trim())
                    memberName = ""
                    memberSubmitted = false
                }
            })
        }
    }
    Spacer(Modifier.height(Dimens.spacingMd))
    PrimaryButton("Save expense", modifier = Modifier.fillMaxWidth(), onClick = {
        submitted = true
        if (title.isNotBlank() && numericAmount != null && numericAmount > 0 && payer != null && selected.isNotEmpty()) {
            GroupStore.addExpense(group.id, Expense(title = title.trim(), amount = numericAmount,
                paidById = payer.id, participantIds = selected.map { it.id }))
            onSaved()
        }
    })
}

@Composable
private fun FieldError(show: Boolean, message: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    MaterialTheme(colorScheme = if (show) colors.copy(outline = colors.error, primary = colors.error,
        onSurfaceVariant = colors.error) else colors) { content() }
    if (show) ErrorText(message, Modifier.padding(start = Dimens.spacingMd))
}

@Composable
private fun ErrorText(message: String, modifier: Modifier = Modifier) {
    Text(message, modifier, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ColumnScope.Receipt(group: Group, onAddExpense: () -> Unit) {
    val names = group.members.associate { it.id to it.name }
    val transfers = SettlementCalculator.calculateTransfers(group.members, group.expenses)
    val total = group.expenses.fold(java.math.BigInteger.ZERO) { sum, expense -> sum + expense.amount.toBigInteger() }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(Modifier.padding(Dimens.spacingMd)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Dimens.spacingXs))
                Text("Total spent", style = MaterialTheme.typography.bodyMedium)
                Text(money(total), style = MaterialTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.height(Dimens.spacingLg))
        Text("Expenses", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Dimens.spacingSm))
        if (group.expenses.isEmpty()) Text("No expenses yet.", style = MaterialTheme.typography.bodyMedium)
        group.expenses.forEach { expense ->
            ReceiptRow(amount = money(expense.amount), title = expense.title,
                detail = "Paid by ${names[expense.paidById].orEmpty()} · ${expense.participantIds.size} participants")
            Spacer(Modifier.height(Dimens.ListItemSpacing))
        }
        Spacer(Modifier.height(Dimens.spacingLg))
        Text("Who pays whom", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(Dimens.spacingSm))
        Text("Payments that settle all balances.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Dimens.spacingSm))
        if (transfers.isEmpty()) Text("No payments to settle.", style = MaterialTheme.typography.bodyMedium)
        transfers.forEach { transfer ->
            ReceiptRow(amount = money(transfer.amount), title = "${names[transfer.fromId]} pays ${names[transfer.toId]}")
            Spacer(Modifier.height(Dimens.ListItemSpacing))
        }
    }
    Spacer(Modifier.height(Dimens.spacingMd))
    PrimaryButton("Add expense", onAddExpense, Modifier.fillMaxWidth())
}

@Composable
private fun ReceiptRow(title: String, amount: String, detail: String? = null) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.heightIn(min = if (detail == null) Dimens.ButtonHeight - Dimens.spacingXs else Dimens.RowHeight)
            .padding(horizontal = Dimens.CornerRadius, vertical = Dimens.spacingSm), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = if (detail == null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            Text(amount, style = MaterialTheme.typography.bodyMedium,
                color = if (detail == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

private fun money(amount: Number): String = "${NumberFormat.getIntegerInstance(Locale.US).format(amount)} tomans"
