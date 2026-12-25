package dev.bots.weback.core

/**
 * Support for Google Pixel devices with an unlocked bootloader.
 *
 * An unlocked Pixel does not need a kernel exploit: the KernelSU manager patches
 * init_boot.img and the user flashes it from a PC with fastboot. This helper detects
 * that case from system properties and returns the step list the UI shows.
 */
data class PixelGuidance(
    val model: String,
    val steps: List<Pair<String, String>>,
)

object PixelSupport {

    fun isPixel(brand: String?, model: String?): Boolean =
        brand?.equals("google", ignoreCase = true) == true ||
            model?.startsWith("Pixel", ignoreCase = true) == true

    /**
     * ro.boot.flash.locked is 0 when the bootloader is unlocked;
     * ro.boot.verifiedbootstate is orange for the same state.
     */
    fun bootloaderUnlocked(flashLocked: String?, verifiedBootState: String?): Boolean =
        flashLocked == "0" || verifiedBootState.equals("orange", ignoreCase = true)

    fun guidance(
        model: String?,
        brand: String?,
        flashLocked: String?,
        verifiedBootState: String?,
    ): PixelGuidance? {
        if (!isPixel(brand, model)) return null
        if (!bootloaderUnlocked(flashLocked, verifiedBootState)) return null
        return PixelGuidance(
            model = model ?: "Pixel",
            steps = listOf(
                "Get init_boot.img" to
                    "Download the factory image for your exact build from Google and unpack init_boot.img.",
                "Patch it" to
                    "In the KernelSU manager tap Install and select the init_boot.img to patch.",
                "Flash from a PC" to
                    "adb reboot bootloader, then fastboot flash init_boot <patched>.img, then fastboot reboot.",
                "Confirm" to
                    "Open the KernelSU manager and check root. No exploit needed on an unlocked Pixel.",
            ),
        )
    }
}
