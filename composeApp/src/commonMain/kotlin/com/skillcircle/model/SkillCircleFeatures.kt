package com.skillcircle.model

import kotlin.math.roundToInt

// Shared constants, URLs, validation, reciprocal matching, search escaping,
// availability, swap expiry/counter-proposal, session lifecycle, reviews,
// moderation, skill taxonomy, onboarding completeness, notifications, and
// workshop guards for issues #31–#71.

object AppLinks {
    const val PRIVACY_POLICY_URL = "https://skillcircle.app/privacy"
    const val TERMS_OF_SERVICE_URL = "https://skillcircle.app/terms"
    const val AUTH_REDIRECT_SCHEME = "skillcircle"
    const val AUTH_REDIRECT_HOST = "auth"
    const val AUTH_REDIRECT_PATH = "/callback"
    const val AUTH_REDIRECT_URL = "skillcircle://auth/callback"
}

// ==================== TEXT LENGTH LIMITS (#40) ====================

const val MAX_NAME_LENGTH = 50
const val MAX_EMAIL_LENGTH = 254
const val MAX_PASSWORD_LENGTH = 128
const val MAX_PHONE_INPUT_LENGTH = 20
const val MAX_WORK_LINK_LENGTH = 250
const val MAX_BIO_LENGTH = 500
const val MAX_LOCATION_LENGTH = 100
const val MAX_SKILL_NAME_LENGTH = 60
const val MAX_PROFILE_SKILLS_LENGTH = 500
const val MAX_MESSAGE_LENGTH = 1000
const val MAX_SWAP_NOTE_LENGTH = 500
const val MAX_CLASS_TOPIC_LENGTH = 140
const val MAX_COMMUNITY_NAME_LENGTH = 60
const val MAX_COMMUNITY_DESC_LENGTH = 400
const val MAX_REVIEW_LENGTH = 600
const val MAX_REPORT_REASON_LENGTH = 300
const val MAX_REPORT_DETAILS_LENGTH = 1000
const val MAX_WORKSHOP_TITLE_LENGTH = 80
const val MAX_WORKSHOP_LOCATION_LENGTH = 120
const val MAX_POST_LENGTH = 1000
const val MIN_USER_AGE_YEARS = 13
const val MAX_USER_AGE_YEARS = 100
const val DEFAULT_SEARCH_PAGE_SIZE = 20
const val MAX_SEARCH_PAGE_SIZE = 50
const val SWAP_EXPIRY_DEFAULT_HOURS = 72L

val RESERVED_USERNAMES: Set<String> = setOf(
    "admin", "administrator", "root", "system", "support", "help",
    "skillcircle", "official", "moderator", "mod", "staff", "api",
    "auth", "login", "signup", "settings", "profile", "null", "undefined"
)

// ==================== SEARCH ESCAPING & PAGINATION (#39) ====================

/**
 * Escapes SQL LIKE wildcards (`\`, `%`, `_`) so user input is matched literally.
 */
fun escapeSqlLikePattern(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (c in raw) {
        when (c) {
            '\\', '%', '_' -> {
                sb.append('\\')
                sb.append(c)
            }
            else -> sb.append(c)
        }
    }
    return sb.toString()
}

fun normalizeSearchPage(limit: Int, offset: Int): Pair<Int, Int> =
    limit.coerceIn(1, MAX_SEARCH_PAGE_SIZE) to offset.coerceAtLeast(0)

/**
 * Literal (non-wildcard) member search match mirroring `public.search_members`.
 * Used to guard backward-compatibility fallbacks so `%`, `_`, and `\` never act as wildcards.
 */
fun matchesMemberSearchLiterally(
    username: String,
    firstName: String,
    lastName: String,
    occupation: String,
    skillOwned: String,
    rawQuery: String,
    skillNames: List<String> = emptyList(),
    skillCategories: List<String> = emptyList()
): Boolean {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return true
    val needle = trimmed.lowercase()
    val handleNeedle = trimmed.trimStart('@').lowercase()
    val fullName = "${firstName.trim()} ${lastName.trim()}".trim().lowercase()
    return (handleNeedle.isNotEmpty() && username.lowercase().contains(handleNeedle)) ||
        fullName.contains(needle) ||
        occupation.lowercase().contains(needle) ||
        skillNames.any { it.lowercase().contains(needle) } ||
        skillCategories.any { it.lowercase().contains(needle) } ||
        (skillNames.isEmpty() && skillOwned.lowercase().contains(needle))
}

/**
 * True when an offset-paginated result filled the clamped limit, indicating another page may exist.
 */
fun hasMoreSearchPages(returnedCount: Int, requestedLimit: Int): Boolean =
    returnedCount >= requestedLimit.coerceIn(1, MAX_SEARCH_PAGE_SIZE)

// ==================== VALIDATORS (#40) ====================

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
private val PHONE_ALLOWED_REGEX = Regex("^\\+?[0-9\\s\\-()]{7,20}$")
private val URL_REGEX = Regex("^https?://[^\\s/$.?#].[^\\s]*$", RegexOption.IGNORE_CASE)

fun validateEmail(raw: String): String? {
    val clean = raw.trim()
    if (clean.isEmpty()) return "Email address is required."
    if (clean.length > MAX_EMAIL_LENGTH) return "Email address is too long."
    if (!EMAIL_REGEX.matches(clean)) return "Enter a valid email address (e.g. name@example.com)."
    val atIdx = clean.indexOf('@')
    val local = clean.substring(0, atIdx)
    val domain = clean.substring(atIdx + 1)
    if (local.startsWith('.') || local.endsWith('.') || local.contains("..")) {
        return "Enter a valid email address (e.g. name@example.com)."
    }
    val labels = domain.split('.')
    if (labels.any { it.isEmpty() || it.startsWith('-') || it.endsWith('-') }) {
        return "Enter a valid email address (e.g. name@example.com)."
    }
    return null
}

fun validatePasswordStrength(raw: String): String? {
    if (raw.length < 8) return "Password must be at least 8 characters."
    if (raw.length > MAX_PASSWORD_LENGTH) return "Password must be $MAX_PASSWORD_LENGTH characters or fewer."
    val hasLetter = raw.any { it.isLetter() }
    val hasDigit = raw.any { it.isDigit() }
    if (!hasLetter || !hasDigit) return "Password must include at least one letter and one number."
    return null
}

fun validatePhone(raw: String, required: Boolean = false): String? {
    val clean = raw.trim()
    if (clean.isEmpty()) return if (required) "Phone number is required." else null
    if (!PHONE_ALLOWED_REGEX.matches(clean)) return "Enter a valid phone number (7–15 digits)."
    val digits = clean.count { it.isDigit() }
    if (digits !in 7..15) return "Enter a valid phone number (7–15 digits)."
    return null
}

fun validateUsernameFull(raw: String): String? {
    val clean = normalizeUsername(raw)
    if (clean.length !in 3..24) return "Username must be 3–24 characters."
    if (!clean.all { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }) {
        return "Username can only contain letters, numbers, underscores, and dots."
    }
    if (clean in RESERVED_USERNAMES) return "That username is reserved. Please choose another."
    if (clean.startsWith('.') || clean.endsWith('.') || clean.contains("..")) {
        return "Username cannot start/end with a dot or contain consecutive dots."
    }
    return null
}

fun dobBounds(today: CalendarDate): Pair<CalendarDate, CalendarDate> {
    val minYear = today.year - MAX_USER_AGE_YEARS
    val maxYear = today.year - MIN_USER_AGE_YEARS
    val minDay = today.dayOfMonth.coerceAtMost(daysInGregorianMonth(minYear, today.month))
    val maxDay = today.dayOfMonth.coerceAtMost(daysInGregorianMonth(maxYear, today.month))
    // On Feb 29, if minYear is not a leap year, age on Feb 28 is still MAX_USER_AGE_YEARS
    // while Mar 1 is the earliest date that does not exceed MAX_USER_AGE_YEARS.
    val minDate = if (today.month == 2 && today.dayOfMonth == 29 && minDay == 28) {
        CalendarDate(minYear, 3, 1)
    } else {
        CalendarDate(minYear, today.month, minDay)
    }
    return minDate to CalendarDate(maxYear, today.month, maxDay)
}

fun validateDobAgeRange(date: CalendarDate, today: CalendarDate): String? {
    if (!date.isValid()) return "Please choose a valid date of birth."
    if (date > today) return "Date of birth cannot be in the future."
    val (minDob, maxDob) = dobBounds(today)
    return when {
        date > maxDob -> "You must be at least $MIN_USER_AGE_YEARS years old to use SkillCircle."
        date < minDob -> "Please enter a valid date of birth."
        else -> null
    }
}

fun validateProfileDob(
    dobYear: Int,
    dobMonthIndex0Based: Int,
    dobDay: Int,
    today: CalendarDate
): String? {
    if (dobMonthIndex0Based !in 0..11) return "Please choose a valid date of birth."
    return validateDobAgeRange(CalendarDate(dobYear, dobMonthIndex0Based + 1, dobDay), today)
}

fun validateProfileUpdate(
    previous: UserProfile,
    updated: UserProfile,
    today: CalendarDate
): String? {
    if (updated.firstName != previous.firstName) {
        validateTextLength(updated.firstName, "First name", MAX_NAME_LENGTH, required = false)?.let { return it }
    }
    if (updated.lastName != previous.lastName) {
        validateTextLength(updated.lastName, "Last name", MAX_NAME_LENGTH, required = false)?.let { return it }
    }
    if (updated.email != previous.email && updated.email.isNotBlank()) {
        validateEmail(updated.email)?.let { return it }
    }
    if (updated.phone != previous.phone) {
        validatePhone(updated.phone, required = false)?.let { return it }
    }
    val cleanedUsername = normalizeUsername(updated.username)
    if (cleanedUsername != normalizeUsername(previous.username) && cleanedUsername.isNotBlank()) {
        validateUsernameFull(cleanedUsername)?.let { return it }
    }
    if (updated.location != previous.location) {
        validateTextLength(updated.location, "Location", MAX_LOCATION_LENGTH, required = false)?.let { return it }
    }
    if (updated.description != previous.description) {
        validateTextLength(updated.description, "Bio", MAX_BIO_LENGTH, required = false)?.let { return it }
    }
    if (updated.workLink != previous.workLink) {
        validateWorkLink(updated.workLink)?.let { return it }
    }
    if (updated.skillOwned != previous.skillOwned) {
        validateTextLength(updated.skillOwned, "Teach skills", MAX_PROFILE_SKILLS_LENGTH, required = false)?.let { return it }
    }
    if (updated.achievements != previous.achievements) {
        validateTextLength(updated.achievements, "Learning skills", MAX_PROFILE_SKILLS_LENGTH, required = false)?.let { return it }
    }
    if (updated.dobYear != previous.dobYear ||
        updated.dobMonthIndex != previous.dobMonthIndex ||
        updated.dobDay != previous.dobDay
    ) {
        validateProfileDob(updated.dobYear, updated.dobMonthIndex, updated.dobDay, today)?.let { return it }
    }
    return null
}

fun validateTextLength(value: String, fieldLabel: String, maxLength: Int, required: Boolean = false): String? {
    val clean = value.trim()
    if (required && clean.isEmpty()) return "$fieldLabel is required."
    if (clean.length > maxLength) return "$fieldLabel must be $maxLength characters or fewer."
    return null
}

fun validateWorkLink(raw: String): String? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    if (clean.length > MAX_WORK_LINK_LENGTH) return "Link must be $MAX_WORK_LINK_LENGTH characters or fewer."
    if (!URL_REGEX.matches(clean)) return "Enter a valid link starting with https:// or http://"
    return null
}

fun validateCommunityName(name: String, existingNames: Collection<String>): String? {
    val clean = name.trim()
    if (clean.length < 3) return "Community name must be at least 3 characters."
    if (clean.length > MAX_COMMUNITY_NAME_LENGTH) return "Community name must be $MAX_COMMUNITY_NAME_LENGTH characters or fewer."
    if (existingNames.any { it.trim().equals(clean, ignoreCase = true) }) {
        return "A community with that name already exists."
    }
    return null
}

// ==================== FUTURE DATE / TIME VALIDATION (#31) ====================

fun isFutureCalendarDate(date: CalendarDate, today: CalendarDate): Boolean =
    date.isValid() && date >= today

fun isFutureScheduledSlot(
    date: CalendarDate,
    timingLabel: String,
    today: CalendarDate,
    nowMinutesOfDay: Int? = null
): Boolean {
    if (!date.isValid()) return false
    if (date > today) return true
    if (date < today) return false
    if (nowMinutesOfDay == null) return true
    val startMin = parseStartTimeMinutes(timingLabel)
    return startMin > nowMinutesOfDay
}

fun validateFutureScheduleProposal(
    date: CalendarDate,
    timingLabel: String,
    today: CalendarDate,
    nowMinutesOfDay: Int? = null
): String? {
    if (!date.isValid()) return "Please choose a valid date."
    if (date < today) return "Please choose today or a future date."
    if (date == today && nowMinutesOfDay != null && parseStartTimeMinutes(timingLabel) <= nowMinutesOfDay) {
        return "Please choose a future time slot."
    }
    if (timingLabel.isBlank()) return "Please choose a time slot."
    return null
}

private fun pad2(value: Int): String = if (value < 10) "0$value" else "$value"
private fun pad4(value: Int): String = when {
    value < 10 -> "000$value"
    value < 100 -> "00$value"
    value < 1000 -> "0$value"
    else -> "$value"
}

private fun floorDivLong(a: Long, b: Long): Long {
    val q = a / b
    val r = a % b
    return if (r != 0L && (a xor b) < 0L) q - 1L else q
}

private fun floorModLong(a: Long, b: Long): Long {
    val r = a % b
    return if (r < 0L) r + b else r
}

