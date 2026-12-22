package com.example.privacy

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Every user-facing field, action, or space whose visibility/participation can be controlled. */
enum class PrivacyResource {
    PROFILE_PHOTO,
    BIO_ABOUT,
    LAST_SEEN,
    READ_RECEIPTS,
    DIRECT_MESSAGES,
    CALLS_CONFERENCE,
    STORIES,
    TAGS_CHANNELS,
    GROUP_INVITES
}

/** Audience modes supporting exact member allow-lists, exclusions, and specific group scoping. */
enum class AudienceMode {
    EVERYBODY,
    CONTACTS,
    SPECIFIC_GROUPS,
    ALLOW_LIST,
    EXCEPT_LIST,
    NOBODY
}

data class ResourceRule(
    val mode: AudienceMode = AudienceMode.EVERYBODY,
    val allowedGroupIds: Set<String> = emptySet(),
    val includedPubkeys: Set<String> = emptySet(),
    val excludedPubkeys: Set<String> = emptySet()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("mode", mode.name)
        put("groups", JSONArray(allowedGroupIds.sorted()))
        put("include", JSONArray(includedPubkeys.sorted()))
        put("exclude", JSONArray(excludedPubkeys.sorted()))
    }

    companion object {
        fun fromJson(obj: JSONObject?): ResourceRule {
            if (obj == null) return ResourceRule()
            val mode = runCatching {
                AudienceMode.valueOf(obj.optString("mode", AudienceMode.EVERYBODY.name))
            }.getOrDefault(AudienceMode.EVERYBODY)
            return ResourceRule(
                mode = mode,
                allowedGroupIds = obj.optJSONArray("groups").toStringSet(),
                includedPubkeys = obj.optJSONArray("include").toStringSet(),
                excludedPubkeys = obj.optJSONArray("exclude").toStringSet()
            )
        }
    }
}

data class PrivacyPolicy(
    val rules: Map<PrivacyResource, ResourceRule> = PrivacyAccessEngine.defaultRules()
) {
    fun ruleFor(resource: PrivacyResource): ResourceRule =
        rules[resource] ?: PrivacyAccessEngine.defaultRuleFor(resource)

    fun withRule(resource: PrivacyResource, rule: ResourceRule): PrivacyPolicy =
        copy(rules = rules.toMutableMap().apply { put(resource, rule) })

    fun toJsonString(): String = JSONObject().apply {
        put("v", 1)
        val mapObj = JSONObject()
        PrivacyResource.entries.forEach { res ->
            mapObj.put(res.name, ruleFor(res).toJson())
        }
        put("rules", mapObj)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): PrivacyPolicy {
            if (raw.isNullOrBlank()) return PrivacyPolicy()
            return runCatching {
                val obj = JSONObject(raw)
                val mapObj = obj.optJSONObject("rules") ?: return@runCatching PrivacyPolicy()
                val loaded = PrivacyAccessEngine.defaultRules().toMutableMap()
                PrivacyResource.entries.forEach { res ->
                    mapObj.optJSONObject(res.name)?.let { loaded[res] = ResourceRule.fromJson(it) }
                }
                PrivacyPolicy(loaded)
            }.getOrDefault(PrivacyPolicy())
        }
    }
}

/**
 * Granular audience & visibility evaluator.
 * Lets users decide precisely who can see or participate in each field, DM, conference, or tag.
 */
object PrivacyAccessEngine {
    fun defaultRuleFor(resource: PrivacyResource): ResourceRule = when (resource) {
        PrivacyResource.LAST_SEEN,
        PrivacyResource.GROUP_INVITES -> ResourceRule(mode = AudienceMode.CONTACTS)
        else -> ResourceRule(mode = AudienceMode.EVERYBODY)
    }

    fun defaultRules(): Map<PrivacyResource, ResourceRule> =
        PrivacyResource.entries.associateWith { defaultRuleFor(it) }

    /**
     * Evaluates whether [viewerPubkey] is allowed to see/access [resource].
     * Always denies explicitly excluded pubkeys; always allows self.
     */
    fun canView(
        policy: PrivacyPolicy,
        resource: PrivacyResource,
        viewerPubkey: String,
        selfPubkey: String,
        contacts: Set<String> = emptySet(),
        viewerGroupIds: Set<String> = emptySet()
    ): Boolean {
        val viewer = viewerPubkey.trim().lowercase()
        val self = selfPubkey.trim().lowercase()
        if (viewer.isNotEmpty() && viewer == self) return true
        val rule = policy.ruleFor(resource)
        val normExcluded = rule.excludedPubkeys.map { it.trim().lowercase() }.toSet()
        val normIncluded = rule.includedPubkeys.map { it.trim().lowercase() }.toSet()
        val normContacts = contacts.map { it.trim().lowercase() }.toSet()

        if (viewer in normExcluded) return false
        return when (rule.mode) {
            AudienceMode.EVERYBODY -> true
            AudienceMode.CONTACTS -> viewer in normContacts
            AudienceMode.SPECIFIC_GROUPS -> {
                if (viewer in normIncluded) true
                else rule.allowedGroupIds.isNotEmpty() && viewerGroupIds.any { it in rule.allowedGroupIds }
            }
            AudienceMode.ALLOW_LIST -> viewer in normIncluded
            AudienceMode.EXCEPT_LIST -> viewer !in normExcluded
            AudienceMode.NOBODY -> false
        }
    }

    fun summaryCount(policy: PrivacyPolicy, rulePredicate: (ResourceRule) -> Boolean): Int =
        PrivacyResource.entries.count { rulePredicate(policy.ruleFor(it)) }
}

object PrivacyAccessStore {
    private const val PREFS_NAME = "mariagram_privacy_policy"
    private const val KEY_POLICY = "policy_json"

    fun load(context: Context): PrivacyPolicy {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_POLICY, null)
        return PrivacyPolicy.fromJsonString(raw)
    }

    fun save(context: Context, policy: PrivacyPolicy) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_POLICY, policy.toJsonString())
            .apply()
    }
}

private fun JSONArray?.toStringSet(): Set<String> {
    if (this == null) return emptySet()
    val out = linkedSetOf<String>()
    for (i in 0 until length()) {
        val v = optString(i).trim()
        if (v.isNotEmpty()) out.add(v)
    }
    return out
}
