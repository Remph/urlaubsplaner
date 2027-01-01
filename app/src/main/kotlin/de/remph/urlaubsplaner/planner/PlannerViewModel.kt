// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.remph.urlaubsplaner.core.backup.BackupHint
import de.remph.urlaubsplaner.core.backup.BackupReminder
import de.remph.urlaubsplaner.core.balance.DayMark
import de.remph.urlaubsplaner.core.balance.MarkedDays
import de.remph.urlaubsplaner.core.balance.VacationCalculator
import de.remph.urlaubsplaner.core.balance.YearEntitlement
import de.remph.urlaubsplaner.core.bridge.BridgeFinder
import de.remph.urlaubsplaner.core.holidays.PublicHolidays
import de.remph.urlaubsplaner.core.schoolholidays.SchoolHolidayData
import de.remph.urlaubsplaner.data.BackupStatusStore
import de.remph.urlaubsplaner.data.UserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap

enum class CalendarMode { MONTH, YEAR }

/**
 * What a launcher shortcut (long press on the app icon) opens. Each one ends in the same screen
 * however the app was started, so the shortcut does not depend on where the user left it.
 */
enum class CalendarShortcut {
    /** The calendar on the current month. */
    MONTH,

    /** The calendar on the current year. */
    YEAR,

    /** The calendar on the current month with the day sheet open for today. */
    MARK_TODAY,
}

