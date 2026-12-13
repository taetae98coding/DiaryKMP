package io.github.taetae98coding.diary.core.datastore.impl.datasource

import io.github.taetae98coding.diary.core.datastore.impl.DataStoreModule
import io.github.taetae98coding.diary.core.datastore.impl.SettingPathResolver
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.nio.file.Files

class LegacyFileDownloadSettingLocalDataSourceImplTest :
    FunSpec({
        test("TC-2466fab5-57fd-4c44-8264-f754b5ee9bed 이전 버전의 다운로드 위치 설정을 지우고 다른 설정은 남긴다") {
            runTest {
                val directory = Files.createTempDirectory("setting").toFile()
                val legacy = directory.resolve(DataStoreModule.FILE_DOWNLOAD_SETTING_NAME).apply { writeText(Arb.alphanumericString().next()) }
                val other = directory.resolve(Arb.alphanumericString(prefix = "setting-").next()).apply { writeText(Arb.alphanumericString().next()) }
                val dataSource =
                    LegacyFileDownloadSettingLocalDataSourceImpl(
                        pathResolver = SettingPathResolver { name -> directory.resolve(name).absolutePath },
                        dispatcher = StandardTestDispatcher(testScheduler),
                    )

                dataSource.delete()

                legacy.exists() shouldBe false
                other.exists() shouldBe true
            }
        }

        test("이전 버전의 다운로드 위치 설정이 없어도 지우기가 실패하지 않는다") {
            runTest {
                val directory = Files.createTempDirectory("setting").toFile()
                val dataSource =
                    LegacyFileDownloadSettingLocalDataSourceImpl(
                        pathResolver = SettingPathResolver { name -> directory.resolve(name).absolutePath },
                        dispatcher = StandardTestDispatcher(testScheduler),
                    )

                dataSource.delete()

                directory.resolve(DataStoreModule.FILE_DOWNLOAD_SETTING_NAME).exists() shouldBe false
            }
        }
    })
