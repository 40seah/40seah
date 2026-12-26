package app.fortyseah.data.sync

/** [data] compressed by the phone's own zlib (RFC 1950), which either phone reads. */
internal expect fun deflate(data: ByteArray): ByteArray

/** What [deflate] compressed; null for bytes that are no zlib data, or that open to more than [limit] bytes. */
internal expect fun inflate(
    data: ByteArray,
    limit: Long,
): ByteArray?
