// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * The view models of one test. Call [clearAndWait] before the database closes.
 *
 * Clearing a view model only asks its coroutines to stop. One that is running at that moment, on a
 * background thread, goes on to its next suspension point, and if it asks Room for a flow after the
 * database was closed, it fails with "Database is closed". Nobody catches that, so it fails whichever
 * test runs next in the same JVM (UncaughtExceptionsBeforeTest) and never the test it comes from.
 */
class TestViewModels {
    private val store = ViewModelStore()
    private val jobs = mutableListOf<Job>()

    fun <T : ViewModel> keep(viewModel: T): T {
        store.put("view-model-${jobs.size}", viewModel)
        jobs += viewModel.viewModelScope.coroutineContext.job
        return viewModel
    }

    fun clearAndWait() {
        store.clear()
        runBlocking { withTimeout(5_000) { jobs.joinAll() } }
    }
}