private const val MILLIS_PER_SECOND = 1_000L
private const val MILLIS_PER_MINUTE = 60_000L

private val ISO_INSTANT_REGEX = Regex(
    """^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?(Z|z|([+-])(\d{2})(?::?(\d{2}))?)$"""
)

/**
 * Formats an epoch millisecond instant as an unambiguous UTC ISO-8601 timestamp (`YYYY-MM-DDTHH:MM:SSZ`).
 */
fun formatEpochMillisAsIsoUtc(epochMillis: Long): String {
    val epochDay = floorDivLong(epochMillis, MILLIS_PER_DAY)
    val msOfDay = floorModLong(epochMillis, MILLIS_PER_DAY)
    val date = CalendarDate.fromEpochDay(epochDay)
    val hour = (msOfDay / MILLIS_PER_HOUR).toInt()
    val minute = ((msOfDay % MILLIS_PER_HOUR) / MILLIS_PER_MINUTE).toInt()
    val second = ((msOfDay % MILLIS_PER_MINUTE) / MILLIS_PER_SECOND).toInt()
    return "${pad4(date.year)}-${pad2(date.month)}-${pad2(date.dayOfMonth)}T${pad2(hour)}:${pad2(minute)}:${pad2(second)}Z"
}

/**
 * Parses an ISO-8601 / PostgreSQL timestamptz string with explicit timezone (`Z`, `+HH:MM`, `-HH`, `+HHMM`)
 * into UTC epoch milliseconds. Returns null if malformed or missing timezone info.
 */
fun parseIsoInstantToEpochMillis(raw: String?): Long? {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return null
    val match = ISO_INSTANT_REGEX.matchEntire(clean) ?: return null
    val g = match.groupValues
    val year = g[1].toIntOrNull() ?: return null
    val month = g[2].toIntOrNull() ?: return null
    val day = g[3].toIntOrNull() ?: return null
    val date = CalendarDate(year, month, day)
    if (!date.isValid()) return null
    val hour = g[4].toIntOrNull() ?: return null
    val minute = g[5].toIntOrNull() ?: return null
    val second = g[6].toIntOrNull() ?: 0
    if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
    val fractionDigits = g[7]
    val millis = if (fractionDigits.isNotEmpty()) {
        fractionDigits.take(3).padEnd(3, '0').toIntOrNull() ?: 0
    } else {
        0
    }
    val tzToken = g[8]
    val offsetSeconds = if (tzToken.equals("Z", ignoreCase = true)) {
        0L
    } else {
        val sign = if (g[9] == "-") -1L else 1L
        val offH = g[10].toIntOrNull() ?: return null
        val offM = g[11].toIntOrNull() ?: 0
        if (offH !in 0..18 || offM !in 0..59) return null
        sign * (offH * 3600L + offM * 60L)
    }
    val localEpochMs = date.toEpochDay() * MILLIS_PER_DAY +
        hour * MILLIS_PER_HOUR +
        minute * MILLIS_PER_MINUTE +
        second * MILLIS_PER_SECOND +
        millis
    return localEpochMs - offsetSeconds * MILLIS_PER_SECOND
}

fun formatTime12(hour24: Int, minute: Int): String {
    val h = ((hour24 % 24) + 24) % 24
    val m = minute.coerceIn(0, 59)
    val suffix = if (h < 12) "am" else "pm"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "$h12:${pad2(m)} $suffix"
}

fun formatTimeRange12(startHour24: Int, startMinute: Int, durationMinutes: Int = 60): String {
    val totalStart = ((startHour24 * 60 + startMinute) % 1440 + 1440) % 1440
    val totalEnd = (totalStart + durationMinutes.coerceAtLeast(15)) % 1440
    val endH = totalEnd / 60
    val endM = totalEnd % 60
    return "${formatTime12(totalStart / 60, totalStart % 60)} - ${formatTime12(endH, endM)}"
}

fun formatLocalSlotLabel(
    date: CalendarDate,
    hour24: Int,
    minute: Int,
    timezoneLabel: String
): String {
    val base = "${date.shortDayName}, ${date.dayOfMonth} ${date.shortMonthName} ${date.year} · ${formatTime12(hour24, minute)}"
    val tz = timezoneLabel.trim()
    return if (tz.isNotEmpty()) "$base ($tz)" else base
}

/**
 * Formats an ISO-8601 timestamp in the viewer's local timezone using [toLocalDateTime].
 */
fun formatInstantInLocalTimezone(
    isoTimestamp: String?,
    timezoneLabel: String,
    toLocalDateTime: (Long) -> Pair<CalendarDate, Int>
): String? {
    val epochMs = parseIsoInstantToEpochMillis(isoTimestamp) ?: return null
    val (localDate, minutesOfDay) = toLocalDateTime(epochMs)
    val hour = (minutesOfDay / 60).coerceIn(0, 23)
    val minute = (minutesOfDay % 60).coerceIn(0, 59)
    return formatLocalSlotLabel(localDate, hour, minute, timezoneLabel)
}

/**
 * Prefers rendering the timestamped [proposedStartAt] in the recipient's local timezone;
 * falls back to [fallbackProposedTime] only for legacy rows without a timestamp.
 */
fun resolveSwapDisplayTime(
    proposedStartAt: String?,
    fallbackProposedTime: String,
    timezoneLabel: String,
    toLocalDateTime: (Long) -> Pair<CalendarDate, Int>
): String =
    formatInstantInLocalTimezone(proposedStartAt, timezoneLabel, toLocalDateTime)
        ?: fallbackProposedTime.trim()

fun validateFutureDateTime(
    date: CalendarDate,
    hour24: Int,
    minute: Int,
    today: CalendarDate,
    nowMinutesOfDay: Int
): String? {
    if (!date.isValid()) return "Please choose a valid date."
    if (hour24 !in 0..23 || minute !in 0..59) return "Please choose a valid time."
    if (date < today) return "Please choose today or a future date."
    if (date == today && (hour24 * 60 + minute) <= nowMinutesOfDay) {
        return "Please choose a future time."
    }
    return null
}

fun validateFutureInstantTimestamp(
    isoTimestamp: String?,
    nowEpochMillis: Long
): String? {
    val clean = isoTimestamp?.trim().orEmpty()
    if (clean.isEmpty()) return "Please pick a valid future date and time."
    val epochMs = parseIsoInstantToEpochMillis(clean)
        ?: return "Please pick a valid date and time with timezone."
    if (epochMs <= nowEpochMillis) {
        return "Proposed time must be in the future."
    }
    return null
}

fun defaultFutureSwapDateTime(
    today: CalendarDate,
    preferredFreeDays: List<Int> = emptyList()
): Triple<CalendarDate, Int, Int> {
    val futureDates = (1..14).map { today.plusDays(it) }
    val chosenDate = if (preferredFreeDays.isNotEmpty()) {
        futureDates.firstOrNull { it.dayOfWeekMonday0() in preferredFreeDays } ?: futureDates.first()
    } else {
        futureDates.first()
    }
    return Triple(chosenDate, 17, 0)
}

// ==================== ONBOARDING COMPLETENESS (#64) ====================

const val COMPLETENESS_ITEM_NAME = "Name"
const val COMPLETENESS_ITEM_TEACH_SKILL = "Teach skill"
const val COMPLETENESS_ITEM_LEARN_SKILL = "Learn skill"
const val COMPLETENESS_ITEM_AVAILABILITY = "Availability"
const val COMPLETENESS_ITEM_BIO = "Short bio"

val REQUIRED_MATCHABLE_ITEMS: List<String> = listOf(
    COMPLETENESS_ITEM_TEACH_SKILL,
    COMPLETENESS_ITEM_LEARN_SKILL,
    COMPLETENESS_ITEM_AVAILABILITY
)

