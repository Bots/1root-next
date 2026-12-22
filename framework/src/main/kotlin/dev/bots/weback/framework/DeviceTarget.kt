package dev.bots.weback.framework

import kotlinx.serialization.Serializable

@Serializable
data class DeviceTarget(
    val model: String,
    val device: String,
    val kernelRelease: String,
    val kernelVersion: String? = null,
    val android: String? = null,
    val sdk: Int? = null,
    val fingerprint: String? = null,
    val profileId: String? = null,
    val bootId: String? = null,
    val managerPackage: String? = null,
    val managerAppId: Int? = null,
    val managerLib: String? = null,
    val shizukuGranted: Boolean = false,
    val selinuxEnforcing: Boolean = true,
    val tracefsAvailable: Boolean = true,
    val slabinfoReadable: Boolean = true,
    val kdp: Boolean = true,
    val rkp: Boolean = true,
    val defex: Boolean = true,
)
