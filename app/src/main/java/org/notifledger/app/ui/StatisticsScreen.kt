package org.notifledger.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.notifledger.app.R
import org.notifledger.app.journal.JournalEntry
import org.notifledger.app.stats.CategoryTotal
import org.notifledger.app.stats.DateRange
import org.notifledger.app.stats.PeriodPreset
import org.notifledger.app.stats.PeriodTotal
import org.notifledger.app.stats.Statistics
import org.notifledger.app.stats.dateRange
import org.notifledger.app.stats.monthRange
import org.notifledger.app.stats.recentMonths
import org.notifledger.app.ui.components.DonutChart
import org.notifledger.app.ui.components.DonutSlice
import org.notifledger.app.ui.components.NotifLedgerTopAppBar
import org.notifledger.app.ui.components.SpendingBarChart
import org.notifledger.app.ui.components.SpendingLineChart
import org.notifledger.app.ui.components.monthLabel
import org.notifledger.app.ui.util.toPickerDate
import org.notifledger.app.ui.util.toPickerMillis
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit,
    onCategoryClick: (account: String, label: String) -> Unit,
) {
    val entries by viewModel.entries.collectAsState()
    val accountOptions by viewModel.accountOptions.collectAsState()

    Scaffold(
        topBar = {
            NotifLedgerTopAppBar(
                title = stringResource(R.string.statistics),
                onBack = onBack,
            )
        },
    ) { padding ->
        StatisticsContent(
            entries = entries,
            accountOptions = accountOptions,
            onCategoryClick = onCategoryClick,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

@Composable
private fun StatisticsContent(
    entries: List<JournalEntry>,
    accountOptions: List<String>,
    onCategoryClick: (account: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedAccounts by remember { mutableStateOf(emptySet<String>()) }
    var selected by remember { mutableStateOf<PeriodChoice>(PeriodChoice.Preset(PeriodPreset.LAST_30_DAYS)) }
    var customRange by remember { mutableStateOf<DateRange?>(null) }
    val today = LocalDate.now()
    val range = customRange ?: selected.range(today)

    val accounts = selectedAccounts
    val currency = remember(entries, accounts, range) {
        Statistics.dominantCurrency(entries, accounts, days = range.dayCount, today = range.end)
    }
    val categories = remember(entries, accounts, range, currency) {
        currency?.let {
            Statistics.spendingByCategory(
                entries,
                accounts,
                days = range.dayCount,
                today = range.end,
                currency = it,
            )
        }.orEmpty()
    }
    val periods = remember(entries, accounts, range, currency) {
        currency?.let {
            Statistics.spendingByPeriod(
                entries,
                accounts,
                days = range.dayCount,
                today = range.end,
                currency = it,
            )
        }.orEmpty()
    }
    val count = remember(entries, accounts, range) {
        Statistics.transactionCount(entries, accounts, days = range.dayCount, today = range.end)
    }

    Column(modifier = modifier.padding(16.dp)) {
        AccountDropdown(
            selected = selectedAccounts,
            options = accountOptions,
            onSelectionChange = { selectedAccounts = it },
        )

        Spacer(Modifier.height(12.dp))

        PeriodField(
            selected = selected,
            customRange = customRange,
            today = today,
            onSelect = {
                selected = it
                customRange = null
            },
            onCustomRange = { customRange = it },
        )

        Spacer(Modifier.height(12.dp))

        StatisticsBody(
            count = count,
            currency = currency,
            categories = categories,
            periods = periods,
            onCategoryClick = onCategoryClick,
        )
    }
}

@Composable
private fun ColumnScope.StatisticsBody(
    count: Int,
    currency: String?,
    categories: List<CategoryTotal>,
    periods: List<PeriodTotal>,
    onCategoryClick: (account: String, label: String) -> Unit,
) {
    Text(
        text = pluralStringResource(
            R.plurals.stats_transaction_count,
            count,
            count,
        ),
        style = MaterialTheme.typography.bodyMedium,
    )

    when {
        count == 0 -> HintText(stringResource(R.string.stats_empty))
        currency == null || categories.isEmpty() -> HintText(
            stringResource(R.string.stats_no_expenses),
        )
        else -> {
            HintText(stringResource(R.string.stats_in_currency, currency))
            Spacer(Modifier.height(8.dp))
            ChartsPager(
                categories = categories,
                periods = periods,
                currency = currency,
                onCategoryClick = onCategoryClick,
            )
        }
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColumnScope.ChartsPager(
    categories: List<CategoryTotal>,
    periods: List<PeriodTotal>,
    currency: String,
    onCategoryClick: (account: String, label: String) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { CHART_PAGES })
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth().weight(1f),
    ) { page ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            when (page) {
                0 -> DonutCard(
                    categories = categories,
                    currency = currency,
                    onCategoryClick = onCategoryClick,
                )
                1 -> BarsCard(periods = periods)
                else -> LineCard(periods = periods, currency = currency)
            }
        }
    }
    PagerDots(selectedPage = pagerState.currentPage, pageCount = CHART_PAGES)
}

/** The donut, the bars and the interactive line: one page each. */
private const val CHART_PAGES = 3

@Composable
private fun PagerDots(
    selectedPage: Int,
    pageCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(pageCount) { page ->
            val color = if (selectedPage == page) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/** The window the picker offers: quick presets, then the last twelve months. */
private sealed interface PeriodChoice {
    data class Preset(val preset: PeriodPreset) : PeriodChoice
    data class Month(val month: YearMonth) : PeriodChoice
}

private fun PeriodChoice.range(today: LocalDate): DateRange = when (this) {
    is PeriodChoice.Preset -> preset.dateRange(today)
    is PeriodChoice.Month -> monthRange(month)
}

@Composable
private fun PeriodChoice.label(): String = when (this) {
    is PeriodChoice.Preset -> stringResource(presetLabel(preset))
    is PeriodChoice.Month -> monthLabel(month)
}

@StringRes
private fun presetLabel(preset: PeriodPreset): Int = when (preset) {
    PeriodPreset.LAST_7_DAYS -> R.string.stats_period_last_7_days
    PeriodPreset.LAST_30_DAYS -> R.string.stats_period_last_30_days
    PeriodPreset.THIS_YEAR -> R.string.stats_period_this_year
    PeriodPreset.LAST_YEAR -> R.string.stats_period_last_year
}

private fun periodChoices(today: LocalDate): List<PeriodChoice> =
    PeriodPreset.entries.map { PeriodChoice.Preset(it) } +
        recentMonths(today, MONTH_CHOICES).map { PeriodChoice.Month(it) }

private const val MONTH_CHOICES = 12

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodField(
    selected: PeriodChoice,
    customRange: DateRange?,
    today: LocalDate,
    onSelect: (PeriodChoice) -> Unit,
    onCustomRange: (DateRange) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }
    val choices = remember(today) { periodChoices(today) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(Locale.getDefault()) }
    val value = customRange?.let { "${it.start.format(dateFormatter)} – ${it.end.format(dateFormatter)}" }
        ?: selected.label()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.stats_period)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label()) },
                    onClick = {
                        expanded = false
                        onSelect(choice)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.stats_period_custom)) },
                onClick = {
                    expanded = false
                    showRangePicker = true
                },
            )
        }
    }

    if (showRangePicker) {
        CustomRangeDialog(
            range = customRange ?: selected.range(today),
            onConfirm = onCustomRange,
            onDismiss = { showRangePicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomRangeDialog(
    range: DateRange,
    onConfirm: (DateRange) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = range.start.toPickerMillis(),
        initialSelectedEndDateMillis = range.end.toPickerMillis(),
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedStartDateMillis?.let { start ->
                        val end = pickerState.selectedEndDateMillis ?: start
                        onConfirm(DateRange(minOf(start, end).toPickerDate(), maxOf(start, end).toPickerDate()))
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    ) {
        DateRangePicker(state = pickerState, showModeToggle = false)
    }
}

@Composable
private fun DonutCard(
    categories: List<CategoryTotal>,
    currency: String,
    onCategoryClick: (account: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_spending_by_category),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            DonutChart(
                slices = categories.map {
                    DonutSlice(
                        label = it.label,
                        value = it.total,
                        amountText = "${it.total.toPlainString()} $currency",
                        account = Statistics.categoryAccount(it.label),
                    )
                },
                centerValue = categories.sumOf { it.total }.toPlainString(),
                centerLabel = currency,
                currency = currency,
                onSliceClick = { slice ->
                    slice.account?.let { account -> onCategoryClick(account, slice.label) }
                },
            )
        }
    }
}

@Composable
private fun BarsCard(
    periods: List<PeriodTotal>,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_spending_over_time),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            SpendingBarChart(periods = periods)
        }
    }
}

@Composable
private fun LineCard(
    periods: List<PeriodTotal>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_spending_trend),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            SpendingLineChart(periods = periods, currency = currency)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDropdown(
    selected: Set<String>,
    options: List<String>,
    onSelectionChange: (Set<String>) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val allLabel = stringResource(R.string.stats_all_accounts)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = if (selected.isEmpty()) allLabel else selected.joinToString(", "),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.account)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(allLabel) },
                leadingIcon = { Checkbox(checked = selected.isEmpty(), onCheckedChange = null) },
                onClick = { onSelectionChange(emptySet()) },
            )
            options.forEach { account ->
                DropdownMenuItem(
                    text = { Text(account) },
                    leadingIcon = { Checkbox(checked = account in selected, onCheckedChange = null) },
                    onClick = { onSelectionChange(toggleAccount(selected, account)) },
                )
            }
        }
    }
}

private fun toggleAccount(selected: Set<String>, account: String): Set<String> =
    if (account in selected) selected - account else selected + account