data class ProfileCompleteness(
    val completedSteps: Int,
    val totalSteps: Int,
    val missingItems: List<String>
) {
    val fraction: Float
        get() = if (totalSteps <= 0) 1f else (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    val percent: Int
        get() = (fraction * 100f).roundToInt().coerceIn(0, 100)
    val requiredMissingItems: List<String>
        get() = missingItems.filter { it in REQUIRED_MATCHABLE_ITEMS }
    val isMatchable: Boolean
        get() = requiredMissingItems.isEmpty()
    val isComplete: Boolean
        get() = missingItems.isEmpty()
}

fun calculateProfileCompleteness(
    fullName: String,
    teachSkills: List<TeachSkillEntry>,
    wantSkills: List<String>,
    freeDays: List<Int>,
    bio: String
): ProfileCompleteness {
    val missing = mutableListOf<String>()
    var done = 0
    val total = 5
    if (fullName.isNotBlank() && fullName != "SkillCircle Member") done++ else missing.add(COMPLETENESS_ITEM_NAME)
    if (teachSkills.isNotEmpty()) done++ else missing.add(COMPLETENESS_ITEM_TEACH_SKILL)
    if (wantSkills.isNotEmpty()) done++ else missing.add(COMPLETENESS_ITEM_LEARN_SKILL)
    if (freeDays.isNotEmpty()) done++ else missing.add(COMPLETENESS_ITEM_AVAILABILITY)
    if (bio.trim().length >= 10) done++ else missing.add(COMPLETENESS_ITEM_BIO)
    return ProfileCompleteness(completedSteps = done, totalSteps = total, missingItems = missing)
}

fun missingOnboardingRequirements(
    teachSkills: List<TeachSkillEntry>,
    wantSkills: List<String>,
    freeDays: List<Int>
): List<String> = buildList {
    if (teachSkills.isEmpty()) add(COMPLETENESS_ITEM_TEACH_SKILL)
    if (wantSkills.isEmpty()) add(COMPLETENESS_ITEM_LEARN_SKILL)
    if (freeDays.isEmpty()) add(COMPLETENESS_ITEM_AVAILABILITY)
}

fun validateOnboardingCompleteness(
    teachSkills: List<TeachSkillEntry>,
    wantSkills: List<String>,
    freeDays: List<Int>
): String? = when {
    teachSkills.isEmpty() -> "Add at least one skill you can teach to continue."
    wantSkills.isEmpty() -> "Choose at least one skill you want to learn to continue."
    freeDays.isEmpty() -> "Select at least one day you are available to swap."
    else -> null
}

fun resolveCompletenessSetupRoute(
    missingItem: String,
    fromAccount: Boolean = true
): AppRoute = when (missingItem) {
    COMPLETENESS_ITEM_TEACH_SKILL,
    COMPLETENESS_ITEM_LEARN_SKILL -> AppRoute.PersonalCore(fromAccount = fromAccount)
    COMPLETENESS_ITEM_AVAILABILITY -> AppRoute.PersonalAvailability(fromAccount = fromAccount)
    COMPLETENESS_ITEM_NAME,
    COMPLETENESS_ITEM_BIO -> AppRoute.PersonalBio(fromAccount = fromAccount)
    else -> AppRoute.PersonalCore(fromAccount = fromAccount)
}

fun resolveOnboardingStepRoute(
    teachSkills: List<TeachSkillEntry>,
    wantSkills: List<String>,
    freeDays: List<Int>
): AppRoute? = when {
    teachSkills.isEmpty() || wantSkills.isEmpty() -> AppRoute.PersonalCore(fromAccount = false)
    freeDays.isEmpty() -> AppRoute.PersonalAvailability(fromAccount = false)
    else -> null
}

fun shouldShowFinishSetupPrompt(
    isLoggedIn: Boolean,
    hasLoadedProfile: Boolean,
    completeness: ProfileCompleteness
): Boolean = isLoggedIn && hasLoadedProfile && !completeness.isMatchable

// ==================== AVAILABILITY (#57) ====================

const val DEFAULT_AVAILABILITY_START_HOUR = 17
const val DEFAULT_AVAILABILITY_END_HOUR = 19
const val DOUBLE_BOOKING_ERROR_MESSAGE = "That time slot is already booked. Please choose a different time."

data class AvailabilityTimePreset(
    val label: String,
    val startHour: Int,
    val endHour: Int
)

val AVAILABILITY_TIME_PRESETS: List<AvailabilityTimePreset> = listOf(
    AvailabilityTimePreset("9am–12pm", 9, 12),
    AvailabilityTimePreset("12pm–3pm", 12, 15),
    AvailabilityTimePreset("5pm–7pm", 17, 19),
    AvailabilityTimePreset("7pm–9pm", 19, 21)
)

data class AvailabilitySlot(
    val dayOfWeek: Int, // 0 = Mon .. 6 = Sun
    val startHour: Int = DEFAULT_AVAILABILITY_START_HOUR,
    val endHour: Int = DEFAULT_AVAILABILITY_END_HOUR,
    val mode: String = "Both"
) {
    fun isValid(): Boolean =
        dayOfWeek in 0..6 && startHour in 0..23 && endHour in 1..24 && endHour > startHour

    fun formatTimeRange(): String =
        "${formatHour12(startHour)} – ${formatHour12(endHour)}"

    fun formatLabel(): String {
        val dayName = WEEKDAY_SHORT_NAMES_MON_FIRST.getOrElse(dayOfWeek) { "Day" }
        return "$dayName · ${formatTimeRange()}"
    }
}

data class BookedSlot(
    val startEpochMs: Long? = null,
    val date: CalendarDate? = null,
    val startMinutesOfDay: Int? = null
)

data class ProposedSwapSlot(
    val date: CalendarDate,
    val hour24: Int,
    val minute: Int = 0,
    val isBooked: Boolean = false
) {
    fun formatChipLabel(): String {
        val dayShort = WEEKDAY_SHORT_NAMES_MON_FIRST.getOrElse(date.dayOfWeekMonday0()) { "" }
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val amPm = if (hour24 < 12) "am" else "pm"
        val timeText = if (minute == 0) "$h12 $amPm" else "$h12:${pad2(minute)} $amPm"
        return "$dayShort ${date.dayOfMonth} · $timeText"
    }
}

fun normalizeAvailabilityMode(mode: String): String = when (mode.trim()) {
    "Online", "In person", "Both" -> mode.trim()
    else -> "Both"
}

fun validateAvailabilityTimeRange(startHour: Int, endHour: Int): String? = when {
    startHour !in 0..23 -> "Start hour must be between 12:00 am and 11:00 pm."
    endHour !in 1..24 -> "End hour must be between 1:00 am and 12:00 am."
    endHour <= startHour -> "End time must be after start time."
    else -> null
}

fun buildAvailabilitySlots(
    freeDays: List<Int>,
    mode: String,
    existingSlots: List<AvailabilitySlot> = emptyList(),
    defaultStartHour: Int = DEFAULT_AVAILABILITY_START_HOUR,
    defaultEndHour: Int = DEFAULT_AVAILABILITY_END_HOUR
): List<AvailabilitySlot> {
    val cleanMode = normalizeAvailabilityMode(mode)
    val safeStart = defaultStartHour.coerceIn(0, 23)
    val safeEnd = defaultEndHour.coerceIn(safeStart + 1, 24)
    val byDay = existingSlots.filter { it.isValid() }.associateBy { it.dayOfWeek }
    return freeDays
        .filter { it in 0..6 }
        .distinct()
        .sorted()
        .map { day ->
            val prev = byDay[day]
            AvailabilitySlot(
                dayOfWeek = day,
                startHour = prev?.startHour ?: safeStart,
                endHour = prev?.endHour ?: safeEnd,
                mode = prev?.mode?.let(::normalizeAvailabilityMode) ?: cleanMode
            )
        }
}

fun formatAvailabilitySummary(
    slots: List<AvailabilitySlot>,
    fallbackFreeDays: List<Int> = emptyList(),
    preferredMode: String = ""
): String {
    val validSlots = slots.filter { it.isValid() }.distinctBy { it.dayOfWeek }.sortedBy { it.dayOfWeek }
    val modeLabel = preferredMode.trim().ifBlank {
        validSlots.firstOrNull()?.mode.orEmpty().trim()
    }
    if (validSlots.isEmpty()) {
        val cleanDays = fallbackFreeDays.filter { it in 0..6 }.distinct().sorted()
        if (cleanDays.isEmpty()) return "Flexible / ask in chat"
        val dayText = cleanDays.joinToString(", ") { WEEKDAY_SHORT_NAMES_MON_FIRST[it] }
        return listOf(dayText, modeLabel).filter { it.isNotBlank() }.joinToString(" · ")
    }
    val ranges = validSlots.map { it.startHour to it.endHour }.distinct()
    val scheduleText = if (ranges.size == 1) {
        val daysText = validSlots.joinToString(", ") { WEEKDAY_SHORT_NAMES_MON_FIRST[it.dayOfWeek] }
        "$daysText · ${validSlots.first().formatTimeRange()}"
    } else {
        validSlots.joinToString(", ") { it.formatLabel() }
    }
    return listOf(scheduleText, modeLabel).filter { it.isNotBlank() }.joinToString(" · ")
}

fun formatHour12(hour24: Int): String {
    val h = ((hour24 % 24) + 24) % 24
    return when {
        h == 0 -> "12:00 am"
        h < 12 -> "$h:00 am"
        h == 12 -> "12:00 pm"
        else -> "${h - 12}:00 pm"
    }
}

fun isSlotBooked(
    date: CalendarDate,
    hour24: Int,
    minute: Int,
    bookedSlots: List<BookedSlot>,
    slotEpochMs: Long? = null
): Boolean {
    val targetMin = hour24 * 60 + minute
    return bookedSlots.any { booked ->
        val epochConflict = booked.startEpochMs != null &&
            slotEpochMs != null &&
            kotlin.math.abs(slotEpochMs - booked.startEpochMs) < 60L * 60L * 1000L
        val localDateConflict = booked.date != null &&
            booked.startMinutesOfDay != null &&
            booked.date == date &&
            kotlin.math.abs(targetMin - booked.startMinutesOfDay) < 60
        epochConflict || localDateConflict
    }
}

fun generateProposedSwapSlots(
    today: CalendarDate,
    nowMinutesOfDay: Int,
    recipientSlots: List<AvailabilitySlot>,
    recipientFreeDays: List<Int> = emptyList(),
    bookedSlots: List<BookedSlot> = emptyList(),
    slotEpochMsProvider: ((CalendarDate, Int, Int) -> Long)? = null,
    daysAhead: Int = 14,
    maxSlots: Int = 12
): List<ProposedSwapSlot> {
    if (maxSlots <= 0 || daysAhead < 0) return emptyList()
    val effectiveSlots = recipientSlots.filter { it.isValid() }.distinctBy { it.dayOfWeek }
        .ifEmpty {
            recipientFreeDays.filter { it in 0..6 }.distinct().sorted().map { day ->
                AvailabilitySlot(dayOfWeek = day)
            }
        }
        .associateBy { it.dayOfWeek }
    if (effectiveSlots.isEmpty()) return emptyList()

    val result = mutableListOf<ProposedSwapSlot>()
    for (offset in 0..daysAhead) {
        val date = today.plusDays(offset)
        val slot = effectiveSlots[date.dayOfWeekMonday0()] ?: continue
        for (hour in slot.startHour until slot.endHour) {
            if (date == today && hour * 60 <= nowMinutesOfDay) continue
            val epochMs = slotEpochMsProvider?.invoke(date, hour, 0)
            val booked = isSlotBooked(date, hour, 0, bookedSlots, epochMs)
            result.add(ProposedSwapSlot(date = date, hour24 = hour, minute = 0, isBooked = booked))
            if (result.size >= maxSlots) return result
        }
    }
    return result
}

fun findBookedSwapConflict(
    date: CalendarDate,
    hour24: Int,
    minute: Int,
    slotEpochMs: Long?,
    myClasses: List<ScheduledClass>,
    mySwaps: List<SwapEntry>,
    recipientBookedSlots: List<BookedSlot> = emptyList()
): String? {
    val proposedMinutes = hour24 * 60 + minute
    val hasMyClassConflict = filterActiveScheduledClasses(myClasses).any { cls ->
        val clsDate = resolveScheduledClassDate(cls) ?: return@any false
        val clsMinutes = parseStartTimeMinutes(cls.timingLabel)
        clsDate == date && clsMinutes in 0..1439 && kotlin.math.abs(clsMinutes - proposedMinutes) < 60
    }
    if (hasMyClassConflict) {
        return "You already have a class booked at that time. Please choose a different slot."
    }

    if (slotEpochMs != null) {
        val hasMySwapConflict = mySwaps.any { swap ->
            if (swap.status !in setOf(SwapStatus.PENDING, SwapStatus.SEEN, SwapStatus.ACCEPTED, SwapStatus.COUNTER_PROPOSED)) {
                return@any false
            }
            val iso = if (swap.status == SwapStatus.COUNTER_PROPOSED && !swap.counterProposedStartAt.isNullOrBlank()) {
                swap.counterProposedStartAt
            } else {
                swap.proposedStartAt
            }
            val existingMs = parseIsoInstantToEpochMillis(iso) ?: return@any false
            kotlin.math.abs(existingMs - slotEpochMs) < 60L * 60L * 1000L
        }
        if (hasMySwapConflict) {
            return "You already have a swap booked or pending at that time. Please choose a different slot."
        }
    }

    if (isSlotBooked(date, hour24, minute, recipientBookedSlots, slotEpochMs)) {
        return DOUBLE_BOOKING_ERROR_MESSAGE
    }
    return null
}

fun isDoubleBookingError(error: Throwable): Boolean {
    val msg = error.message.orEmpty().lowercase()
    return msg.contains("already booked") ||
        msg.contains("slot conflict") ||
        msg.contains("double book")
}

fun hasScheduleConflict(
    existingClasses: List<ScheduledClass>,
    proposedDate: CalendarDate,
    proposedTiming: String
): Boolean {
    val proposedMinutes = parseStartTimeMinutes(proposedTiming)
    return filterActiveScheduledClasses(existingClasses).any { cls ->
        val clsDate = resolveScheduledClassDate(cls) ?: return@any false
        clsDate == proposedDate && parseStartTimeMinutes(cls.timingLabel) == proposedMinutes
    }
}

// ==================== SKILL PARSING, TAXONOMY & RECIPROCAL MATCHING (#36, #56, #62, #63) ====================

const val SKILL_KIND_TEACH = "teach"
const val SKILL_KIND_WANT = "want"

val DEFAULT_SKILL_LEVELS: List<String> = listOf("Beginner", "Intermediate", "Advanced")

val SKILL_TAXONOMY_CATEGORIES: List<String> = listOf(
    "Music",
    "Coding",
    "Design",
    "Languages",
    "Cooking",
    "Fitness",
    "Dance",
    "Creative",
    "Communication",
    "Finance",
    "Other"
)

fun normalizeSkillLevel(level: String?, fallback: String = "Intermediate"): String =
    when (level?.trim()?.lowercase()) {
        "beginner" -> "Beginner"
        "intermediate" -> "Intermediate"
        "advanced" -> "Advanced"
        else -> fallback
    }

fun normalizeSkillCategory(category: String?): String {
    val clean = category?.trim().orEmpty()
    if (clean.isEmpty()) return "Other"
    return SKILL_TAXONOMY_CATEGORIES.firstOrNull { it.equals(clean, ignoreCase = true) } ?: "Other"
}

fun slugifySkillId(rawName: String): String {
    val clean = rawName.trim().lowercase()
    val sb = StringBuilder()
    var lastUnderscore = true
    for (c in clean) {
        if ((c in 'a'..'z') || (c in '0'..'9')) {
            sb.append(c)
            lastUnderscore = false
        } else if (!lastUnderscore) {
            sb.append('_')
            lastUnderscore = true
        }
    }
    val trimmed = sb.toString().trim('_').take(48)
    return trimmed.ifEmpty { "skill_${clean.hashCode().toUInt().toString(16)}" }
}

fun filterSkillCatalog(
    catalog: List<SkillCatalogOption>,
    query: String,
    category: String = "All"
): List<SkillCatalogOption> {
    val needle = query.trim().lowercase()
    val cat = category.trim()
    return catalog
        .filter { option ->
            val catOk = cat.isEmpty() || cat.equals("All", ignoreCase = true) ||
                option.category.equals(cat, ignoreCase = true)
            val queryOk = needle.isEmpty() ||
                option.name.lowercase().contains(needle) ||
                option.category.lowercase().contains(needle)
            catOk && queryOk
        }
        .sortedWith(compareBy<SkillCatalogOption> { it.category.lowercase() }.thenBy { it.name.lowercase() })
}

fun hasExactSkillCatalogMatch(catalog: List<SkillCatalogOption>, rawName: String): Boolean {
    val needle = rawName.trim().lowercase()
    if (needle.isEmpty()) return true
    return catalog.any {
        it.name.trim().lowercase() == needle || it.id.trim().lowercase() == needle
    }
}

fun parseTeachSkillEntries(
    raw: String,
    knownLevels: List<String> = DEFAULT_SKILL_LEVELS
): List<TeachSkillEntry> {
    val clean = raw.trim()
    if (clean.isEmpty()) return emptyList()
    return clean.split(",").mapNotNull { chunk ->
        val part = chunk.trim()
        if (part.isEmpty()) return@mapNotNull null
        val matchedLevel = knownLevels.firstOrNull { part.contains("($it)", ignoreCase = true) }
        val level = matchedLevel ?: "Intermediate"
        val name = if (matchedLevel != null) {
            part.replace("($matchedLevel)", "", ignoreCase = true).trim()
        } else {
            part.substringBefore("(").trim()
        }
        if (name.isNotEmpty()) TeachSkillEntry(name, level) else null
    }
}

/**
 * Extracts explicitly declared skill levels from `skill_owned` (e.g. `"Guitar (Advanced)"`).
 * Skills without a level annotation are omitted so matching never fabricates level points.
 */
fun parseDeclaredTeachSkillLevels(
    raw: String,
    knownLevels: List<String> = DEFAULT_SKILL_LEVELS
): Map<String, String> {
    val clean = raw.trim()
    if (clean.isEmpty()) return emptyMap()
    val levels = mutableMapOf<String, String>()
    clean.split(",").forEach { chunk ->
        val part = chunk.trim()
        if (part.isEmpty()) return@forEach
        val matchedLevel = knownLevels.firstOrNull { part.contains("($it)", ignoreCase = true) }
            ?: return@forEach
        val name = part.replace("($matchedLevel)", "", ignoreCase = true).trim()
        if (name.isNotEmpty()) {
            levels[name.lowercase()] = matchedLevel
        }
    }
    return levels
}

fun parseWantSkillList(raw: String): List<String> =
    raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

fun skillLevelRank(level: String?): Int? = when (level?.trim()?.lowercase()) {
    "beginner", "beginner friendly", "starter" -> 1
    "intermediate", "mid" -> 2
    "advanced", "expert", "pro" -> 3
    else -> null
}

fun inferLevelLabelFromExperience(experienceYears: Int): String? = when {
    experienceYears >= 8 -> "Advanced"
    experienceYears >= 4 -> "Intermediate"
    experienceYears > 0 -> "Beginner"
    else -> null
}

val EXPLORE_MODE_OPTIONS: List<String> = listOf("All", "Online", "In person")
val EXPLORE_LEVEL_OPTIONS: List<String> = listOf("All", "Beginner", "Intermediate", "Advanced")

enum class ExploreSortOption(val label: String) {
    BEST_MATCH("Best match"),
    HIGHEST_RATED("Highest rated"),
    MOST_EXPERIENCED("Most experienced")
}

enum class ExploreFilterChipKind {
    CATEGORY,
    MODE,
    LEVEL,
    LANGUAGE,
    AVAILABILITY_DAY,
    MIN_EXPERIENCE,
    MIN_RATING
}

data class ActiveExploreFilter(
    val kind: ExploreFilterChipKind,
    val label: String
)

data class ExploreFilterState(
    val minExperience: Int = 0,
    val minRating: Float = 0f,
    val category: String = "All",
    val mode: String = "All", // All, Online, In person
    val level: String = "All", // All, Beginner, Intermediate, Advanced
    val language: String = "All",
    val availabilityDay: Int? = null, // 0=Mon..6=Sun or null
    val sortBy: ExploreSortOption = ExploreSortOption.BEST_MATCH
) {
    val activeFilterCount: Int
        get() = listOf(
            category != "All",
            mode != "All",
            level != "All",
            language != "All",
            availabilityDay != null,
            minExperience > 0,
            minRating > 0f
        ).count { it }

    fun activeFilters(): List<ActiveExploreFilter> = buildList {
        if (category != "All") add(ActiveExploreFilter(ExploreFilterChipKind.CATEGORY, category))
        if (mode != "All") add(ActiveExploreFilter(ExploreFilterChipKind.MODE, mode))
        if (level != "All") add(ActiveExploreFilter(ExploreFilterChipKind.LEVEL, level))
        if (language != "All") add(ActiveExploreFilter(ExploreFilterChipKind.LANGUAGE, language))
        val day = availabilityDay
        if (day != null && day in 0..6) {
            add(ActiveExploreFilter(ExploreFilterChipKind.AVAILABILITY_DAY, WEEKDAY_SHORT_NAMES_MON_FIRST[day]))
        }
        if (minExperience > 0) add(ActiveExploreFilter(ExploreFilterChipKind.MIN_EXPERIENCE, "$minExperience+ yrs"))
        if (minRating > 0f) add(ActiveExploreFilter(ExploreFilterChipKind.MIN_RATING, "$minRating+ rating"))
    }

    fun withoutFilter(kind: ExploreFilterChipKind): ExploreFilterState = when (kind) {
        ExploreFilterChipKind.CATEGORY -> copy(category = "All")
        ExploreFilterChipKind.MODE -> copy(mode = "All")
        ExploreFilterChipKind.LEVEL -> copy(level = "All")
        ExploreFilterChipKind.LANGUAGE -> copy(language = "All")
        ExploreFilterChipKind.AVAILABILITY_DAY -> copy(availabilityDay = null)
        ExploreFilterChipKind.MIN_EXPERIENCE -> copy(minExperience = 0)
        ExploreFilterChipKind.MIN_RATING -> copy(minRating = 0f)
    }

    fun resetFilters(): ExploreFilterState = ExploreFilterState(sortBy = sortBy)
}

fun availableExploreLanguages(
    baseLanguages: List<String>,
    candidates: List<Mentor>
): List<String> {
    val seen = mutableSetOf("all")
    val result = mutableListOf("All")
    (baseLanguages + candidates.map { it.language }).forEach { raw ->
        val clean = raw.trim()
        if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
            result.add(clean)
        }
    }
    return result
}

