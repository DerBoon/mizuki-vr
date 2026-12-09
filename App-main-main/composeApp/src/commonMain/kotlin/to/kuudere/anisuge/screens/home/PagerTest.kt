package com.r3ap3redit.anisurgex.screens.home

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable

@Composable
fun TestPager() {
    val state = rememberPagerState(pageCount = { 10 })
    HorizontalPager(state = state) { }
}
