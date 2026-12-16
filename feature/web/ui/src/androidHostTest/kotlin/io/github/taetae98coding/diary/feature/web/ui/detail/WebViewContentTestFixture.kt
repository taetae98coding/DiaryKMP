package io.github.taetae98coding.diary.feature.web.ui.detail

import io.github.taetae98coding.diary.feature.web.ui.detail.page.AndroidWebViewContent
import io.mockk.mockk

// 호출부는 remember로 한 인스턴스를 유지한다. 다시 구성될 때마다 새 인스턴스를 넘기면 AndroidView의 update가 다시 실행되어 웹 표시 수단이 주소를 다시 연다.
internal fun testWebViewContent(): AndroidWebViewContent = AndroidWebViewContent(visitedUrlRegistry = mockk(relaxUnitFun = true))
