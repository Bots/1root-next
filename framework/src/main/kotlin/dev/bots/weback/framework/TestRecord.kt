package dev.bots.weback.framework

import kotlinx.serialization.Serializable

@Serializable
data class TestRecord(
    val target: DeviceTarget,
    val methodId: String,
    val outcome: TestOutcome,
    val timestamp: Long,
    val verified: Boolean = false,
    val note: String? = null,
    val logExcerpt: String? = null,
)
