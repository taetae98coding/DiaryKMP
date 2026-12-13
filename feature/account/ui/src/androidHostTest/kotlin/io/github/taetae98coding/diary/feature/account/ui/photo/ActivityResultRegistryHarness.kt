package io.github.taetae98coding.diary.feature.account.ui.photo

import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.spyk

// 선택 도구를 실제로 여는 대신 연 기록만 남기고, 결과 전달과 상태 저장·복원은 결과 전달 수단의 실제 동작을 쓴다.
internal class ActivityResultRegistryHarness {
    private val requestCodeSlot = slot<Int>()

    val registry: ActivityResultRegistry =
        spyk<ActivityResultRegistry>().also { registry ->
            every { registry.onLaunch(capture(requestCodeSlot), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just Runs
        }

    val owner: ActivityResultRegistryOwner =
        mockk<ActivityResultRegistryOwner>().also { owner -> every { owner.activityResultRegistry } returns registry }

    val launchedRequestCode: Int?
        get() = if (requestCodeSlot.isCaptured) requestCodeSlot.captured else null
}
