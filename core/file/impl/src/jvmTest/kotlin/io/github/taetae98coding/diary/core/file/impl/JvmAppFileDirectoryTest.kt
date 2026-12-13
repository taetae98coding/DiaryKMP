package io.github.taetae98coding.diary.core.file.impl

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.nio.file.Paths

class JvmAppFileDirectoryTest :
    FunSpec({
        test("TC-9cf0dcfd-c823-4e15-ba98-6e26de922081 내려받은 파일을 그 환경의 저장 위치에 둔다") {
            val userHome = Paths.get("/Users/user")
            val cases =
                mapOf(
                    "DiaryDev" to Paths.get("/Users/user/Library/Application Support/DiaryDev"),
                    "Diary" to Paths.get("/Users/user/Library/Application Support/Diary"),
                )

            cases.forEach { (directoryName, expectedPath) ->
                resolveAppFileDirectory(userHome = userHome, directoryName = directoryName) shouldBe expectedPath
            }
        }

        test("데스크톱 앱은 내려받은 파일을 앱 파일 폴더 안의 임시 폴더에 둔다") {
            resolveFileDownloadTemporaryDirectory(appFileDirectory = Paths.get("/Users/user/Library/Application Support/Diary")) shouldBe Paths.get("/Users/user/Library/Application Support/Diary/DownloadTemporary")
        }
    })
