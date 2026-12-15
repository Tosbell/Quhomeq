package com.example.model

import androidx.compose.runtime.Immutable

/**
 * Immutable data class managing custom call themes, incoming/active call background images,
 * and caller profile pictures with deterministic priority resolution:
 * 1. Live call override (picked right as a call rings or is active)
 * 2. Contact-specific personalization (custom design, background, or profile picture)
 * 3. Active PhoneCallDesign defaults
 */
@Immutable
data class CallManager(
    val activeCall: ActiveCallState? = null,
    val activeTheme: PhoneCallDesign = DefaultPhoneDesigns.presets().first(),
    val availableThemes: List<PhoneCallDesign> = DefaultPhoneDesigns.presets(),
    val contactProfile: ContactRecord? = null,
    val customBackgroundImageFile: String? = null,
    val customProfilePictureFile: String? = null,
    val deviceContactPhotoUri: String? = null
) {
    val isInCall: Boolean
        get() = activeCall != null

    val effectiveBackgroundImageFile: String?
        get() = customBackgroundImageFile?.takeIf { it.isNotBlank() }
            ?: activeCall?.overrideBackgroundFile?.takeIf { it.isNotBlank() }
            ?: contactProfile?.customCallBackgroundFile?.takeIf { it.isNotBlank() }
            ?: activeTheme.backgroundImageFile?.takeIf { it.isNotBlank() }

    val effectiveProfilePictureFile: String?
        get() = customProfilePictureFile?.takeIf { it.isNotBlank() }
            ?: activeCall?.overrideAvatarFile?.takeIf { it.isNotBlank() }
            ?: contactProfile?.customAvatarFile?.takeIf { it.isNotBlank() }
            ?: activeTheme.defaultCallerAvatarFile?.takeIf { it.isNotBlank() }

    val effectiveDevicePhotoUri: String?
        get() = deviceContactPhotoUri?.takeIf { it.isNotBlank() }
            ?: contactProfile?.devicePhotoUri?.takeIf { it.isNotBlank() }

    val hasCustomPhotoBackground: Boolean
        get() = !effectiveBackgroundImageFile.isNullOrBlank()

    val effectiveBackgroundMode: DesignBackgroundMode
        get() = if (hasCustomPhotoBackground) DesignBackgroundMode.CUSTOM_PHOTO else activeTheme.backgroundMode

    fun withTheme(themeId: String): CallManager {
        val nextTheme = availableThemes.firstOrNull { it.id == themeId } ?: return this
        return copy(
            activeTheme = nextTheme,
            activeCall = activeCall?.copy(overrideDesignId = nextTheme.id)
        )
    }

    fun withBackgroundImage(fileName: String?): CallManager {
        return copy(
            customBackgroundImageFile = fileName,
            activeCall = activeCall?.copy(overrideBackgroundFile = fileName)
        )
    }

    fun withProfilePicture(fileName: String?): CallManager {
        return copy(
            customProfilePictureFile = fileName,
            activeCall = activeCall?.copy(overrideAvatarFile = fileName)
        )
    }

    companion object {
        fun resolve(
            activeCall: ActiveCallState?,
            suiteState: CommunicationSuiteState,
            contacts: List<ContactRecord>,
            normalizePhone: (String) -> String = { raw ->
                val digits = raw.filter { it.isDigit() }
                if (digits.length > 10) digits.takeLast(10) else digits
            }
        ): CallManager {
            val themes = suiteState.phoneDesigns.ifEmpty { DefaultPhoneDesigns.presets() }
            val fallbackTheme = themes.firstOrNull { it.id == suiteState.activePhoneDesignId } ?: themes.first()

            if (activeCall == null) {
                return CallManager(
                    activeCall = null,
                    activeTheme = fallbackTheme,
                    availableThemes = themes,
                    contactProfile = null,
                    customBackgroundImageFile = fallbackTheme.backgroundImageFile,
                    customProfilePictureFile = fallbackTheme.defaultCallerAvatarFile,
                    deviceContactPhotoUri = null
                )
            }

            val callKey = normalizePhone(activeCall.phoneNumber)
            val matchedContact = contacts.firstOrNull { c ->
                (activeCall.contactId != null && c.id == activeCall.contactId) ||
                    (callKey.isNotBlank() && normalizePhone(c.phoneNumber) == callKey)
            }

            val targetThemeId = activeCall.overrideDesignId?.takeIf { it.isNotBlank() }
                ?: matchedContact?.customCallDesignId?.takeIf { it.isNotBlank() }
                ?: suiteState.activePhoneDesignId

            val resolvedTheme = themes.firstOrNull { it.id == targetThemeId } ?: fallbackTheme

            val resolvedBg = activeCall.overrideBackgroundFile?.takeIf { it.isNotBlank() }
                ?: matchedContact?.customCallBackgroundFile?.takeIf { it.isNotBlank() }
                ?: resolvedTheme.backgroundImageFile?.takeIf { it.isNotBlank() }

            val resolvedAvatar = activeCall.overrideAvatarFile?.takeIf { it.isNotBlank() }
                ?: matchedContact?.customAvatarFile?.takeIf { it.isNotBlank() }
                ?: resolvedTheme.defaultCallerAvatarFile?.takeIf { it.isNotBlank() }

            return CallManager(
                activeCall = activeCall.copy(
                    displayName = matchedContact?.name ?: activeCall.displayName,
                    contactId = matchedContact?.id ?: activeCall.contactId,
                    overrideDesignId = resolvedTheme.id,
                    overrideBackgroundFile = resolvedBg,
                    overrideAvatarFile = resolvedAvatar
                ),
                activeTheme = resolvedTheme,
                availableThemes = themes,
                contactProfile = matchedContact,
                customBackgroundImageFile = resolvedBg,
                customProfilePictureFile = resolvedAvatar,
                deviceContactPhotoUri = matchedContact?.devicePhotoUri
            )
        }
    }
}
