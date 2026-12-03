package com.swahilib.legal

import android.content.Context
import com.swahilib.core.common.utils.PrefConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Stores the accepted privacy-policy version for the Huawei flavor.
@Singleton
class LegalAgreementRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences =
        context.getSharedPreferences(PrefConstants.PREFERENCE_FILE, Context.MODE_PRIVATE)

    // Returns whether the current policy version was accepted.
    fun hasAccepted(version: String): Boolean =
        preferences.getString(ACCEPTED_PRIVACY_POLICY_VERSION, "") == version

    // Records acceptance of the current policy version.
    fun accept(version: String) {
        preferences.edit().putString(ACCEPTED_PRIVACY_POLICY_VERSION, version).apply()
    }

    private companion object {
        const val ACCEPTED_PRIVACY_POLICY_VERSION = "accepted_privacy_policy_version"
    }
}
