package io.github.taetae98coding.diary.domain.share

public const val MAX_SHARE_TEXT_BYTES: Int = 64 * 1024

private val contactMimeTypeSet: Set<String> = setOf("text/x-vcard", "text/vcard", "text/directory")
private const val EVENT_MIME_TYPE: String = "text/calendar"

public sealed interface ShareFile {
    public data object None : ShareFile

    public data class Attached(
        val mimeType: String,
    ) : ShareFile
}

public data class ShareRequest(
    val text: String,
    val subject: String,
    val file: ShareFile,
)

public sealed interface ShareReadResult {
    public data class Read(
        val content: ShareContent,
    ) : ShareReadResult

    public data object TooLong : ShareReadResult

    public data object Unreadable : ShareReadResult
}

// readFile은 파일 내용을 앞에서부터 나눈 조각으로 consume에 넘기고 그 결과를 돌려준다. 줄바꿈 바로 뒤에서는 반드시 조각을 나누므로 줄의 시작은 늘 조각의 시작이다.
// consume은 한도를 넘는지 알 수 있는 길이까지만 모으므로, 큰 파일도 끝까지 담아 두지 않는다.
public suspend fun ShareRequest.read(readFile: suspend (consume: (Sequence<String>) -> String) -> String): ShareReadResult =
    when (file) {
        ShareFile.None -> readWithin(text = text, subject = subject) { ShareContent.Text(text = text, subject = subject) }
        is ShareFile.Attached -> file.read(readFile = readFile)
    }

private suspend fun ShareFile.Attached.read(readFile: suspend (consume: (Sequence<String>) -> String) -> String): ShareReadResult {
    val normalized = mimeType.substringBefore(';').trim().lowercase()

    return when {
        normalized in contactMimeTypeSet -> {
            readFile { pieces -> pieces.joinWithinLimit(removesPhoto = true) }.let { text -> readWithin(text = text) { ShareContent.Contact(vCard = text) } }
        }

        normalized == EVENT_MIME_TYPE -> {
            readFile { pieces -> pieces.joinWithinLimit(removesPhoto = false) }.let { text -> readWithin(text = text) { ShareContent.Event(iCalendar = text) } }
        }

        else -> ShareReadResult.Unreadable
    }
}

// 한도를 넘는다는 것을 알 수 있는 길이까지만 모은다.
private fun Sequence<String>.joinWithinLimit(removesPhoto: Boolean): String {
    val builder = StringBuilder()
    var bytes = 0
    for (piece in if (removesPhoto) withoutPhoto() else this) {
        builder.append(piece)
        bytes += piece.utf8Size()
        if (bytes > MAX_SHARE_TEXT_BYTES) break
    }

    return builder.toString()
}

private fun Sequence<String>.withoutPhoto(): Sequence<String> =
    sequence {
        val filter = PhotoFilter()
        for (piece in this@withoutPhoto) {
            filter.accept(piece)?.let { yield(it) }
        }
        filter.rest()?.let { yield(it) }
    }

// 줄의 시작은 속성 이름이 끝날 때까지 모아 두었다가 사진인지 정한 뒤 넘긴다.
private class PhotoFilter {
    private val lineStart = StringBuilder()
    private var isLineStart = true
    private var isInPhoto = false

    // 넘길 글을 돌려주고, 사진이거나 아직 정하지 못했으면 null을 돌려준다.
    fun accept(piece: String): String? {
        val decided = if (isLineStart) decideLineStart(piece) else piece
        if (decided == null) return null

        isLineStart = decided.endsWith('\n')
        return decided.takeUnless { isInPhoto }
    }

    fun rest(): String? = lineStart.toString().takeUnless { it.isEmpty() || it.isPhotoProperty() }

    private fun decideLineStart(piece: String): String? {
        lineStart.append(piece)
        if (!lineStart.isDecidable()) return null

        val line = lineStart.toString()
        lineStart.clear()
        if (!line.isContinuationLine()) isInPhoto = line.isPhotoProperty()
        return line
    }
}

// 한도를 넘는 줄 시작은 사진이 아니어도 한도를 넘으므로 더 모으지 않는다.
private fun CharSequence.isDecidable(): Boolean = isContinuationLine() || any { it == ';' || it == ':' || it == '\n' } || length > MAX_SHARE_TEXT_BYTES

private fun CharSequence.isContinuationLine(): Boolean = startsWith(' ') || startsWith('\t')

// 속성 이름 앞에는 item1.처럼 묶음 이름이 붙을 수 있고, 이름 뒤에는 매개변수(;)나 값(:)이 온다.
private fun String.isPhotoProperty(): Boolean {
    val end = indexOfFirst { it == ';' || it == ':' }
    if (end < 0) return false

    return substring(0, end).substringAfterLast('.').equals("PHOTO", ignoreCase = true)
}

private inline fun readWithin(
    text: String,
    subject: String = "",
    content: () -> ShareContent,
): ShareReadResult =
    when {
        text.isEmpty() -> ShareReadResult.Unreadable
        text.utf8Size() + subject.utf8Size() > MAX_SHARE_TEXT_BYTES -> ShareReadResult.TooLong
        else -> ShareReadResult.Read(content = content())
    }

private fun String.utf8Size(): Int = encodeToByteArray().size
