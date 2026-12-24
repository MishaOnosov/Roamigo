// AI assistance was used for implementation support.
package com.swent.roamigo.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.ui.navigation.Route
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Where the bottom bar leads when something was opened on top of one of its destinations. */
@RunWith(AndroidJUnit4::class)
class NavigateRootTest {
  @get:Rule val composeRule = createComposeRule()

  private lateinit var navController: NavHostController

  private fun show() {
    composeRule.setContent {
      navController = rememberNavController()
      NavHost(navController, startDestination = Route.TRIPS) {
        composable(Route.TRIPS) { Text("trips") }
        composable(Route.TRIP_OVERVIEW_MAP) { Text("map") }
        composable(DETAIL) { Text("detail") }
      }
    }
  }

  private fun act(action: NavHostController.() -> Unit) {
    composeRule.runOnIdle { navController.action() }
    composeRule.waitForIdle()
  }

  private val current
    get() = composeRule.runOnIdle { navController.currentDestination?.route }

  @Test
  fun theMapButtonLeadsBackToTheMapFromATripOpenedOnIt() {
    show()
    act { navigateRoot(this, Route.TRIP_OVERVIEW_MAP) }
    act { navigate(DETAIL) }

    act { navigateRoot(this, Route.TRIP_OVERVIEW_MAP) }

    assertEquals(Route.TRIP_OVERVIEW_MAP, current)
  }

  @Test
  fun theMapButtonShowsTheMapAfterGoingToTripsFromATripOpenedOnIt() {
    show()
    act { navigateRoot(this, Route.TRIP_OVERVIEW_MAP) }
    act { navigate(DETAIL) }
    act { popBackStack(Route.TRIPS, inclusive = false, saveState = true) }

    act { navigateRoot(this, Route.TRIP_OVERVIEW_MAP) }

    assertEquals(Route.TRIP_OVERVIEW_MAP, current)
  }

  private companion object {
    const val DETAIL = "detail"
  }
}