/**
 * The overview (always the current year) and the calendar (the year the user steps to), and the
 * actions on marked days. Both are a [YearView]; null until the stored data has been read, so a
 * screen does not flash "nothing entered" first.
 *
 * [schoolHolidays] is the bundled file, read once and only when the first view is built, off the
 * main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(
    private val repository: UserDataRepository,
    private val schoolHolidays: Lazy<SchoolHolidayData>,
    private val clock: Clock,
    private val backupStatus: BackupStatusStore,
) : ViewModel() {
    // The app can stay in memory for days, so "today" is read again when it comes back to the
    // front (refreshToday), not only once when this ViewModel is made.
    private val today = MutableStateFlow(LocalDate.now(clock))

    private var introTaken = false

    /** True once per start of the app: the overview's numbers count up only then. */
    fun takeIntro(): Boolean = !introTaken.also { introTaken = true }

    val currentYear: Int get() = today.value.year
    val firstYear = PublicHolidays.FIRST_SUPPORTED_YEAR
    val lastYear: Int get() = currentYear + 1

    private val firstMonth = YearMonth.of(firstYear, 1)
    private val lastMonth: YearMonth get() = YearMonth.of(lastYear, 12)

    private val shownMonth = MutableStateFlow(YearMonth.from(today.value))
    private val shownMode = MutableStateFlow(CalendarMode.MONTH)

    val overview: StateFlow<YearView?> =
        today
            .map { it.year }
            .distinctUntilChanged()
            .flatMapLatest { yearData(it) }
            .map<YearView, YearView?> { it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Concurrent: the app reads it on the main thread only, but the unit tests' unconfined Main runs the
    // read-ahead on Room's threads, and two flows for one year left the test reading one nobody collects.
    private val yearViews = ConcurrentHashMap<Int, StateFlow<YearView?>>()

    /**
     * The view of [year] for a calendar page. The pager draws the page next to the one in view
     * while a finger drags, and that page may be in another year (December next to January), so
     * every page reads the view of its own year instead of the one of the shown month. A year
     * nobody reads for five seconds is dropped, with its last value: a page opened later must
     * not draw marks from before.
     */
    fun calendarView(year: Int): StateFlow<YearView?> =
        yearViews.getOrPut(year) {
            yearData(year)
                .map<YearView, YearView?> { it }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), null)
        }

    /** The first and the last month the calendar can show (see [showMonth]). */
    val calendarMonths: ClosedRange<YearMonth> get() = firstMonth..lastMonth

    /**
     * The quiet line about backups on the overview, null when there is nothing to remind of.
     * The first time marked days are seen it also starts the wait for the first hint (see
     * [BackupReminder]); the store keeps that day, so it happens once.
     */
    val backupHint: StateFlow<BackupHint?> =
        combine(
            backupStatus.state,
            repository.observeAnyMarkedDay(),
            today,
        ) { status, hasMarkedDays, now ->
            if (hasMarkedDays) backupStatus.noteMarkedDays(now)
            BackupReminder.hint(status, now, hasMarkedDays)
        }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The month the calendar shows, also while it shows the whole year. */
    val calendarMonth: StateFlow<YearMonth> = shownMonth

    val calendarMode: StateFlow<CalendarMode> = shownMode

    init {
        // Only a screen that collects the calendar starts reading its year, so the first visit to
        // the calendar tab drew nothing, then built the whole page in the middle of the tab slide.
        // Once the overview has its data (so the start of the app is not slowed) the years next
        // to the page in view are read too and kept, so a page that a finger drags in is not blank.
        viewModelScope.launch {
            overview.first { it != null }
            combine(shownMonth, shownMode, ::yearsAround)
                .distinctUntilChanged()
                .collectLatest { years ->
                    coroutineScope { years.forEach { launch { calendarView(it).collect {} } } }
                }
        }
    }

    private val highlighted = MutableStateFlow<LocalDate?>(null)

    /**
     * The day whose tile plays its highlight once, null when there is none (or it has played).
     * Set by [showDate]; the tile clears it with [highlightDone], and so does the calendar when it
     * leaves the screen, so a later visit does not play it again.
     */
    val highlight: StateFlow<LocalDate?> = highlighted

    private val yearRowsExpanded = MutableStateFlow(false)

    /** Whether the year grid shows tall rows (48 dp) instead of the compact ones (28 dp). */
    val calendarYearRowsExpanded: StateFlow<Boolean> = yearRowsExpanded

    fun expandYearRows(expanded: Boolean) {
        yearRowsExpanded.value = expanded
    }

    /** Reads the date again, so the status is right after midnight or a new year. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    /** The calendar never goes below 2019 (the first year with holiday rules) or past next year. */
    fun showMonth(month: YearMonth) {
        shownMonth.value = month.coerceIn(firstMonth, lastMonth)
    }

    /**
     * Back to the current month; in the year view that is the current year, because the year view
     * is the year of the month it holds. The mode stays. Nothing happens when it is already there.
     */
    fun showToday() {
        showMonth(YearMonth.from(today.value))
    }

    fun showMode(mode: CalendarMode) {
        shownMode.value = mode
    }

    private val dayToMark = MutableStateFlow<LocalDate?>(null)

    /**
     * A day whose sheet the calendar should open, set by the "mark today" shortcut. The calendar
     * takes it with [dayToMarkTaken], so a later visit to the tab does not open the sheet again.
     */
    val dayToMarkRequest: StateFlow<LocalDate?> = dayToMark

    fun dayToMarkTaken() {
        dayToMark.value = null
    }

    /**
     * Brings the calendar to what a launcher shortcut promises. The date is read again first: the
     * app can have been in memory since yesterday, and "today" must be today.
     */
    fun openShortcut(shortcut: CalendarShortcut) {
        refreshToday()
        showMode(if (shortcut == CalendarShortcut.YEAR) CalendarMode.YEAR else CalendarMode.MONTH)
        showToday()
        dayToMark.value = today.value.takeIf { shortcut == CalendarShortcut.MARK_TODAY }
    }

    /** Opens the month of [date] in the month view and asks its tile for the highlight. */
    fun showDate(date: LocalDate) {
        showMode(CalendarMode.MONTH)
        showMonth(YearMonth.from(date))
        // Out of the calendar's range there is no tile to light up.
        highlighted.value = date.takeIf { YearMonth.from(it) == shownMonth.value }
    }

    fun highlightDone() {
        highlighted.value = null
    }

    /**
     * One month in month mode, one year in year mode; [steps] is -1 or 1. Does nothing at the end
     * of the calendar: clamping would still move the month (March 2028 to December 2028 in year
     * mode), and a swipe, unlike the disabled arrow, can reach this.
     */
    fun step(steps: Long) {
        if (!canStep(steps)) return
        val month = shownMonth.value
        showMonth(
            if (shownMode.value == CalendarMode.MONTH) {
                month.plusMonths(steps)
            } else {
                month.plusYears(steps)
            },
        )
    }

    fun canStep(steps: Long): Boolean {
        val month = shownMonth.value
        val target =
            if (shownMode.value == CalendarMode.MONTH) {
                month.plusMonths(steps)
            } else {
                month.plusYears(steps)
            }
        return target in firstMonth..lastMonth
    }

    /**
     * Marks every day in [dates]; a range is turned into its costly days by the caller. [granted]
     * is what the day sheet's switch says; null (the switch is not shown: the setting is off, or
     * the days are not in the future) keeps the flag a day already has.
     */
    fun mark(
        dates: Collection<LocalDate>,
        mark: DayMark,
        granted: Boolean? = null,
    ) {
        if (dates.isEmpty()) return
        // A new entry on a day that was just removed ends the offer to undo: putting the old
        // mark back over it would quietly change what the user has entered since.
        lastRemoved.update { removed ->
            removed?.takeUnless { days -> dates.any { it in days.marks } }
        }
        viewModelScope.launch {
            if (granted == null) {
                repository.markAllKeepingGranted(dates, mark)
            } else {
                repository.markAll(dates, mark, granted)
            }
        }
    }

    /** Stores [entitlement], the offer the overview showed ([YearView.takeOver]), as it was shown. */
    fun takeOver(entitlement: YearEntitlement) {
        viewModelScope.launch { repository.saveEntitlement(entitlement) }
    }

    private val lastRemoved = MutableStateFlow<MarkedDays?>(null)

    /**
     * What the last [unmark] removed, until the offer to undo it is over ([removalDone]). Null when
     * nothing is waiting, also when the days were not marked at all, or when one of them has been
     * marked again ([mark]).
     */
    val removed: StateFlow<MarkedDays?> = lastRemoved

    fun unmark(dates: Collection<LocalDate>) {
        if (dates.isEmpty()) return
        viewModelScope.launch {
            val days = repository.removeAll(dates)
            if (days.marks.isNotEmpty()) lastRemoved.value = days
        }
    }

    /**
     * The offer to undo [days] is over (taken, timed out or replaced). Until then it stays here, so a
     * rotation, which takes the snackbar with the old screen, offers it again. An older offer that
     * ends after a newer removal leaves the newer one waiting.
     */
    fun removalDone(days: MarkedDays) {
        lastRemoved.compareAndSet(days, null)
    }

    /** Puts back what an [unmark] removed: each day with its mark and its granted flag. */
    fun undoRemoval(days: MarkedDays) {
        if (days.marks.isEmpty()) return
        viewModelScope.launch { repository.restore(days) }
    }

    /**
     * The years of the page in view and of the two next to it: the months next to a month, or the
     * years next to a year.
     */
    private fun yearsAround(
        month: YearMonth,
        mode: CalendarMode,
    ): Set<Int> {
        val pages =
            if (mode == CalendarMode.MONTH) {
                listOf(month.minusMonths(1), month, month.plusMonths(1)).map { it.year }
            } else {
                listOf(month.year - 1, month.year, month.year + 1)
            }
        return pages.filter { it in firstYear..lastYear }.toSet()
    }

    private fun yearData(year: Int): Flow<YearView> =
        combine(
            repository.observeSettings(),
            repository.observeEntitlement(year),
            repository.observeEntitlement(year - 1),
            repository.observeMarkedDays(
                LocalDate.of(year - 1, 1, 1),
                LocalDate.of(year + 1, 12, 31),
            ),
            today,
        ) { settings, entitlement, previous, marked, now ->
            val check = settings.publicHolidayCheck()
            YearView(
                year = year,
                today = now,
                settings = settings,
                entitlement = entitlement,
                marks = marked.marks,
                granted = marked.granted,
                calculator = check?.let { VacationCalculator(clock, settings.schedule, it) },
                schoolData = schoolHolidays.value,
                bridgeFinder = check?.let { BridgeFinder(clock, settings.schedule, it) },
                previous = previous,
            )
        }.flowOn(Dispatchers.Default)
}