fun matchesExploreMode(mentor: Mentor, modeFilter: String): Boolean {
    val target = modeFilter.trim()
    if (target.isEmpty() || target.equals("All", ignoreCase = true)) return true
    val mentorMode = mentor.preferredMode.trim()
    if (mentorMode.isEmpty()) return false
    return mentorMode.equals("Both", ignoreCase = true) || mentorMode.equals(target, ignoreCase = true)
}

fun matchesExploreLevel(mentor: Mentor, levelFilter: String): Boolean {
    val target = levelFilter.trim()
    if (target.isEmpty() || target.equals("All", ignoreCase = true)) return true
    if (mentor.teachSkillLevels.isNotEmpty()) {
        return mentor.teachSkillLevels.values.any { it.trim().equals(target, ignoreCase = true) }
    }
    return inferLevelLabelFromExperience(mentor.experienceYears)?.equals(target, ignoreCase = true) == true
}

fun matchesExploreLanguage(mentor: Mentor, languageFilter: String): Boolean {
    val target = languageFilter.trim()
    if (target.isEmpty() || target.equals("All", ignoreCase = true)) return true
    return mentor.language.trim().equals(target, ignoreCase = true)
}

fun matchesExploreAvailabilityDay(mentor: Mentor, availabilityDay: Int?): Boolean =
    availabilityDay == null || (availabilityDay in 0..6 && availabilityDay in mentor.freeDays)

private val EXPLORE_CATEGORY_KEYWORDS: Map<String, List<String>> = mapOf(
    "music" to listOf("music", "musician", "guitar", "piano", "vocal", "vocals", "songwriting", "audio", "composer", "producer"),
    "coding" to listOf("coding", "code", "coder", "engineer", "developer", "programming", "software", "python", "javascript", "typescript", "kotlin", "swift", "web"),
    "design" to listOf("design", "designer", "ui", "ux", "ui/ux", "figma", "graphic", "illustration", "branding"),
    "languages" to listOf("language", "languages", "linguist", "english", "hindi", "spanish", "french", "german", "japanese", "kannada", "mandarin", "speaking", "spoken"),
    "cooking" to listOf("cooking", "cook", "chef", "baking", "culinary", "recipe", "recipes", "kitchen"),
    "fitness" to listOf("fitness", "coach", "trainer", "yoga", "workout", "gym", "strength", "running", "health"),
    "dance" to listOf("dance", "dancer", "choreography", "salsa", "hip hop", "ballet", "contemporary")
)

fun matchesExploreCategory(mentor: Mentor, category: String): Boolean {
    val target = category.trim()
    if (target.isEmpty() || target.equals("All", ignoreCase = true)) return true
    if (mentor.teachSkillCategories.any { it.trim().equals(target, ignoreCase = true) }) {
        return true
    }
    val searchableFields = buildList {
        add(mentor.role)
        add(mentor.description)
        addAll(mentor.categoryTags)
        addAll(mentor.teachSkills)
    }.map { it.lowercase() }.filter { it.isNotBlank() }
    val normalizedTarget = target.lowercase()
    val keywords = EXPLORE_CATEGORY_KEYWORDS[normalizedTarget] ?: listOf(normalizedTarget)
    return searchableFields.any { field ->
        keywords.any { kw -> containsSkillPhrase(field, kw) }
    }
}

fun filterAndSortExploreMentors(
    candidates: List<Mentor>,
    rawQuery: String,
    filter: ExploreFilterState,
    currentUserId: String?,
    blockedUserIds: Set<String> = emptySet(),
    matchScoreFor: (Mentor) -> Int = { 0 },
    ratingFor: (Mentor) -> Float = { it.rating },
    reviewsCountFor: (Mentor) -> Int = { it.reviewsCount }
): List<Mentor> {
    val qRaw = rawQuery.trim()
    val qClean = qRaw.removePrefix("@")
    val combined = candidates
        .distinctBy { it.id }
        .filterNot { isPartnerBlocked(it.id, blockedUserIds) }
    val filtered = combined.filter { m ->
        if (!shouldDisplayMemberInExplore(
                memberId = m.id,
                memberUsername = m.effectiveUsername,
                rawQuery = qRaw,
                currentUserId = currentUserId
            )
        ) {
            return@filter false
        }
        val isExactSelfMatch = !currentUserId.isNullOrBlank() &&
            m.id == currentUserId &&
            isExactUsernameQuery(qRaw, m.effectiveUsername)
        val explicitHandleSearch = qRaw.startsWith("@") || isExactSelfMatch
        val catOk = explicitHandleSearch || matchesExploreCategory(m, filter.category)
        val queryOk = qClean.isEmpty() ||
            m.effectiveUsername.contains(qClean, ignoreCase = true) ||
            m.name.contains(qRaw, ignoreCase = true) ||
            m.name.contains(qClean, ignoreCase = true) ||
            m.role.contains(qClean, ignoreCase = true) ||
            m.description.contains(qClean, ignoreCase = true) ||
            m.categoryTags.any { it.contains(qClean, ignoreCase = true) } ||
            m.teachSkills.any { it.contains(qClean, ignoreCase = true) }
        val effectiveRating = ratingFor(m)
        val filterOk = explicitHandleSearch ||
            (m.experienceYears >= filter.minExperience &&
                effectiveRating >= filter.minRating &&
                matchesExploreMode(m, filter.mode) &&
                matchesExploreLevel(m, filter.level) &&
                matchesExploreLanguage(m, filter.language) &&
                matchesExploreAvailabilityDay(m, filter.availabilityDay))
        catOk && queryOk && filterOk
    }
    return when (filter.sortBy) {
        ExploreSortOption.BEST_MATCH -> filtered.sortedWith(
            compareByDescending<Mentor> { matchScoreFor(it) }
                .thenByDescending { ratingFor(it) }
                .thenByDescending { reviewsCountFor(it) }
                .thenBy { it.name.lowercase() }
        )
        ExploreSortOption.HIGHEST_RATED -> filtered.sortedWith(
            compareByDescending<Mentor> { ratingFor(it) }
                .thenByDescending { reviewsCountFor(it) }
                .thenByDescending { matchScoreFor(it) }
                .thenBy { it.name.lowercase() }
        )
        ExploreSortOption.MOST_EXPERIENCED -> filtered.sortedWith(
            compareByDescending<Mentor> { it.experienceYears }
                .thenByDescending { matchScoreFor(it) }
                .thenByDescending { ratingFor(it) }
                .thenBy { it.name.lowercase() }
        )
    }
}

fun emptyExploreMessage(filter: ExploreFilterState, rawQuery: String): String {
    val active = filter.activeFilters()
    val hasQuery = rawQuery.trim().isNotEmpty()
    return when {
        active.isNotEmpty() && hasQuery ->
            "Try removing one filter (such as \"${active.first().label}\") or broadening your search."
        active.isNotEmpty() ->
            "Try removing one filter (such as \"${active.first().label}\") to see more skill partners."
        hasQuery ->
            "Try searching another skill or clearing your search."
        else ->
            "No skill partners are available right now. Check back soon."
    }
}

data class ReciprocalMatchResult(
    val score: Int, // 0..100, 0 means no skill overlap
    val reason: String,
    val teachesWhatIWant: List<String>,
    val wantsWhatITeach: List<String>,
    val levelScore: Int = 0,
    val languageMatched: Boolean = false,
    val modeMatched: Boolean = false,
    val overlappingDaysCount: Int = 0
) {
    val isReciprocal: Boolean
        get() = teachesWhatIWant.isNotEmpty() && wantsWhatITeach.isNotEmpty()
}

private fun isSkillWordBoundary(c: Char): Boolean =
    !(c.isLetterOrDigit() || c == '+' || c == '#')

private fun containsSkillPhrase(haystack: String, needle: String): Boolean {
    if (needle.isEmpty() || haystack.length < needle.length) return false
    var fromIndex = 0
    while (true) {
        val idx = haystack.indexOf(needle, startIndex = fromIndex)
        if (idx < 0) return false
        val beforeOk = idx == 0 || isSkillWordBoundary(haystack[idx - 1])
        val endIdx = idx + needle.length
        val afterOk = endIdx == haystack.length || isSkillWordBoundary(haystack[endIdx])
        if (beforeOk && afterOk) return true
        fromIndex = idx + 1
    }
}

private fun skillTokensMatch(a: String, b: String): Boolean {
    val ca = a.trim().lowercase()
    val cb = b.trim().lowercase()
    if (ca.isEmpty() || cb.isEmpty()) return false
    if (ca == cb) return true
    return containsSkillPhrase(ca, cb) || containsSkillPhrase(cb, ca)
}

private fun resolveSkillLevelRank(
    matchedSkills: List<String>,
    skillLevels: Map<String, String>,
    explicitLevel: String,
    experienceYears: Int
): Int? {
    for (skill in matchedSkills) {
        val exact = skillLevels[skill.trim().lowercase()]
        val mapped = exact ?: skillLevels.entries
            .firstOrNull { skillTokensMatch(it.key, skill) }
            ?.value
        skillLevelRank(mapped)?.let { return it }
    }
    skillLevelRank(explicitLevel)?.let { return it }
    return skillLevelRank(inferLevelLabelFromExperience(experienceYears))
}

