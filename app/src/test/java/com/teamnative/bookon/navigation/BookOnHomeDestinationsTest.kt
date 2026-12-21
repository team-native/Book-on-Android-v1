package com.teamnative.bookon.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BookOnHomeDestinationsTest {
    @Test
    fun `추천과 인기 목적지는 각각 홈에서 열고 뒤로 돌아온다`() {
        val homeStack = NavBackStack<NavKey>(BookOnDestination.Home)
        val state =
            BookOnMainNavigationState(
                startRoute = BookOnDestination.Home,
                topLevelRoutes = listOf(BookOnDestination.Home),
                topLevelIndex = mutableStateOf(0),
                backStacks = mapOf(BookOnDestination.Home to homeStack),
            )
        val navigator = BookOnMainNavigator(state)
        listOf(BookOnDestination.TodayRecommendations, BookOnDestination.PopularBooks).forEach { destination ->
            navigator.push(destination)
            assertEquals(destination, homeStack.last())
            navigator.goBack()
            assertEquals(listOf(BookOnDestination.Home), homeStack.toList())
        }
    }
}
