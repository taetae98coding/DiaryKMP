@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.tag.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import io.github.taetae98coding.diary.compose.core.scene.BottomSheetSceneStrategy
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistAddNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistDetailNavKey
import io.github.taetae98coding.diary.feature.checklist.api.ChecklistHomeNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoHomeFilterNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoHomeNavKey
import io.github.taetae98coding.diary.feature.place.api.PlaceDetailNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeFilterNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.web.api.WebDetailNavKey
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.flow.emptyFlow

class TagEntryTest :
    FunSpec({
        test("TC-02124320-69e7-4652-b17b-d983759dcb80 필터를 열어도 목록의 태그 추가 제공 여부는 상세 영역에 놓인 화면을 따른다") {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val backStackCases =
                listOf(
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey) to true,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagHomeFilterNavKey) to true,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagAddNavKey(), detailKey, TagHomeFilterNavKey) to true,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey) to false,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagHomeFilterNavKey) to false,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagAddNavKey(), TagHomeFilterNavKey) to false,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagAddNavKey(), TagHomeFilterNavKey) to false,
                )

            backStackCases.forEach { (backStack, isTagDetailOnDetailPane) ->
                backStack.isTagDetailOnDetailPane() shouldBe isTagDetailOnDetailPane
            }
        }

        test("TC-374b3a7b-b08e-4076-80f2-eda7bbf7488c 필터를 열어도 상세 영역의 화면은 목록·상세 배치의 상세 pane으로 남는다") {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val addKey = TagAddNavKey()
            val backStackCases =
                listOf(
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagHomeFilterNavKey) to detailKey,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, addKey, TagHomeFilterNavKey) to addKey,
                )

            backStackCases.forEach { (backStack, key) ->
                metadataOf(backStack = backStack, key = key).keys shouldBe detailPaneMetadataKeys
                metadataOf(backStack = backStack, key = TagHomeFilterNavKey).keys shouldBe bottomSheetMetadataKeys
            }
        }

        test("TC-afcd267d-f71b-459e-8228-5aa322d3c037 태그 목록에서 이어 진입한 상세 화면은 목록·상세 배치의 상세 pane이다") {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val backStackCases =
                listOf(
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey) to detailKey,
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagAddNavKey(), detailKey) to detailKey,
                    // 목록 pane까지 스캔이 이어지도록 최상단이 아닌 상세 화면도 상세 pane을 유지해야 한다.
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, TagAddNavKey(), detailKey) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagAddNavKey()) to detailKey,
                )

            backStackCases.forEach { (backStack, key) ->
                metadataOf(backStack = backStack, key = key).keys shouldBe detailPaneMetadataKeys
            }
        }

        test("TC-d9b226dc-43d3-4a5d-af8d-967ce5c4c827 목록에서 태그를 선택하면 그 태그의 상세가 목록과 함께 상세 영역에 놓인다") {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val backStack = NavBackStack<ScreenNavKey>(OtherTopLevelNavKey, TagHomeNavKey)

            backStack.navigateToTagDetail(detailKey.id)

            backStack.toList() shouldContainExactly listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey)
            metadataOf(backStack = backStack.toList(), key = detailKey).keys shouldBe detailPaneMetadataKeys
        }

        test("TC-eeac07d4-4c42-4999-8d89-da62fbf017b2 태그 상세가 놓인 동안 새 태그 추가를 선택하면 목록을 유지한 채 상세 영역이 태그 추가로 바뀐다") {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val backStack = NavBackStack<ScreenNavKey>(OtherTopLevelNavKey, TagHomeNavKey, detailKey)

            backStack.navigateToTagAdd()

            backStack.toList() shouldContainExactly listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagAddNavKey())
            metadataOf(backStack = backStack.toList(), key = TagAddNavKey()).keys shouldBe detailPaneMetadataKeys
        }

        test("TC-77bfba92-3da7-404e-96bd-a6f1d88d9bb5 태그 목록에서 진입하지 않은 상세 화면은 목록·상세 배치에 참여하지 않는다") {
            val memoDetailKey = MemoDetailNavKey(id = Arb.kotlinUuid().next())
            val tagDetailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val backStackCases =
                listOf(
                    listOf(OtherTopLevelNavKey, MemoHomeNavKey, MemoHomeFilterNavKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, MemoHomeNavKey, memoDetailKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, MemoHomeNavKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, MemoHomeNavKey, memoDetailKey, tagDetailKey) to tagDetailKey,
                    listOf(OtherTopLevelNavKey, CalendarHomeFilterStandInNavKey, TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, WebDetailNavKey(id = Arb.kotlinUuid().next()), TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, PlaceDetailNavKey(id = Arb.kotlinUuid().next()), TagAddNavKey()) to TagAddNavKey(),
                    listOf(OtherTopLevelNavKey, WebDetailNavKey(id = Arb.kotlinUuid().next()), tagDetailKey) to tagDetailKey,
                    listOf(OtherTopLevelNavKey, PlaceDetailNavKey(id = Arb.kotlinUuid().next()), tagDetailKey) to tagDetailKey,
                )

            backStackCases.forEach { (backStack, key) ->
                metadataOf(backStack = backStack, key = key).shouldBeEmpty()
            }
        }

        test("TC-9a92f0f9-ae6b-4f72-b8ae-1f38395393c8 체크리스트의 태그 입력에서 연 태그 추가와 태그 상세는 태그 목록·상세 배치에 참여하지 않는다") {
            val detailPaneCases: List<List<ScreenNavKey>> =
                listOf(
                    emptyList(),
                    listOf(ChecklistDetailNavKey(id = Arb.kotlinUuid().next())),
                    listOf(ChecklistDetailNavKey(id = Arb.kotlinUuid().next()), ChecklistAddNavKey()),
                )
            val tagKeyList: List<ScreenNavKey> =
                listOf(
                    TagAddNavKey(requestKey = Arb.kotlinUuid().next()),
                    TagDetailNavKey(id = Arb.kotlinUuid().next()),
                )

            detailPaneCases.forEach { detailKeyList ->
                tagKeyList.forEach { tagKey ->
                    val backStack = listOf(OtherTopLevelNavKey, ChecklistHomeNavKey) + detailKeyList + tagKey

                    backStack.tagDetailPaneSceneKey(tagKey) shouldBe null
                    metadataOf(backStack = backStack, key = tagKey).shouldBeEmpty()
                }
            }
        }

        test("TC-ddf3850b-a348-43e0-8574-d522000b9e7f 태그 필터는 목록 위에 겹치는 Bottom Sheet로 표시한다") {
            val backStack = listOf(OtherTopLevelNavKey, TagHomeNavKey, TagHomeFilterNavKey)

            metadataOf(backStack = backStack, key = TagHomeFilterNavKey).keys shouldBe bottomSheetMetadataKeys
        }

        test("TC-1d96471b-ff5a-4901-8354-c098e2456c1e TagMemoFinishedList 화면은 목록·상세 배치의 목록 pane이다") {
            val tagId = Arb.kotlinUuid().next()
            val tagMemoFinishedListKey = TagMemoFinishedListNavKey(tagId = tagId)
            val backStack =
                listOf(
                    OtherTopLevelNavKey,
                    TagHomeNavKey,
                    TagDetailNavKey(id = tagId),
                    tagMemoFinishedListKey,
                )

            metadataOf(backStack = backStack, key = tagMemoFinishedListKey).keys shouldBe listPaneMetadataKeys
        }

        test("TC-3dfe87fa-52c8-441e-939d-4fccba789c09 TagFinishedList 화면은 목록·상세 배치의 목록 pane이다") {
            val backStack = listOf(OtherTopLevelNavKey, TagHomeNavKey, TagFinishedListNavKey)

            metadataOf(backStack = backStack, key = TagFinishedListNavKey).keys shouldBe listPaneMetadataKeys
        }

        test("TC-d40a0f5e-925a-48c7-8997-4adfd0fc9b84 완료된 태그 목록에서 태그를 선택하면 그 태그의 상세가 그 목록의 상세 영역에 놓인다") {
            val homeDetailCases: List<List<ScreenNavKey>> = listOf(emptyList(), listOf(TagDetailNavKey(id = Arb.kotlinUuid().next())))

            homeDetailCases.forEach { homeDetailList ->
                val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
                val backStack = NavBackStack<ScreenNavKey>(OtherTopLevelNavKey, TagHomeNavKey, *homeDetailList.toTypedArray(), TagFinishedListNavKey)

                backStack.navigateToTagDetail(detailKey.id)

                backStack.last() shouldBe detailKey
                backStack.tagDetailPaneSceneKey(backStack.last()) shouldBe TagFinishedListNavKey
                metadataOf(backStack = backStack.toList(), key = backStack.last()).keys shouldBe detailPaneMetadataKeys
            }
        }

        test("TC-8175338b-308e-40e9-8d8f-c50793db9466 상세 영역의 태그 상세에서 연결 입력으로 연 화면도 그 목록의 상세 영역에 놓인다") {
            val listSelectedKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val openedKeyList: List<ScreenNavKey> =
                listOf(
                    TagDetailNavKey(id = Arb.kotlinUuid().next()),
                    TagAddNavKey(requestKey = Arb.kotlinUuid().next()),
                )

            openedKeyList.forEach { openedKey ->
                val backStack = listOf(OtherTopLevelNavKey, TagHomeNavKey, TagFinishedListNavKey, listSelectedKey, openedKey)

                backStack.tagDetailPaneSceneKey(openedKey) shouldBe TagFinishedListNavKey
                metadataOf(backStack = backStack, key = openedKey).keys shouldBe detailPaneMetadataKeys
            }
        }

        test("TC-846bf001-f201-4e72-820e-f2fa3c3bbac8 상세 영역의 태그 상세에서 연 완료된 메모 목록은 이 배치에 참여하지 않는다") {
            val listSelectedKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val tagMemoFinishedListKey = TagMemoFinishedListNavKey(tagId = listSelectedKey.id)
            val backStack = listOf(OtherTopLevelNavKey, TagHomeNavKey, TagFinishedListNavKey, listSelectedKey, tagMemoFinishedListKey)

            backStack.tagDetailPaneSceneKey(tagMemoFinishedListKey) shouldBe null
            metadataOf(backStack = backStack, key = tagMemoFinishedListKey).keys shouldBe listPaneMetadataKeys
        }

        test(
            "TC-3716eb49-6ffb-4b3b-8c62-482b4e7b72c4 TC-95e17dbf-5c89-4501-aaee-fd14f21e11ef " +
                "완료된 태그 목록에서 진입하지 않은 태그 화면은 이 배치에 참여하지 않고, 완료된 메모 목록의 상세에서 연 태그 상세도 단독으로 표시한다",
        ) {
            val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
            val addKey = TagAddNavKey()
            val sceneKeyCases: List<Triple<List<ScreenNavKey>, ScreenNavKey, ScreenNavKey?>> =
                listOf(
                    Triple(listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey), detailKey, TagHomeNavKey),
                    Triple(listOf(OtherTopLevelNavKey, TagHomeNavKey, addKey), addKey, TagHomeNavKey),
                    // 완료된 태그 목록을 연 채 태그 목록의 상세가 아래에 남아 있어도, 그 상세는 태그 목록의 배치에 속한다.
                    Triple(listOf(OtherTopLevelNavKey, TagHomeNavKey, detailKey, TagFinishedListNavKey), detailKey, TagHomeNavKey),
                    Triple(
                        listOf(OtherTopLevelNavKey, MemoHomeNavKey, MemoDetailNavKey(id = Arb.kotlinUuid().next()), detailKey),
                        detailKey,
                        null,
                    ),
                    Triple(
                        listOf(
                            OtherTopLevelNavKey,
                            TagHomeNavKey,
                            TagFinishedListNavKey,
                            TagDetailNavKey(id = Arb.kotlinUuid().next()),
                            MemoDetailNavKey(id = Arb.kotlinUuid().next()),
                            detailKey,
                        ),
                        detailKey,
                        null,
                    ),
                    Triple(
                        listOf(
                            OtherTopLevelNavKey,
                            MemoHomeNavKey,
                            MemoFinishedListNavKey,
                            MemoDetailNavKey(id = Arb.kotlinUuid().next()),
                            detailKey,
                        ),
                        detailKey,
                        null,
                    ),
                )

            sceneKeyCases.forEach { (backStack, key, expectedSceneKey) ->
                backStack.tagDetailPaneSceneKey(key) shouldBe expectedSceneKey
            }
        }
    }) {
    companion object {
        private val detailPaneMetadataKeys: Set<String> =
            (ListDetailSceneStrategy.detailPane() + ListDetailSceneStrategy.preferredPaneSize(width = 0.5f)).keys

        private val bottomSheetMetadataKeys: Set<String> = BottomSheetSceneStrategy.bottomSheet().keys

        private val listPaneMetadataKeys: Set<String> =
            (ListDetailSceneStrategy.listPane(detailPlaceholder = {}) + ListDetailSceneStrategy.preferredPaneSize(width = 0.5f)).keys

        private fun metadataOf(
            backStack: List<ScreenNavKey>,
            key: ScreenNavKey,
        ): Map<String, Any> {
            val provider =
                entryProvider<ScreenNavKey> {
                    tagEntry(
                        backStack = NavBackStack(*backStack.toTypedArray()),
                        homeReselectEvent = emptyFlow(),
                    )
                }

            return provider(key).metadata
        }
    }
}

// 캘린더 홈처럼 태그 목록이 아닌 진입 화면을 대신한다. 캘린더 기능 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object OtherTopLevelNavKey : ScreenNavKey {
    override val screenName: String
        get() = "OtherTopLevel"
}

// 캘린더 홈의 태그 필터를 대신한다. 캘린더 기능 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object CalendarHomeFilterStandInNavKey : ScreenNavKey {
    override val screenName: String
        get() = "CalendarHomeFilter"
}
