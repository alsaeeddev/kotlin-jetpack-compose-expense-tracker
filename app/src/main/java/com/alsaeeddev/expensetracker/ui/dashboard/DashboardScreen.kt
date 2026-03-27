package com.alsaeeddev.expensetracker.ui.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alsaeeddev.expensetracker.data.Expense
import com.alsaeeddev.expensetracker.ui.AppViewModelProvider
import com.alsaeeddev.expensetracker.ui.theme.CategoryFood
import com.alsaeeddev.expensetracker.ui.theme.CategoryIncome
import com.alsaeeddev.expensetracker.ui.theme.CategoryTransport
import com.alsaeeddev.expensetracker.ui.theme.ExpenseTrackerTheme
import com.alsaeeddev.expensetracker.utils.PdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.SelectAll
import com.alsaeeddev.expensetracker.ExpenseApplication
import com.alsaeeddev.expensetracker.data.SyncStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit = {},
    viewModel: ExpenseViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {

    val uiState by viewModel.dashboardUiState.collectAsState()
    val filterState by viewModel.filterState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }
    var showActionSheet by remember { mutableStateOf(false) }
    var selectedExpense by remember { mutableStateOf<Expense?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }

    val isInSelectionMode = viewModel.selectedExpenseIds.isNotEmpty()

    val listState = rememberLazyListState()

    val context = LocalContext.current


    BackHandler(enabled = isInSelectionMode) { viewModel.clearSelection() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                exportToPdf(context, it, uiState, filterState)
            }
        }
    }

    if (showRangePicker) {

        var startDate by remember { mutableStateOf<Long?>(null) }
        var endDate by remember { mutableStateOf<Long?>(null) }

        var showStartPicker by remember { mutableStateOf(false) }
        var showEndPicker by remember { mutableStateOf(false) }

        val startPickerState = rememberDatePickerState()
        val endPickerState = rememberDatePickerState()

        // Start Date Picker
        if (showStartPicker) {
            DatePickerDialog(
                onDismissRequest = { showStartPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        startDate = startPickerState.selectedDateMillis
                        showStartPicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showStartPicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(state = startPickerState)
            }
        }

        // End Date Picker
        if (showEndPicker) {
            DatePickerDialog(
                onDismissRequest = { showEndPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        endDate = endPickerState.selectedDateMillis
                        showEndPicker = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showEndPicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(state = endPickerState)
            }
        }

        // Main Dialog
        AlertDialog(
            onDismissRequest = { showRangePicker = false },
            title = { Text("Custom Date") },
            text = {
                Column {

                    //  START DATE FIELD (FIXED)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStartPicker = true }
                    ) {
                        OutlinedTextField(
                            value = startDate?.let { formatDateShort(it) } ?: "",
                            onValueChange = {},
                            label = { Text("Start Date") },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            enabled = false,
                            trailingIcon = {
                                Icon(Icons.Default.CalendarToday, contentDescription = null)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    //  END DATE FIELD (FIXED)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEndPicker = true }
                    ) {
                        OutlinedTextField(
                            value = endDate?.let { formatDateShort(it) } ?: "",
                            onValueChange = {},
                            label = { Text("End Date") },
                            modifier = Modifier.fillMaxWidth(),
                            readOnly = true,
                            enabled = false,
                            trailingIcon = {
                                Icon(Icons.Default.CalendarToday, contentDescription = null)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (startDate != null && endDate != null) {
                            viewModel.setFilter(
                                FilterState.DateRange(startDate!!, endDate!!)
                            )
                            showRangePicker = false
                        }
                    },
                    enabled = startDate != null && endDate != null //  UX improvement
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    /*    if (showRangePicker) {
            val dateRangePickerState = rememberDateRangePickerState(
                initialDisplayMode = DisplayMode.Picker
            )
            DatePickerDialog(
                onDismissRequest = { showRangePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val start = dateRangePickerState.selectedStartDateMillis
                        val end = dateRangePickerState.selectedEndDateMillis
                        if (start != null && end != null) {
                            viewModel.setFilter(FilterState.DateRange(start, end))
                        }
                        showRangePicker = false
                    }) {
                        Text("Apply")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRangePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DateRangePicker(
                    state = dateRangePickerState,
                    title = { Text("Select Date Range", modifier = Modifier.padding(16.dp)) },
                    modifier = Modifier.height(500.dp)
                )
            }
        }*/

    Scaffold(
        topBar = {
            Column {
                if (isInSelectionMode) {
                    TopAppBar(
                        title = {
                            Text(
                                "${viewModel.selectedExpenseIds.size} Selected",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { viewModel.clearSelection() }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel Selection")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                if (viewModel.selectedExpenseIds.size == uiState.expenses.size) viewModel.clearSelection() else viewModel.selectAll()
                            }) {
                                Icon(Icons.Default.SelectAll, contentDescription = "Select All")
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete Selected",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                } else {
                    TopAppBar(
                        title = { Text("Expense Tracker", fontWeight = FontWeight.Bold) },
                        actions = {
                            // Sync status dot
                            val pendingCount =
                                uiState.expenses.count { it.syncStatus == SyncStatus.PENDING }
                            if (pendingCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFC107))
                                )
                            }
                            if (uiState.expenses.isNotEmpty()) {
                                IconButton(onClick = { exportLauncher.launch("Expense_Report_${System.currentTimeMillis()}.pdf") }) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = "Export PDF"
                                    )
                                }
                            }
                            IconButton(onClick = onSignOut) {
                                Icon(Icons.Default.Logout, contentDescription = "Sign Out")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
                // Reserve space for LinearProgressIndicator
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)) {
                    if (uiState.isSyncing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxSize())
                    }
                }
                /*  if (uiState.isSyncing) {
                      LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                  }*/
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.resetExpenseDetails()
                    showBottomSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            TotalSpentCard(
                totalAmount = uiState.totalBalance,
                modifier = Modifier.padding(16.dp)
            )

            // Filtering Chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterState is FilterState.All,
                        onClick = { viewModel.setFilter(FilterState.All) },
                        label = { Text("All") }
                    )
                }
                item {
                    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

                    FilterChip(
                        selected = filterState is FilterState.Monthly && (filterState as FilterState.Monthly).month == currentMonth,
                        onClick = {
                            viewModel.setFilter(
                                FilterState.Monthly(
                                    currentMonth,
                                    currentYear
                                )
                            )
                        },
                        label = { Text("This Month") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterState is FilterState.DateRange,
                        onClick = { showRangePicker = true },
                        label = {
                            Text(if (filterState is FilterState.DateRange) "Filtered Range" else "Date Range")
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            Text(
                text = "Recent Transactions",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (uiState.expenses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outlineVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No records found.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.expenses) { expense ->
                        val isSelected = viewModel.selectedExpenseIds.contains(expense.id)
                        ExpenseItem(
                            expense = expense,
                            isSelected = isSelected,
                            isInSelectionMode = isInSelectionMode,
                            onClick = {
                                if (isInSelectionMode) {
                                    viewModel.toggleSelection(expense.id)
                                } else {
                                    viewModel.setExpenseForEditing(expense)
                                    showBottomSheet = true

                                }
                            },
                            onLongClick = {
                                if (!isInSelectionMode) {
                                    viewModel.toggleSelection(expense.id)
                                }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }

        if (showActionSheet && selectedExpense != null) {
            ModalBottomSheet(
                onDismissRequest = { showActionSheet = false }
            ) {
                Column(modifier = Modifier.padding(bottom = 32.dp)) {
                    ListItem(
                        headlineContent = { Text("Edit Transaction") },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                        modifier = Modifier.clickable {
                            viewModel.setExpenseForEditing(selectedExpense!!)
                            showActionSheet = false
                            showBottomSheet = true
                        }
                    )
                    ListItem(
                        headlineContent = {
                            Text(
                                "Delete Transaction",
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingContent = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        modifier = Modifier.clickable {
                            showActionSheet = false
                            showDeleteConfirm = true
                        }
                    )
                }
            }
        }

        if (showDeleteConfirm) {
            val isBatchDelete = isInSelectionMode
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(if (isBatchDelete) "Delete ${viewModel.selectedExpenseIds.size} Transactions" else "Delete Transaction") },
                text = { Text(if (isBatchDelete) "Are you sure you want to delete the selected transactions?" else "Are you sure you want to delete this transaction?") },
                confirmButton = {
                    TextButton(onClick = {
                        if (isBatchDelete) {
                            viewModel.deleteSelectedExpenses()
                        } else if (selectedExpense != null) {
                            viewModel.deleteExpense(selectedExpense!!)
                        }
                        showDeleteConfirm = false
                        selectedExpense = null
                    }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = sheetState,
                dragHandle = null,
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                AddExpenseForm(
                    expenseDetails = viewModel.expenseDetails,
                    onValueChange = viewModel::updateUiState,
                    onSaveClick = {
                        scope.launch {
                            viewModel.saveExpense()
                            sheetState.hide()
                        }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                            }
                        }
                    },
                    onCloseClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                            }
                        }
                    }
                )
            }
        }
    }
}

private suspend fun exportToPdf(
    context: Context,
    uri: Uri,
    uiState: DashboardUiState,
    filterState: FilterState
) {
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                PdfGenerator.generateExpensesPdf(
                    context,
                    uiState.expenses,
                    uiState.totalIncome,
                    uiState.totalExpense,
                    uiState.totalBalance,
                    outputStream,
                    filterState = filterState
                )
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "PDF Exported Successfully", Toast.LENGTH_SHORT).show()
                openFile(context, uri)
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG)
                    .show()
            }
        }
    }
}

private fun openFile(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Open PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "No app found to open PDF", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseForm(
    expenseDetails: ExpenseDetails,
    onValueChange: (ExpenseDetails) -> Unit,
    onSaveClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = expenseDetails.timestamp
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onValueChange(
                        expenseDetails.copy(
                            timestamp = datePickerState.selectedDateMillis
                                ?: System.currentTimeMillis()
                        )
                    )
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expenseDetails.id == 0) "New Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    CircleShape
                )
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = expenseDetails.amount,
            onValueChange = { onValueChange(expenseDetails.copy(amount = it)) },
            label = { Text("How much?") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            prefix = { Text("$ ", fontWeight = FontWeight.Bold) },
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = expenseDetails.description,
            onValueChange = { onValueChange(expenseDetails.copy(description = it)) },
            label = { Text("What for?") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = formatDateShort(expenseDetails.timestamp),
            onValueChange = { },
            label = { Text("Date") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDatePicker = true },
            enabled = false,
            readOnly = true,
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = "Select Date")
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Select Category",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Start),
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        val categories = listOf("Food", "Transport", "Income", "Others")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            categories.forEach { category ->
                val isSelected = expenseDetails.category == category
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onValueChange(expenseDetails.copy(category = category)) }
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(8.dp)
                        .weight(1f)
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onValueChange(expenseDetails.copy(category = category)) }
                    )
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onSaveClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = expenseDetails.actionEnabled,
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                if (expenseDetails.id == 0) "Add to History" else "Update Transaction",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TotalSpentCard(
    totalAmount: Double,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.tertiary
        )
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
        ) {
            // Abstract background circle decoration
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .offset(x = 250.dp, y = (-50).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "AVAILABLE BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(totalAmount),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 34.sp
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(44.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SummaryIndicator(
                            label = "Income",
                            icon = Icons.Default.ArrowUpward,
                            color = Color(0xFFB9F6CA),
                            textColor = Color.White
                        )
                        Spacer(modifier = Modifier.width(20.dp))
                        SummaryIndicator(
                            label = "Spent",
                            icon = Icons.Default.ArrowDownward,
                            color = Color(0xFFFF8A80),
                            textColor = Color.White
                        )
                    }

                    // Chip decoration mimicking a credit card chip
                    Box(
                        modifier = Modifier
                            .size(42.dp, 30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFFD54F).copy(alpha = 0.8f))
                            .border(1.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryIndicator(
    label: String,
    icon: ImageVector,
    color: Color,
    textColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpenseItem(
    expense: Expense,
    isSelected: Boolean = false,
    isInSelectionMode: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val categoryInfo = getCategoryInfo(expense.category)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isInSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(end = 8.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(categoryInfo.color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryInfo.icon,
                contentDescription = null,
                tint = categoryInfo.color,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.description,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = expense.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            val isIncome = expense.category.lowercase() == "income"

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = if (isIncome) CategoryIncome else Color.Red,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = formatCurrency(expense.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isIncome) CategoryIncome else Color.Red
                )
            }

            Text(
                text = formatDateShort(expense.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

data class CategoryInfo(val icon: ImageVector, val color: Color)

@Composable
fun getCategoryInfo(category: String): CategoryInfo {
    return when (category.lowercase()) {
        "food" -> CategoryInfo(Icons.Rounded.Fastfood, CategoryFood)
        "transport" -> CategoryInfo(Icons.Rounded.Train, CategoryTransport)
        "income" -> CategoryInfo(Icons.Rounded.Payments, CategoryIncome)
        else -> CategoryInfo(Icons.Rounded.MoreHoriz, MaterialTheme.colorScheme.secondary)
    }
}

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(amount)
}

fun formatDateShort(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DashboardPreview() {
    ExpenseTrackerTheme {
        DashboardScreen(onSignOut = {})
    }
}