fun computeStructuredReciprocalMatch(
    myTeachSkills: List<StructuredSkillMatchInput>,
    myWantSkills: List<StructuredSkillMatchInput>,
    myLanguage: String,
    myMode: String,
    myFreeDays: Set<Int>,
    candidateTeachSkills: List<StructuredSkillMatchInput>,
    candidateWantSkills: List<StructuredSkillMatchInput>,
    candidateLanguage: String = "",
    candidateMode: String = "",
    candidateFreeDays: Set<Int> = emptySet(),
    myExperienceYears: Int = 0,
    candidateExperienceYears: Int = 0
): ReciprocalMatchResult {
    val cleanMyTeach = myTeachSkills.filter { it.name.isNotBlank() || it.skillId.isNotBlank() }
    val cleanMyWant = myWantSkills.filter { it.name.isNotBlank() || it.skillId.isNotBlank() }
    val cleanCandTeach = candidateTeachSkills.filter { it.name.isNotBlank() || it.skillId.isNotBlank() }
    val cleanCandWant = candidateWantSkills.filter { it.name.isNotBlank() || it.skillId.isNotBlank() }

    val teachesIWant = cleanCandTeach.filter { cand ->
        cleanMyWant.any { want ->
            val idMatch = cand.skillId.isNotBlank() && want.skillId.isNotBlank() &&
                cand.skillId.equals(want.skillId, ignoreCase = true)
            idMatch || (
                (cand.skillId.isBlank() || want.skillId.isBlank()) &&
                    skillTokensMatch(cand.name, want.name)
                )
        }
    }.distinctBy { (it.skillId.ifBlank { it.name }).lowercase() }

    val wantsITeach = cleanCandWant.filter { cand ->
        cleanMyTeach.any { teach ->
            val idMatch = cand.skillId.isNotBlank() && teach.skillId.isNotBlank() &&
                cand.skillId.equals(teach.skillId, ignoreCase = true)
            idMatch || (
                (cand.skillId.isBlank() || teach.skillId.isBlank()) &&
                    skillTokensMatch(cand.name, teach.name)
                )
        }
    }.distinctBy { (it.skillId.ifBlank { it.name }).lowercase() }

    val myLevels = buildMap {
        cleanMyTeach.forEach { entry ->
            if (entry.level.isNotBlank()) {
                if (entry.name.isNotBlank()) put(entry.name.trim().lowercase(), entry.level)
                if (entry.skillId.isNotBlank()) put(entry.skillId.trim().lowercase(), entry.level)
            }
        }
    }
    val candLevels = buildMap {
        cleanCandTeach.forEach { entry ->
            if (entry.level.isNotBlank()) {
                if (entry.name.isNotBlank()) put(entry.name.trim().lowercase(), entry.level)
                if (entry.skillId.isNotBlank()) put(entry.skillId.trim().lowercase(), entry.level)
            }
        }
    }

    return scoreReciprocalMatch(
        teachesIWant = teachesIWant.map { it.name.ifBlank { it.skillId } },
        wantsITeach = wantsITeach.map { it.name.ifBlank { it.skillId } },
        fallbackCandidateTeach = cleanCandTeach.map { it.name.ifBlank { it.skillId } },
        myLanguage = myLanguage,
        myMode = myMode,
        myFreeDays = myFreeDays,
        candidateLanguage = candidateLanguage,
        candidateMode = candidateMode,
        candidateFreeDays = candidateFreeDays,
        myLevel = "",
        candidateLevel = "",
        myTeachSkillLevels = myLevels,
        candidateTeachSkillLevels = candLevels,
        myExperienceYears = myExperienceYears,
        candidateExperienceYears = candidateExperienceYears
    )
}

fun computeReciprocalMatch(
    myTeachSkills: List<String>,
    myWantSkills: List<String>,
    myLanguage: String,
    myMode: String,
    myFreeDays: Set<Int>,
    candidateTeachSkills: List<String>,
    candidateWantSkills: List<String>,
    candidateLanguage: String = "",
    candidateMode: String = "",
    candidateFreeDays: Set<Int> = emptySet(),
    myLevel: String = "",
    candidateLevel: String = "",
    myTeachSkillLevels: Map<String, String> = emptyMap(),
    candidateTeachSkillLevels: Map<String, String> = emptyMap(),
    myExperienceYears: Int = 0,
    candidateExperienceYears: Int = 0
): ReciprocalMatchResult {
    val cleanMyTeach = myTeachSkills.map { it.trim() }.filter { it.isNotEmpty() }
    val cleanMyWant = myWantSkills.map { it.trim() }.filter { it.isNotEmpty() }
    val cleanCandidateTeach = candidateTeachSkills.map { it.trim() }.filter { it.isNotEmpty() }
    val cleanCandidateWant = candidateWantSkills.map { it.trim() }.filter { it.isNotEmpty() }

    val teachesIWant = cleanCandidateTeach.filter { cand ->
        cleanMyWant.any { want -> skillTokensMatch(cand, want) }
    }.distinctBy { it.lowercase() }
    val wantsITeach = cleanCandidateWant.filter { cand ->
        cleanMyTeach.any { teach -> skillTokensMatch(cand, teach) }
    }.distinctBy { it.lowercase() }

    return scoreReciprocalMatch(
        teachesIWant = teachesIWant,
        wantsITeach = wantsITeach,
        fallbackCandidateTeach = cleanCandidateTeach,
        myLanguage = myLanguage,
        myMode = myMode,
        myFreeDays = myFreeDays,
        candidateLanguage = candidateLanguage,
        candidateMode = candidateMode,
        candidateFreeDays = candidateFreeDays,
        myLevel = myLevel,
        candidateLevel = candidateLevel,
        myTeachSkillLevels = myTeachSkillLevels,
        candidateTeachSkillLevels = candidateTeachSkillLevels,
        myExperienceYears = myExperienceYears,
        candidateExperienceYears = candidateExperienceYears
    )
}

private fun scoreReciprocalMatch(
    teachesIWant: List<String>,
    wantsITeach: List<String>,
    fallbackCandidateTeach: List<String>,
    myLanguage: String,
    myMode: String,
    myFreeDays: Set<Int>,
    candidateLanguage: String,
    candidateMode: String,
    candidateFreeDays: Set<Int>,
    myLevel: String,
    candidateLevel: String,
    myTeachSkillLevels: Map<String, String>,
    candidateTeachSkillLevels: Map<String, String>,
    myExperienceYears: Int,
    candidateExperienceYears: Int
): ReciprocalMatchResult {
    if (teachesIWant.isEmpty() && wantsITeach.isEmpty()) {
        return ReciprocalMatchResult(
            score = 0,
            reason = if (fallbackCandidateTeach.isNotEmpty()) "Teaches ${fallbackCandidateTeach.first()}" else "SkillCircle member",
            teachesWhatIWant = emptyList(),
            wantsWhatITeach = emptyList()
        )
    }

    // Scoring budget (max = 100):
    // - Two-way skill overlap: 38 + 38 = 76 (+3 each for >1 matched skill = +6, subtotal 82)
    // - Level compatibility: up to 6 (only when both sides have real level/experience data)
    // - Language match: 4 (only when both sides declare a language)
    // - Mode compatibility: up to 4 (only when both sides declare a mode)
    // - Availability overlap: up to 4 (only when both sides declare free days)
    // Guarantees any mutual match (76..100) strictly outranks any one-way match (38..59).
    var score = 0
    if (teachesIWant.isNotEmpty()) score += 38
    if (wantsITeach.isNotEmpty()) score += 38
    if (teachesIWant.size > 1) score += 3
    if (wantsITeach.size > 1) score += 3

    val myRank = resolveSkillLevelRank(
        matchedSkills = wantsITeach,
        skillLevels = myTeachSkillLevels,
        explicitLevel = myLevel,
        experienceYears = myExperienceYears
    )
    val candidateRank = resolveSkillLevelRank(
        matchedSkills = teachesIWant,
        skillLevels = candidateTeachSkillLevels,
        explicitLevel = candidateLevel,
        experienceYears = candidateExperienceYears
    )
    val levelScore = if (myRank != null && candidateRank != null) {
        when (kotlin.math.abs(myRank - candidateRank)) {
            0 -> 6
            1 -> 4
            else -> 1
        }
    } else {
        0
    }
    score += levelScore

    val languageMatched = myLanguage.isNotBlank() &&
        candidateLanguage.isNotBlank() &&
        myLanguage.trim().equals(candidateLanguage.trim(), ignoreCase = true)
    if (languageMatched) {
        score += 4
    }

    val cleanMyMode = myMode.trim()
    val cleanCandidateMode = candidateMode.trim()
    val modeScore = if (cleanMyMode.isNotEmpty() && cleanCandidateMode.isNotEmpty()) {
        when {
            cleanMyMode.equals(cleanCandidateMode, ignoreCase = true) -> 4
            cleanMyMode.equals("Both", ignoreCase = true) || cleanCandidateMode.equals("Both", ignoreCase = true) -> 3
            else -> 0
        }
    } else {
        0
    }
    score += modeScore

    val overlappingDaysCount = if (myFreeDays.isNotEmpty() && candidateFreeDays.isNotEmpty()) {
        myFreeDays.filter { it in 0..6 }.toSet().intersect(candidateFreeDays.filter { it in 0..6 }.toSet()).size
    } else {
        0
    }
    val availabilityScore = when {
        overlappingDaysCount >= 2 -> 4
        overlappingDaysCount == 1 -> 2
        else -> 0
    }
    score += availabilityScore

    val reason = when {
        teachesIWant.isNotEmpty() && wantsITeach.isNotEmpty() ->
            "Teaches ${teachesIWant.first()}, wants ${wantsITeach.first()}"
        teachesIWant.isNotEmpty() ->
            "Teaches ${teachesIWant.first()}"
        else ->
            "Wants to learn ${wantsITeach.first()}"
    }

    return ReciprocalMatchResult(
        score = score.coerceIn(0, 100),
        reason = reason,
        teachesWhatIWant = teachesIWant,
        wantsWhatITeach = wantsITeach,
        levelScore = levelScore,
        languageMatched = languageMatched,
        modeMatched = modeScore > 0,
        overlappingDaysCount = overlappingDaysCount
    )
}

fun rankReciprocalMatches(
    candidates: List<Mentor>,
    currentUserId: String?,
    matchFor: (Mentor) -> ReciprocalMatchResult
): List<Pair<Mentor, ReciprocalMatchResult>> =
    candidates
        .distinctBy { it.id }
        .filter { candidate ->
            currentUserId.isNullOrBlank() || !candidate.id.equals(currentUserId, ignoreCase = true)
        }
        .map { it to matchFor(it) }
        .sortedWith(
            compareByDescending<Pair<Mentor, ReciprocalMatchResult>> { it.second.score }
                .thenByDescending { it.first.rating }
                .thenBy { it.first.name.lowercase() }
        )

// ==================== WORKSHOP JOIN GUARD (#33, #66) ====================

enum class WorkshopJoinGuard {
    ALLOW_JOIN,
    ALLOW_LEAVE,
    ALREADY_FULL,
    INSUFFICIENT_CREDITS
}

fun evaluateWorkshopJoinGuard(
    workshop: WorkshopItem,
    availableCredits: Int,
    creditCost: Int = 1
): WorkshopJoinGuard {
    if (workshop.joined) return WorkshopJoinGuard.ALLOW_LEAVE
    if (workshop.totalSeats <= 0 || workshop.filledSeats >= workshop.totalSeats) {
        return WorkshopJoinGuard.ALREADY_FULL
    }
    val requiredCredits = creditCost.coerceAtLeast(0)
    if (requiredCredits > 0 && availableCredits < requiredCredits) {
        return WorkshopJoinGuard.INSUFFICIENT_CREDITS
    }
    return WorkshopJoinGuard.ALLOW_JOIN
}

fun workshopJoinGuardMessage(guard: WorkshopJoinGuard, creditCost: Int = 1): String? = when (guard) {
    WorkshopJoinGuard.ALLOW_JOIN, WorkshopJoinGuard.ALLOW_LEAVE -> null
    WorkshopJoinGuard.ALREADY_FULL -> "This workshop is full. No seats are currently available."
    WorkshopJoinGuard.INSUFFICIENT_CREDITS -> {
        val required = creditCost.coerceAtLeast(1)
        val unit = if (required == 1) "credit" else "credits"
        "You need at least $required time $unit to join this workshop."
    }
}

fun resolveWorkshopAfterToggle(
    current: WorkshopItem,
    joining: Boolean,
    applied: Boolean,
    duplicate: Boolean,
    serverFilledSeats: Int? = null,
    serverTotalSeats: Int? = null,
    serverWaitlistCount: Int? = null
): WorkshopItem {
    val resolvedTotal = (serverTotalSeats ?: current.totalSeats).coerceAtLeast(1)
    val confirmedMembership = applied || duplicate
    val nextJoined = if (confirmedMembership) joining else current.joined
    val nextSeats = when {
        serverFilledSeats != null -> serverFilledSeats.coerceIn(0, resolvedTotal)
        joining && applied -> (current.filledSeats + 1).coerceIn(0, resolvedTotal)
        !joining && applied -> (current.filledSeats - 1).coerceIn(0, resolvedTotal)
        else -> current.filledSeats.coerceIn(0, resolvedTotal)
    }
    val nextWaitlistCount = (serverWaitlistCount ?: current.waitlistCount).coerceAtLeast(0)
    return current.copy(
        joined = nextJoined,
        waitlisted = if (nextJoined) false else current.waitlisted,
        waitlistCount = nextWaitlistCount,
        filledSeats = nextSeats,
        totalSeats = resolvedTotal
    )
}

enum class WorkshopAction {
    HOST_MANAGE,
    LEAVE,
    JOIN,
    JOIN_WAITLIST,
    LEAVE_WAITLIST,
    INSUFFICIENT_CREDITS
}

fun resolveWorkshopAction(
    workshop: WorkshopItem,
    availableCredits: Int,
    currentUserId: String?
): WorkshopAction {
    if (!currentUserId.isNullOrBlank() && workshop.hostId == currentUserId) {
        return WorkshopAction.HOST_MANAGE
    }
    if (workshop.joined) return WorkshopAction.LEAVE
    val hasOpenSeat = workshop.totalSeats > 0 && workshop.filledSeats < workshop.totalSeats
    val requiredCredits = workshop.creditCost.coerceAtLeast(0)
    if (workshop.waitlisted) {
        return if (hasOpenSeat) {
            if (requiredCredits > 0 && availableCredits < requiredCredits) {
                WorkshopAction.INSUFFICIENT_CREDITS
            } else {
                WorkshopAction.JOIN
            }
        } else {
            WorkshopAction.LEAVE_WAITLIST
        }
    }
    if (!hasOpenSeat) return WorkshopAction.JOIN_WAITLIST
    if (requiredCredits > 0 && availableCredits < requiredCredits) {
        return WorkshopAction.INSUFFICIENT_CREDITS
    }
    return WorkshopAction.JOIN
}

