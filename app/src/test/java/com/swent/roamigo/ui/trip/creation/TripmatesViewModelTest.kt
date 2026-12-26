// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.model.friends.FakeFriendRepository
import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.friends.Friendship
import com.swent.roamigo.model.time.EPOCH
import com.swent.roamigo.model.users.FakeUserRepository
import com.swent.roamigo.model.users.User
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripmatesViewModelTest {
  private val sam = User("sam", "Sam", null)
  private val mia = User("mia", "Mia", null)

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  /** Alex's friends, read through [read]. */
  private class Friends(var read: suspend () -> List<String>) :
      FriendRepository by FakeFriendRepository("alex") {
    var reads = 0

    override suspend fun getFriends(): List<Friendship> {
      reads++
      return read().map { Friendship("f-$it", "alex", it, Instant.EPOCH) }
    }
  }

  private fun viewModel(friends: Friends, vararg profiles: User, userId: String = "alex") =
      TripmatesViewModel(
          friends,
          FakeUserRepository(User("alex", "Alex", null), profiles.toList()),
          userId,
      )

  @Test
  fun friendsAreNamedAndSortedAndReadOnce() {
    val friends = Friends { listOf("sam", "mia") }
    val viewModel = viewModel(friends, sam, mia)
    assertEquals(TripmatesUiState.Loading, viewModel.uiState.value)

    viewModel.load()
    viewModel.load()

    assertEquals(
        TripmatesUiState.Ready(listOf(Tripmate("mia", "Mia"), Tripmate("sam", "Sam"))),
        viewModel.uiState.value,
    )
    assertEquals(1, friends.reads)
  }

  @Test
  fun havingNoFriendsIsNotAFailure() {
    val viewModel = viewModel(Friends { emptyList() })
    viewModel.load()
    assertEquals(TripmatesUiState.Ready(emptyList()), viewModel.uiState.value)
  }

  @Test
  fun aFailedReadCanBeRetried() {
    val friends = Friends { throw IllegalStateException("offline") }
    val viewModel = viewModel(friends, sam)
    viewModel.load()
    assertEquals(TripmatesUiState.Failed, viewModel.uiState.value)

    friends.read = { listOf("sam") }
    viewModel.load()

    assertEquals(
        TripmatesUiState.Ready(listOf(Tripmate("sam", "Sam"))),
        viewModel.uiState.value,
    )
  }

  @Test
  fun aCancelledTaskIsAFailureAndNotEndlessLoading() {
    val viewModel = viewModel(Friends { throw CancellationException("task") })
    viewModel.load()
    assertEquals(TripmatesUiState.Failed, viewModel.uiState.value)
  }

  @Test
  fun friendsWithoutAProfileAreNotOffered() {
    val some = viewModel(Friends { listOf("sam", "mia") }, sam)
    some.load()
    assertEquals(
        TripmatesUiState.Ready(listOf(Tripmate("sam", "Sam")), someUnavailable = true),
        some.uiState.value,
    )

    val none = viewModel(Friends { listOf("sam") })
    none.load()
    assertEquals(TripmatesUiState.Failed, none.uiState.value)
  }

  @Test
  fun withoutAnAccountTheFriendsAreUnknown() {
    val viewModel = viewModel(Friends { emptyList() }, userId = "")
    viewModel.load()
    assertEquals(TripmatesUiState.Failed, viewModel.uiState.value)
  }

  @Test
  fun loadingIsNotStartedTwice() {
    val gate = CompletableDeferred<Unit>()
    val friends = Friends {
      gate.await()
      emptyList()
    }
    val viewModel = viewModel(friends)
    viewModel.load()
    viewModel.load()
    gate.complete(Unit)
    assertEquals(1, friends.reads)
  }
}
