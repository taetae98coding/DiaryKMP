package io.github.taetae98coding.diary.feature.tag.ui.detail.scope

import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

class TagDetailScopeUiStateTest :
    FunSpec({
        test("이 태그만이 아닌 범위를 고른 동안에만 적용된 상태로 본다") {
            listOf(
                TagScope.SELF to false,
                TagScope.CHILD to true,
                TagScope.DESCENDANT to true,
            ).forEach { (scope, expected) ->
                TagDetailScopeUiState(scope = scope).isApplied shouldBe expected
            }
        }

        test("표시 범위 목록은 좁은 범위부터 넓은 범위 순으로 놓인다") {
            tagDetailScopeList shouldContainExactly listOf(TagScope.SELF, TagScope.CHILD, TagScope.DESCENDANT)
        }

        test("표시 범위 목록은 모든 범위를 한 번씩만 담는다") {
            tagDetailScopeList shouldContainExactlyInAnyOrder TagScope.entries
        }
    })