fun resolveWorkshopAfterWaitlistToggle(
    current: WorkshopItem,
    waitlisted: Boolean,
    serverFilledSeats: Int? = null,
    serverTotalSeats: Int? = null,
    serverWaitlistCount: Int? = null
): WorkshopItem {
    val resolvedTotal = (serverTotalSeats ?: current.totalSeats).coerceAtLeast(1)
    val resolvedFilled = (serverFilledSeats ?: current.filledSeats).coerceIn(0, resolvedTotal)
    val resolvedWaitlist = (serverWaitlistCount ?: current.waitlistCount).coerceAtLeast(0)
    return current.copy(
        waitlisted = if (current.joined) false else waitlisted,
        filledSeats = resolvedFilled,
        totalSeats = resolvedTotal,
        waitlistCount = resolvedWaitlist
    )
}

fun formatWorkshopCostLabel(creditCost: Int): String = when {
    creditCost <= 0 -> "Free"
    creditCost == 1 -> "1 credit"
    else -> "$creditCost credits"
}

// ==================== REVIEWS (#60) ====================

data class UserReview(
    val id: String,
    val sessionId: String,
    val reviewerId: String,
    val revieweeId: String,
    val reviewerName: String,
    val stars: Int,
    val tags: List<String> = emptyList(),
    val reviewText: String = "",
    val createdAt: String = ""
)

fun computeAverageRating(reviews: List<UserReview>): Float {
    if (reviews.isEmpty()) return 0f
    val sum = reviews.sumOf { it.stars.coerceIn(1, 5) }
    val raw = sum.toFloat() / reviews.size.toFloat()
    return ((raw * 10f).roundToInt() / 10f)
}

fun formatReviewCountLabel(count: Int): String = when {
    count <= 0 -> "No reviews yet"
    count == 1 -> "1 review"
    else -> "$count reviews"
}

/**
 * Resolves the rating to display for a user or profile.
 * Once reviews have been loaded for the user ([loadedReviews] != null), always derives the
 * rating strictly from those reviews (returning 0f when none exist) instead of a stale fallback.
 */
fun resolveDisplayedRating(
    loadedReviews: List<UserReview>?,
    fallbackRating: Float = 0f
): Float = if (loadedReviews != null) {
    computeAverageRating(loadedReviews)
} else {
    fallbackRating.coerceIn(0f, 5f)
}

// ==================== COMMUNITY POSTS, COMMENTS, MEMBERS & EVENTS (#65) ====================

const val MAX_COMMENT_LENGTH = 500

data class CommunityComment(
    val id: String,
    val postId: String,
    val communityId: String,
    val authorId: String,
    val authorName: String,
    val body: String,
    val createdAt: String = ""
)

data class CommunityPost(
    val id: String,
    val communityId: String,
    val authorId: String,
    val authorName: String,
    val body: String,
    val createdAt: String = "",
    val comments: List<CommunityComment> = emptyList()
)

data class CommunityMemberItem(
    val userId: String,
    val name: String,
    val username: String = "",
    val occupation: String = "",
    val avatarUrl: String = "",
    val isCreator: Boolean = false,
    val joinedAt: String = ""
)

data class CommunityPreview(
    val communityId: String,
    val memberCount: Int = 0,
    val postCount: Int = 0,
    val commentCount: Int = 0,
    val workshopCount: Int = 0,
    val isMember: Boolean = false
)

fun validateCommunityPostBody(raw: String): String? =
    validateTextLength(raw, "Post", MAX_POST_LENGTH, required = true)

fun validateCommunityCommentBody(raw: String): String? =
    validateTextLength(raw, "Comment", MAX_COMMENT_LENGTH, required = true)

fun canPostInCommunity(
    isSignedIn: Boolean,
    isMember: Boolean,
    isCatalogReadOnly: Boolean
): Boolean = isSignedIn && isMember && !isCatalogReadOnly

fun canDeleteCommunityContent(
    currentUserId: String?,
    authorId: String,
    communityCreatorId: String?
): Boolean {
    val uid = currentUserId?.trim().orEmpty()
    if (uid.isEmpty()) return false
    return uid == authorId.trim() || (!communityCreatorId.isNullOrBlank() && uid == communityCreatorId.trim())
}

fun workshopsForCommunity(
    workshops: List<WorkshopItem>,
    communityId: String
): List<WorkshopItem> {
    val cleanId = communityId.trim()
    if (cleanId.isEmpty()) return emptyList()
    return workshops.filter { it.communityId == cleanId }
}

fun linkableWorkshopsForCommunity(
    workshops: List<WorkshopItem>,
    currentUserId: String?,
    communityId: String
): List<WorkshopItem> {
    val uid = currentUserId?.trim().orEmpty()
    val cleanId = communityId.trim()
    if (uid.isEmpty() || cleanId.isEmpty()) return emptyList()
    return workshops.filter { it.hostId == uid && it.communityId != cleanId }
}

fun formatCommunityMemberDisplayName(
    firstName: String,
    lastName: String,
    username: String,
    userId: String
): String {
    val fullName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")
    if (fullName.isNotEmpty()) return fullName
    val handle = normalizeUsername(username)
    if (handle.isNotEmpty()) return "@$handle"
    return "Member (${userId.take(6)})"
}

fun formatMemberCountSummary(memberCount: Int, fallbackLabel: String): String = when {
    memberCount == 1 -> "1 member"
    memberCount > 1 -> "$memberCount members"
    fallbackLabel.isNotBlank() -> "$fallbackLabel members"
    else -> "Members"
}

fun filterBlockedCommunityPosts(
    posts: List<CommunityPost>,
    blockedUserIds: Set<String>
): List<CommunityPost> {
    if (blockedUserIds.isEmpty()) return posts
    return posts.filterNot { it.authorId in blockedUserIds }
}

fun filterBlockedCommunityComments(
    comments: List<CommunityComment>,
    blockedUserIds: Set<String>
): List<CommunityComment> {
    if (blockedUserIds.isEmpty()) return comments
    return comments.filterNot { it.authorId in blockedUserIds }
}

// ==================== CONTACT VISIBILITY (#69, #55) ====================

enum class ContactVisibility(
    val wireValue: String,
    val label: String,
    val description: String
) {
    ACCEPTED_SWAPS(
        "accepted_swaps",
        "Only after accepted swap",
        "Share your phone and email only with members who have an accepted swap with you."
    ),
    NOBODY(
        "nobody",
        "Nobody (hidden)",
        "Keep your phone and email hidden from all other members, even after a swap."
    ),
    EVERYONE(
        "everyone",
        "Everyone signed in",
        "Allow any non-blocked signed-in member to view your phone and email."
    );

    companion object {
        fun fromWire(raw: String?): ContactVisibility =
            when (raw?.trim()?.lowercase()) {
                "nobody" -> NOBODY
                "everyone" -> EVERYONE
                else -> ACCEPTED_SWAPS
            }
    }
}

/**
 * Mirrors server-side `get_mentor_contact()` visibility rules for peer profiles.
 */
fun canDisplayPeerContact(
    contactVisibility: ContactVisibility,
    hasAcceptedSwap: Boolean,
    isSelf: Boolean,
    isBlocked: Boolean
): Boolean {
    if (isSelf) return true
    if (isBlocked) return false
    return when (contactVisibility) {
        ContactVisibility.EVERYONE -> true
        ContactVisibility.ACCEPTED_SWAPS -> hasAcceptedSwap
        ContactVisibility.NOBODY -> false
    }
}

/**
 * Validates an email change submission with confirmation matching.
 */
fun validateEmailChange(
    currentEmail: String,
    newEmail: String,
    confirmEmail: String
): String? {
    val cleanNew = newEmail.trim()
    val cleanConfirm = confirmEmail.trim()
    validateEmail(cleanNew)?.let { return it }
    if (cleanConfirm.isEmpty()) return "Please confirm your new email address."
    if (!cleanNew.equals(cleanConfirm, ignoreCase = true)) {
        return "Email addresses do not match."
    }
    val cleanCurrent = currentEmail.trim()
    if (cleanCurrent.isNotEmpty() && cleanNew.equals(cleanCurrent, ignoreCase = true)) {
        return "Enter a different email address than your current one."
    }
    return null
}

/**
 * Validates a password change submission with strength and confirmation matching.
 */
fun validatePasswordChange(
    newPassword: String,
    confirmPassword: String
): String? {
    validatePasswordStrength(newPassword)?.let { return it }
    if (confirmPassword.isEmpty()) return "Please confirm your new password."
    if (newPassword != confirmPassword) return "Passwords do not match."
    return null
}

// ==================== AUTH DEEP LINK PARSING (#44) ====================

const val PENDING_AUTH_EMAIL_STORAGE_KEY = "pending_auth_email"

enum class AuthDeepLinkErrorKind {
    EXPIRED,
    REUSED,
    WRONG_ACCOUNT,
    INVALID
}

data class AuthDeepLinkOutcome(
    val kind: String, // "recovery", "signup", "error", "unknown"
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val code: String? = null,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val rawType: String? = null,
    val errorKind: AuthDeepLinkErrorKind? = null
)

/**
 * Returns true only for the app's registered Supabase auth callback URL
 * (`skillcircle://auth/callback`), rejecting mismatched schemes, hosts, userinfo, and paths.
 */
fun isAuthCallbackDeepLink(rawUri: String): Boolean {
    val uri = rawUri.trim()
    if (uri.isEmpty()) return false
    val schemeEnd = uri.indexOf("://")
    if (schemeEnd <= 0) return false
    val scheme = uri.substring(0, schemeEnd)
    if (!scheme.equals(AppLinks.AUTH_REDIRECT_SCHEME, ignoreCase = true)) return false
    val afterScheme = uri.substring(schemeEnd + 3)
    val authorityEnd = afterScheme.indexOfFirst { it == '/' || it == '?' || it == '#' }
        .let { if (it < 0) afterScheme.length else it }
    val authority = afterScheme.substring(0, authorityEnd)
    if (authority.contains('@')) return false
    val host = authority.substringBefore(':')
    if (!host.equals(AppLinks.AUTH_REDIRECT_HOST, ignoreCase = true)) return false
    val rest = afterScheme.substring(authorityEnd)
    val path = rest.substringBefore('?').substringBefore('#')
    return path == AppLinks.AUTH_REDIRECT_PATH || path.startsWith("${AppLinks.AUTH_REDIRECT_PATH}/")
}

private fun hexDigitValue(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> -1
}

private fun decodeUrlComponent(raw: String): String {
    val plusDecoded = raw.replace('+', ' ')
    if ('%' !in plusDecoded) return plusDecoded
    val out = ByteArray(plusDecoded.length * 3)
    var outLen = 0
    var i = 0
    while (i < plusDecoded.length) {
        val c = plusDecoded[i]
        if (c == '%' && i + 2 < plusDecoded.length) {
            val hi = hexDigitValue(plusDecoded[i + 1])
            val lo = hexDigitValue(plusDecoded[i + 2])
            if (hi >= 0 && lo >= 0) {
                out[outLen++] = ((hi shl 4) or lo).toByte()
                i += 3
                continue
            }
        }
        val encoded = c.toString().encodeToByteArray()
        encoded.copyInto(out, outLen)
        outLen += encoded.size
        i += 1
    }
    return out.decodeToString(startIndex = 0, endIndex = outLen)
}

private fun parseQueryPairs(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    val out = mutableMapOf<String, String>()
    raw.split('&').forEach { part ->
        val eq = part.indexOf('=')
        if (eq > 0) {
            val key = decodeUrlComponent(part.substring(0, eq)).trim().lowercase()
            val value = decodeUrlComponent(part.substring(eq + 1)).trim()
            if (key.isNotEmpty()) out[key] = value
        }
    }
    return out
}

fun classifyAuthDeepLinkError(errorCode: String?, errorDescription: String? = null): AuthDeepLinkErrorKind {
    val code = errorCode?.trim()?.lowercase().orEmpty()
    val desc = errorDescription?.trim()?.lowercase().orEmpty()
    return when {
        code == "otp_expired" || code == "flow_state_expired" || code == "token_expired" ->
            AuthDeepLinkErrorKind.EXPIRED
        code == "otp_disabled" ||
            code == "flow_state_not_found" ||
            code == "bad_code_verifier" ||
            code == "pkce_code_verifier_not_found" ||
            code == "invalid_grant" ->
            AuthDeepLinkErrorKind.REUSED
        "already used" in desc ||
            "already been used" in desc ||
            "already confirmed" in desc ||
            "reused" in desc ||
            "flow state not found" in desc ||
            "code verifier" in desc ||
            "code_verifier" in desc ||
            "flow_state_not_found" in desc ||
            "invalid grant" in desc ||
            "invalid_grant" in desc ->
            AuthDeepLinkErrorKind.REUSED
        "expired" in desc || "jwt expired" in desc ->
            AuthDeepLinkErrorKind.EXPIRED
        "different account" in desc || "wrong account" in desc || "different email" in desc ->
            AuthDeepLinkErrorKind.WRONG_ACCOUNT
        code == "access_denied" ->
            AuthDeepLinkErrorKind.EXPIRED
        else ->
            AuthDeepLinkErrorKind.INVALID
    }
}

fun authDeepLinkErrorMessage(
    kind: AuthDeepLinkErrorKind,
    serverDescription: String? = null
): String {
    val cleanDesc = serverDescription?.trim()?.takeIf { it.isNotEmpty() }
    return when (kind) {
        AuthDeepLinkErrorKind.EXPIRED ->
            "This link has expired. Please request a new email link."
        AuthDeepLinkErrorKind.REUSED ->
            "This link was already used or is no longer valid. Please request a new one."
        AuthDeepLinkErrorKind.WRONG_ACCOUNT ->
            "This link belongs to a different account. Sign out first to switch accounts."
        AuthDeepLinkErrorKind.INVALID ->
            cleanDesc ?: "Could not complete verification. Please request a new link and try again."
    }
}

