package com.sipcore.mobile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat

/**
 * Phonebook names are presentation data. Keep the original SIP/PSTN number
 * for dialing and saved call logs, and resolve the name when displaying it.
 */
object PhonebookNameResolver {

    fun dialableNumber(raw: String): String {
        val value = raw.trim()
        val openIndex = value.lastIndexOf('(')
        val isDisplayLabel = value.endsWith(')') &&
                openIndex > 0 &&
                value.substring(0, openIndex).any(Char::isLetter)

        val wrappedNumber = if (isDisplayLabel) {
            value.substring(openIndex + 1, value.length - 1).trim()
        } else {
            value
        }

        val withoutScheme = when {
            wrappedNumber.startsWith("sip:", ignoreCase = true) ->
                wrappedNumber.substring(4)
            wrappedNumber.startsWith("tel:", ignoreCase = true) ->
                wrappedNumber.substring(4)
            else -> wrappedNumber
        }

        return withoutScheme.substringBefore('@').substringBefore(';').trim()
    }

    /**
     * Nigeria: 08136010820, 8136010820, 2348136010820, +2348136010820
     * and 002348136010820 are the same phone number.
     * SIP extensions and other international numbers retain exact digit keys.
     */
    fun numberKey(raw: String): String {
        val digits = dialableNumber(raw).filter(Char::isDigit)
        return when {
            digits.length == 15 && digits.startsWith("00234") ->
                "0" + digits.drop(5)
            digits.length == 13 && digits.startsWith("234") ->
                "0" + digits.drop(3)
            digits.length == 10 && digits[0] in '7'..'9' ->
                "0$digits"
            else -> digits
        }
    }

    fun findName(number: String, contacts: List<PhoneContactUi>): String? {
        val key = numberKey(number)
        if (key.isEmpty()) return null

        return contacts.firstNotNullOfOrNull { contact ->
            val matches = numberKey(contact.normalizedNumber) == key ||
                    numberKey(contact.phoneNumber) == key

            if (!matches) return@firstNotNullOfOrNull null

            contact.displayName.trim().takeIf { name ->
                name.isNotBlank() && numberKey(name) != key
            }
        }
    }

    fun formatName(name: String, number: String): String {
        val cleanName = name.trim()
        val cleanNumber = dialableNumber(number)
        return when {
            cleanName.isBlank() -> cleanNumber
            cleanNumber.isBlank() -> cleanName
            cleanName == cleanNumber -> cleanNumber
            else -> "$cleanName ($cleanNumber)"
        }
    }

    /**
     * Used when a standalone incoming-call Activity is opened while the main
     * Activity's in-memory phonebook has not yet been populated. Invoke on IO.
     */
    fun findNameOnDevice(context: Context, number: String): String? {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) return null

        val key = numberKey(number)
        if (key.isEmpty()) return null

        val projection = arrayOf(
            Phone.DISPLAY_NAME,
            Phone.NUMBER,
            Phone.NORMALIZED_NUMBER
        )

        return try {
            context.contentResolver.query(
                Phone.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(Phone.NUMBER)
                val normalizedIndex = cursor.getColumnIndex(Phone.NORMALIZED_NUMBER)

                while (cursor.moveToNext()) {
                    val storedNumber = if (numberIndex >= 0) {
                        cursor.getString(numberIndex).orEmpty()
                    } else ""
                    val normalizedNumber = if (normalizedIndex >= 0) {
                        cursor.getString(normalizedIndex).orEmpty()
                    } else ""

                    if (numberKey(storedNumber) != key &&
                        numberKey(normalizedNumber) != key
                    ) continue

                    val name = if (nameIndex >= 0) {
                        cursor.getString(nameIndex).orEmpty().trim()
                    } else ""

                    if (name.isNotBlank() && numberKey(name) != key) {
                        return@use name
                    }
                }
                null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
