@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.picker

import androidx.paging.PagingData
import app.cash.turbine.test
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class MemoSelectablePagingTest : FunSpec() {
    init {
        test("반영한 검색어는 빈 값에서 시작하고 받은 검색어는 입력 정지 대기 시간 뒤에 반영된다") {
            runTest {
                val query = Arb.nonBlankString().next()
                val paging = MemoSelectablePaging<String> { flowOf(Result.success(PagingData.empty())) }

                paging.appliedQuery.test {
                    awaitItem() shouldBe ""

                    paging.updateQuery(query = query)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    expectNoEvents()

                    advanceUntilIdle()
                    awaitItem() shouldBe query
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }
}