fun parseAuthDeepLink(rawUri: String): AuthDeepLinkOutcome {
    val uri = rawUri.trim()
    if (!isAuthCallbackDeepLink(uri)) return AuthDeepLinkOutcome(kind = "unknown")
    val queryPart = uri.substringAfter('?', "").substringBefore('#')
    val fragmentPart = uri.substringAfter('#', "")
    val params = parseQueryPairs(queryPart) + parseQueryPairs(fragmentPart)

    val err = params["error_code"]?.takeIf { it.isNotBlank() }
        ?: params["error"]?.takeIf { it.isNotBlank() }
    if (err != null) {
        val rawDesc = params["error_description"]?.takeIf { it.isNotBlank() }
        val errKind = classifyAuthDeepLinkError(err, rawDesc)
        val message = when (errKind) {
            AuthDeepLinkErrorKind.EXPIRED,
            AuthDeepLinkErrorKind.REUSED,
            AuthDeepLinkErrorKind.WRONG_ACCOUNT -> authDeepLinkErrorMessage(errKind, rawDesc)
            AuthDeepLinkErrorKind.INVALID -> rawDesc ?: authDeepLinkErrorMessage(errKind)
        }
        return AuthDeepLinkOutcome(
            kind = "error",
            errorCode = err,
            errorMessage = message,
            errorKind = errKind
        )
    }

    val type = params["type"]?.lowercase()?.takeIf { it.isNotBlank() }
    val accessToken = params["access_token"]?.takeIf { it.isNotBlank() }
    val refreshToken = params["refresh_token"]?.takeIf { it.isNotBlank() }
    val code = params["code"]?.takeIf { it.isNotBlank() }

    return when {
        type == "recovery" -> AuthDeepLinkOutcome(
            kind = "recovery",
            accessToken = accessToken,
            refreshToken = refreshToken,
            code = code,
            rawType = type
        )
        type == "signup" || type == "email_change" || type == "magiclink" ->
            AuthDeepLinkOutcome(
                kind = "signup",
                accessToken = accessToken,
                refreshToken = refreshToken,
                code = code,
                rawType = type
            )
        accessToken != null || code != null ->
            AuthDeepLinkOutcome(
                kind = "signup",
                accessToken = accessToken,
                refreshToken = refreshToken,
                code = code,
                rawType = type
            )
        else -> AuthDeepLinkOutcome(kind = "unknown")
    }
}

/**
 * Ensures a verified deep-link session cannot silently switch accounts or reset/verify
 * the wrong account when another user is signed in or a different email was requested.
 * Returns a user-facing error message if rejected, or null if allowed.
 */
fun validateAuthDeepLinkAccount(
    activeUserId: String?,
    expectedEmail: String?,
    linkUserId: String?,
    linkUserEmail: String?
): String? {
    val cleanLinkUid = linkUserId?.trim().orEmpty()
    if (cleanLinkUid.isEmpty()) {
        return "Could not verify this account link. Please request a new one."
    }
    val cleanActiveUid = activeUserId?.trim().orEmpty()
    if (cleanActiveUid.isNotEmpty() && cleanLinkUid != cleanActiveUid) {
        return "This link belongs to a different account. Sign out first to switch accounts."
    }
    val cleanExpectedEmail = expectedEmail?.trim()?.lowercase().orEmpty()
    val cleanLinkEmail = linkUserEmail?.trim()?.lowercase().orEmpty()
    if (cleanActiveUid.isEmpty() && cleanExpectedEmail.isNotEmpty() &&
        cleanLinkEmail.isNotEmpty() && cleanLinkEmail != cleanExpectedEmail
    ) {
        return "This link is for a different email address. Please open the link sent to your account."
    }
    return null
}

/**
 * Produces a stable in-memory deduplication key for a deep-link credential so
 * replayed or reused links are rejected clearly without re-importing tokens.
 */
fun authDeepLinkFingerprint(parsed: AuthDeepLinkOutcome): String? {
    val code = parsed.code?.trim().orEmpty()
    if (code.isNotEmpty()) return "code:$code"
    val accessToken = parsed.accessToken?.trim().orEmpty()
    if (accessToken.isNotEmpty()) return "token:$accessToken"
    return null
}

// ==================== PERSISTENT NOTIFICATIONS (#34, #70) ====================

/**
 * Resolves the target SwapTab for a persisted notification row using its type
 * and (when available) the participant direction of the linked swap request.
 */
fun resolveNotificationSwapTab(
    type: String,
    relatedId: String?,
    swaps: List<SwapEntry>
): SwapTab? {
    if (type != "swap" && type != "accept") return null
    val linked = relatedId?.takeIf { it.isNotBlank() }?.let { id ->
        swaps.firstOrNull { it.id == id }
    }
    return when {
        linked != null -> if (linked.isSentByMe) SwapTab.SEND else SwapTab.RECEIVED
        type == "accept" -> SwapTab.SEND
        else -> SwapTab.RECEIVED
    }
}

/**
 * Formats a persisted notification's `created_at` timestamp into `(timeLabel, isToday)`
 * in the viewer's local timezone.
 */
fun formatNotificationTimestamp(
    createdAtIso: String?,
    today: CalendarDate,
    toLocalDateTime: (Long) -> Pair<CalendarDate, Int>
): Pair<String, Boolean> {
    val epochMs = parseIsoInstantToEpochMillis(createdAtIso)
        ?: return (createdAtIso?.take(10)?.takeIf { it.isNotBlank() } ?: "Recent") to true
    val (localDate, minutesOfDay) = toLocalDateTime(epochMs)
    val isToday = localDate == today
    val label = if (isToday) {
        val hour = (minutesOfDay / 60).coerceIn(0, 23)
        val minute = (minutesOfDay % 60).coerceIn(0, 59)
        formatTime12(hour, minute)
    } else {
        "${localDate.dayOfMonth} ${localDate.shortMonthName}"
    }
    return label to isToday
}

/**
 * Maps a persisted backend notification row into a UI model without synthesizing client-side rows.
 */
fun mapBackendNotificationToUi(
    id: String,
    type: String,
    title: String,
    body: String,
    relatedId: String?,
    isRead: Boolean,
    createdAt: String?,
    today: CalendarDate,
    toLocalDateTime: (Long) -> Pair<CalendarDate, Int>,
    swaps: List<SwapEntry>
): UiNotification {
    val (timeLabel, isToday) = formatNotificationTimestamp(createdAt, today, toLocalDateTime)
    val isMsg = type == "message"
    return UiNotification(
        id = id,
        title = title,
        subtitle = body,
        timeLabel = timeLabel,
        isToday = isToday,
        unread = !isRead,
        kind = type,
        threadId = if (isMsg) relatedId else null,
        swapTab = resolveNotificationSwapTab(type, relatedId, swaps),
        relatedId = relatedId,
        createdAt = createdAt
    )
}

/**
 * Restores prior unread states after a failed mark-read or mark-all-read persistence call.
 */
fun rollbackNotificationReadState(
    current: List<UiNotification>,
    previousUnreadById: Map<String, Boolean>
): List<UiNotification> = current.map { item ->
    val prevUnread = previousUnreadById[item.id]
    if (prevUnread != null && item.unread != prevUnread) {
        item.copy(unread = prevUnread)
    } else {
        item
    }
}

/**
 * Resolves the unread badge count from the authoritative server notification count
 * when available, falling back to unread state of loaded server rows.
 */
fun resolveUnreadNotificationBadgeCount(
    serverUnreadCount: Int?,
    loadedNotifications: List<UiNotification>
): Int = (serverUnreadCount ?: loadedNotifications.count { it.unread }).coerceAtLeast(0)

/**
 * Returns true when a notification kind should render with the prominent dark unread badge.
 */
fun isProminentNotificationKind(kind: String): Boolean =
    kind == "swap" ||
        kind == "accept" ||
        kind == "message" ||
        kind == "class_reminder" ||
        kind == "wallet"

// ==================== SESSION RESET & PRIVACY POLICY (#35) ====================

const val DEFAULT_REMEMBER_ME_ENABLED = false
const val DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY = true
const val DEFAULT_NOTIFICATIONS_ENABLED = true
const val DEFAULT_PREFERRED_SWAP_MODE = "Both"
const val DEFAULT_LANGUAGE = "English"
const val DEFAULT_DRAFT_TOTAL_DAYS = 30
const val DEFAULT_DRAFT_GAP_DAYS = 1
const val DEFAULT_DRAFT_TIMING = "4:00 - 6:00 pm"

data class RememberedEmailOutcome(
    val rememberMeEnabled: Boolean,
    val rememberedEmail: String
)

/**
 * Retains the remembered email on logout/session end only when Remember me is enabled
 * and the active policy permits storing emails on device.
 */
fun resolveRememberedEmailOnLogout(
    rememberMeEnabled: Boolean,
    currentEmail: String,
    allowRememberedEmailPolicy: Boolean = DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY
): RememberedEmailOutcome {
    val allowed = rememberMeEnabled && allowRememberedEmailPolicy
    return RememberedEmailOutcome(
        rememberMeEnabled = allowed,
        rememberedEmail = if (allowed) currentEmail.trim() else ""
    )
}

/**
 * Returns the email to persist/prefill on device only when Remember me is enabled
 * and policy permits it.
 */
fun resolveRememberedEmailForSave(
    rememberMeEnabled: Boolean,
    email: String,
    allowRememberedEmailPolicy: Boolean = DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY
): String = if (rememberMeEnabled && allowRememberedEmailPolicy) email.trim() else ""

/**
 * Resets workshops to clean unjoined defaults so no previous user's joined/waitlisted
 * status, user-created entries, or stale seat counts leak across account switches.
 */
fun resetUserScopedWorkshops(
    currentWorkshops: List<WorkshopItem>,
    defaultWorkshops: List<WorkshopItem>
): List<WorkshopItem> {
    val source = if (defaultWorkshops.isNotEmpty()) defaultWorkshops else currentWorkshops
    return source.map { it.copy(joined = false, waitlisted = false) }
}

/**
 * Clears user-scoped membership flags while preserving public community catalog items.
 */
fun resetUserScopedCommunities(
    communities: List<CommunityGroup>
): List<CommunityGroup> = communities.map { group ->
    if (group.joined) group.copy(joined = false) else group
}

/**
 * Returns true if the given AppStorage key stores user-scoped session state or preferences
 * that must be cleared on logout/account switch.
 */
fun isUserScopedStorageKey(key: String): Boolean =
    key == "logged_in" ||
        key == "cached_uid" ||
        key == "cached_profile_json" ||
        key == "pending_signup_username" ||
        key == PENDING_AUTH_EMAIL_STORAGE_KEY ||
        key == "notifications_enabled" ||
        key == PUSH_TOKEN_STORAGE_KEY ||
        key == PUSH_TOKEN_USER_STORAGE_KEY ||
        key == "sb_row_seq" ||
        key.startsWith("cached_username_") ||
        key.startsWith("weekly_")

// ==================== PUSH TOKEN SYNC & ROTATION (#47) ====================

const val PUSH_TOKEN_STORAGE_KEY = "push_token_last_value"
const val PUSH_TOKEN_USER_STORAGE_KEY = "push_token_last_user_id"

data class PushTokenSyncPlan(
    val shouldUpsert: Boolean,
    val tokenToDeleteForRotation: String? = null
)

/**
 * Decides whether a push device token should be uploaded for the signed-in user and
 * whether a previously uploaded token for the same user should be deleted due to rotation (#47).
 */
fun resolvePushTokenSyncPlan(
    currentUserId: String?,
    newToken: String,
    platform: String,
    notificationsEnabled: Boolean,
    lastUploadedUserId: String?,
    lastUploadedToken: String?
): PushTokenSyncPlan {
    val uid = currentUserId?.trim().orEmpty()
    val cleanedToken = newToken.trim()
    val cleanedPlatform = platform.trim().lowercase()
    if (uid.isEmpty() || cleanedToken.isEmpty() || cleanedPlatform.isEmpty() || !notificationsEnabled) {
        return PushTokenSyncPlan(shouldUpsert = false, tokenToDeleteForRotation = null)
    }
    val prevUid = lastUploadedUserId?.trim().orEmpty()
    val prevToken = lastUploadedToken?.trim().orEmpty()
    if (prevUid == uid && prevToken == cleanedToken) {
        return PushTokenSyncPlan(shouldUpsert = false, tokenToDeleteForRotation = null)
    }
    val rotatedOldToken = if (prevUid == uid && prevToken.isNotEmpty() && prevToken != cleanedToken) {
        prevToken
    } else {
        null
    }
    return PushTokenSyncPlan(
        shouldUpsert = true,
        tokenToDeleteForRotation = rotatedOldToken
    )
}

// ==================== PUSH PAYLOAD ROUTING & CLASS REMINDERS (#47, #71) ====================

const val CLASS_REMINDER_LEAD_TIME_MINUTES = 60
const val CLASS_REMINDER_LEAD_TIME_MS = CLASS_REMINDER_LEAD_TIME_MINUTES * 60_000L

sealed class PushNotificationTarget {
    data class ChatThread(val threadId: String) : PushNotificationTarget()
    data class Swap(val swapTab: String) : PushNotificationTarget()
    data object Timetable : PushNotificationTarget()
}

/**
 * Resolves the destination screen from an FCM/APNs data payload or notification Intent extras.
 * Supports explicit keys (`thread_id`, `swap_tab`, `open_timetable`, `route`, `screen`) and
 * server notification metadata (`type`/`kind` + `related_id`).
 */
fun parsePushNotificationTarget(data: Map<String, String?>): PushNotificationTarget? {
    fun lookup(vararg keys: String): String? {
        for (key in keys) {
            val value = data[key]?.trim()
            if (!value.isNullOrEmpty()) return value
        }
        return null
    }

    lookup("thread_id", "threadId")?.let { return PushNotificationTarget.ChatThread(it) }
    lookup("swap_tab", "swapTab")?.let { return PushNotificationTarget.Swap(it.uppercase()) }

    val openTimetableFlag = lookup("open_timetable", "openTimetable")?.lowercase()
    if (openTimetableFlag == "true" || openTimetableFlag == "1") {
        return PushNotificationTarget.Timetable
    }

    when (lookup("route", "screen")?.lowercase()) {
        "timetable", "time_table", "schedule", "scheduled_classes", "class", "class_reminder" ->
            return PushNotificationTarget.Timetable
        "swap", "swaps" ->
            return PushNotificationTarget.Swap("RECEIVED")
        "chat", "messages" ->
            lookup("related_id", "relatedId")?.let { return PushNotificationTarget.ChatThread(it) }
    }

    when (lookup("type", "kind")?.lowercase()) {
        "message", "chat" ->
            lookup("related_id", "relatedId")?.let { return PushNotificationTarget.ChatThread(it) }
        "swap" ->
            return PushNotificationTarget.Swap("RECEIVED")
        "accept", "swap_accepted", "swap_declined", "swap_counter_proposed" ->
            return PushNotificationTarget.Swap("SEND")
        "class_reminder", "clock", "class", "schedule", "class_scheduled", "class_rescheduled" ->
            return PushNotificationTarget.Timetable
    }

    if (lookup("reminder_id", "reminderId", "class_id", "classId") != null) {
        return PushNotificationTarget.Timetable
    }
    return null
}

data class LocalClassReminderPlan(
    val id: String,
    val title: String,
    val body: String,
    val triggerAtEpochMs: Long
)

/**
 * Computes the local alarm trigger time and copy for an upcoming scheduled class.
 * Returns null for completed/cancelled/no-show classes, invalid dates/times, or reminders
 * whose lead-time trigger has already passed.
 */
fun computeClassReminderPlan(
    cls: ScheduledClass,
    nowEpochMs: Long,
    leadTimeMs: Long = CLASS_REMINDER_LEAD_TIME_MS,
    toEpochMillis: (CalendarDate, Int, Int) -> Long
): LocalClassReminderPlan? {
    if (!isActiveScheduledClass(cls)) return null
    val date = resolveScheduledClassDate(cls) ?: return null
    val startMinutes = parseStartTimeMinutes(cls.timingLabel)
    if (startMinutes !in 0 until (24 * 60)) return null
    val classStartMs = toEpochMillis(date, startMinutes / 60, startMinutes % 60)
    val triggerMs = classStartMs - leadTimeMs.coerceAtLeast(0L)
    if (triggerMs <= nowEpochMs) return null

    val leadMinutes = (leadTimeMs / 60_000L).coerceAtLeast(0L)
    val leadLabel = when {
        leadMinutes == 60L -> "in 1 hour"
        leadMinutes > 60L && leadMinutes % 60L == 0L -> "in ${leadMinutes / 60L} hours"
        leadMinutes > 0L -> "in $leadMinutes min"
        else -> "soon"
    }
    val topicLabel = cls.topic.trim().ifBlank { "SkillCircle class" }
    val partner = cls.partnerName.trim()
    val body = buildString {
        append("Starts ")
        append(leadLabel)
        if (partner.isNotEmpty() && !partner.equals("SkillCircle Session", ignoreCase = true)) {
            append(" with ")
            append(partner)
        }
        val timing = cls.timingLabel.trim()
        if (timing.isNotEmpty()) {
            append(" · ")
            append(timing)
        }
    }
    return LocalClassReminderPlan(
        id = cls.id,
        title = "Upcoming class: $topicLabel",
        body = body,
        triggerAtEpochMs = triggerMs
    )
}

fun computeClassReminderPlans(
    classes: List<ScheduledClass>,
    nowEpochMs: Long,
    leadTimeMs: Long = CLASS_REMINDER_LEAD_TIME_MS,
    toEpochMillis: (CalendarDate, Int, Int) -> Long
): List<LocalClassReminderPlan> = classes
    .distinctBy { it.id }
    .mapNotNull { cls ->
        computeClassReminderPlan(
            cls = cls,
            nowEpochMs = nowEpochMs,
            leadTimeMs = leadTimeMs,
            toEpochMillis = toEpochMillis
        )
    }
    .sortedBy { it.triggerAtEpochMs }

// ==================== EXTERNAL LEGAL LINKS & ACCOUNT DELETION (#55) ====================

private val JSON_ERROR_FIELD_REGEX = Regex("\"error\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")

/**
 * Returns true only for well-formed http/https URLs without whitespace or control characters.
 * Used before opening external privacy policy / terms links on iOS.
 */
fun isAllowedExternalWebUrl(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.isEmpty()) return false
    if (clean.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return false
    return URL_REGEX.matches(clean)
}

/**
 * Produces a user-facing error message when the delete-account Edge Function fails.
 * Never claims success when the server-side auth user deletion did not complete.
 */
fun resolveAccountDeletionErrorMessage(httpStatus: Int, responseBody: String): String {
    if (httpStatus == 404) {
        return "Account deletion service is unavailable right now. Please contact support@skillcircle.app."
    }
    if (httpStatus == 401) {
        return "Session expired. Please sign in again to delete your account."
    }
    val rawError = JSON_ERROR_FIELD_REGEX.find(responseBody)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("\\\"", "\"")
        ?.replace("\\\\", "\\")
        ?.trim()
        .orEmpty()
    return rawError.ifEmpty { "Could not delete your account right now. Please try again." }
}

// ==================== REPORTS, BLOCKING & MODERATION QUEUE (#61) ====================

const val REPORT_STATUS_OPEN = "open"
const val REPORT_STATUS_REVIEWED = "reviewed"
const val REPORT_STATUS_DISMISSED = "dismissed"

val REPORT_REASONS: List<String> = listOf(
    "Spam or scam",
    "Harassment",
    "No-show",
    "Inappropriate content",
    "Other"
)

fun normalizeReportStatus(raw: String): String = when (raw.trim().lowercase()) {
    REPORT_STATUS_REVIEWED -> REPORT_STATUS_REVIEWED
    REPORT_STATUS_DISMISSED -> REPORT_STATUS_DISMISSED
    else -> REPORT_STATUS_OPEN
}

fun isReportOpen(status: String): Boolean =
    normalizeReportStatus(status) == REPORT_STATUS_OPEN

fun validateReportSubmission(reason: String, details: String): String? {
    val cleanReason = reason.trim()
    val cleanDetails = details.trim()
    if (cleanReason.length < 3) {
        return "Please select or enter a reason for reporting."
    }
    validateTextLength(cleanReason, "Reason", MAX_REPORT_REASON_LENGTH, required = true)?.let {
        return it
    }
    if (cleanReason.equals("Other", ignoreCase = true) && cleanDetails.length < 3) {
        return "Please briefly describe the issue in details."
    }
    validateTextLength(cleanDetails, "Details", MAX_REPORT_DETAILS_LENGTH, required = false)?.let {
        return it
    }
    return null
}

fun filterAdminReportsByStatus(
    reports: List<AdminReportItem>,
    statusFilter: String
): List<AdminReportItem> = when (statusFilter.trim().lowercase()) {
    "all" -> reports
    REPORT_STATUS_OPEN -> reports.filter { isReportOpen(it.status) && !it.resolved }
    REPORT_STATUS_REVIEWED -> reports.filter { normalizeReportStatus(it.status) == REPORT_STATUS_REVIEWED }
    REPORT_STATUS_DISMISSED -> reports.filter { normalizeReportStatus(it.status) == REPORT_STATUS_DISMISSED }
    else -> reports
}

fun isPartnerBlocked(partnerId: String?, blockedUserIds: Set<String>): Boolean =
    !partnerId.isNullOrBlank() && partnerId in blockedUserIds

fun filterBlockedSwaps(
    swaps: List<SwapEntry>,
    blockedUserIds: Set<String>,
    currentUserId: String? = null
): List<SwapEntry> {
    if (blockedUserIds.isEmpty()) return swaps
    return swaps.filterNot { entry ->
        val partnerId = if (!currentUserId.isNullOrBlank() && !entry.senderId.isNullOrBlank()) {
            resolveSwapPartnerId(
                currentUserId = currentUserId,
                swapUserId = entry.senderId,
                swapRecipientId = entry.recipientId,
                swapMentorId = entry.mentorId
            )
        } else {
            entry.mentorId
        }
        isPartnerBlocked(partnerId, blockedUserIds) ||
            isPartnerBlocked(entry.mentorId, blockedUserIds)
    }
}

fun filterBlockedThreads(
    threads: List<ChatThread>,
    blockedUserIds: Set<String>,
    currentUserId: String? = null
): List<ChatThread> {
    if (blockedUserIds.isEmpty()) return threads
    return threads.filterNot { thread ->
        val partnerId = if (!currentUserId.isNullOrBlank() && !thread.creatorId.isNullOrBlank()) {
            resolveThreadPartnerId(
                currentUserId = currentUserId,
                threadUserId = thread.creatorId,
                threadPeerId = thread.peerId,
                threadMentorId = thread.mentorId
            )
        } else {
            thread.mentorId ?: thread.peerId
        }
        isPartnerBlocked(partnerId, blockedUserIds) ||
            isPartnerBlocked(thread.mentorId, blockedUserIds)
    }
}

fun formatBlockedUserDisplayName(
    userId: String,
    firstName: String,
    lastName: String,
    username: String,
    fallbackName: String = ""
): String {
    val fullName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")
    if (fullName.isNotEmpty()) return fullName
    val cleanFallback = fallbackName.trim()
    if (cleanFallback.isNotEmpty()) return cleanFallback
    val handle = normalizeUsername(username)
    if (handle.isNotEmpty()) return "@$handle"
    return "Blocked member (${userId.take(8)})"
}

// ==================== COURSES, ARTICLES & PROGRESS (#67) ====================

data class CourseProgressSummary(
    val enrolled: Boolean,
    val completedIndices: Set<Int>,
    val completedCount: Int,
    val totalCount: Int,
    val fraction: Float,
    val percent: Int,
    val isCompleted: Boolean,
    val statusLabel: String
)

fun normalizeCompletedLessonIndices(
    indices: Collection<Int>,
    totalLessons: Int
): List<Int> {
    if (totalLessons <= 0) return emptyList()
    return indices.filter { it in 0 until totalLessons }.distinct().sorted()
}

fun computeCourseProgress(
    totalLessons: Int,
    completedLessons: Set<Int>,
    enrolled: Boolean
): CourseProgressSummary {
    val safeTotal = totalLessons.coerceAtLeast(0)
    val validCompleted = normalizeCompletedLessonIndices(completedLessons, safeTotal).toSet()
    val completedCount = validCompleted.size
    val fraction = if (safeTotal > 0) (completedCount.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = if (safeTotal > 0) ((completedCount * 100) / safeTotal).coerceIn(0, 100) else 0
    val isCompleted = safeTotal > 0 && completedCount >= safeTotal
    val statusLabel = when {
        !enrolled && completedCount == 0 -> "Not enrolled"
        isCompleted -> "Completed ($completedCount/$safeTotal)"
        completedCount > 0 -> "$completedCount / $safeTotal lessons done ($percent%)"
        enrolled -> "Enrolled · 0 / $safeTotal lessons done"
        else -> "Not enrolled"
    }
    return CourseProgressSummary(
        enrolled = enrolled,
        completedIndices = validCompleted,
        completedCount = completedCount,
        totalCount = safeTotal,
        fraction = fraction,
        percent = percent,
        isCompleted = isCompleted,
        statusLabel = statusLabel
    )
}

fun formatEnrollmentCountLabel(enrolledCount: Int): String = when {
    enrolledCount <= 0 -> "Self-paced"
    enrolledCount == 1 -> "1 enrolled"
    else -> "$enrolledCount enrolled"
}

fun parseLessonsText(raw: String): List<String> = raw
    .lineSequence()
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .toList()

fun slugifyContentId(rawTitle: String, prefix: String): String {
    val slug = rawTitle.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(40)
    return if (slug.length >= 2) slug else "${prefix.trim('_')}_item"
}

fun validateCourseDraft(
    title: String,
    instructor: String,
    category: String,
    durationLabel: String,
    summary: String,
    lessons: List<String>
): String? {
    if (title.trim().length < 2) return "Course title must be at least 2 characters."
    if (instructor.trim().isEmpty()) return "Instructor name is required."
    if (category.trim().isEmpty()) return "Category is required."
    if (durationLabel.trim().isEmpty()) return "Duration label is required (e.g. 2 h 30m)."
    if (summary.trim().length < 10) return "Summary must be at least 10 characters."
    if (lessons.isEmpty()) return "Add at least one lesson (one per line)."
    return null
}

fun validateArticleDraft(
    title: String,
    excerpt: String,
    fullBody: String
): String? {
    if (title.trim().length < 2) return "Article title must be at least 2 characters."
    if (excerpt.trim().length < 10) return "Short excerpt must be at least 10 characters."
    if (fullBody.trim().length < 20) return "Article body must be at least 20 characters."
    return null
}

fun <A> resolveOfflineArticlesFallback(
    cachedArticles: List<A>,
    seedArticles: List<A>
): Pair<List<A>, CatalogSource> = when {
    cachedArticles.isNotEmpty() -> cachedArticles to CatalogSource.CACHED
    seedArticles.isNotEmpty() -> seedArticles to CatalogSource.SEED_FALLBACK
    else -> emptyList<A>() to CatalogSource.EMPTY
}
