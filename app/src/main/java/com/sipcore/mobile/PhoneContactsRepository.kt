package com.sipcore.mobile

import android.content.Context
import android.provider.ContactsContract

object PhoneContactsRepository {

    fun loadContacts(
        context: Context
    ): List<PhoneContactUi> {

        val contacts =
            mutableListOf<PhoneContactUi>()

        val projection =
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
            )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME +
                    " COLLATE NOCASE ASC"
        )?.use { cursor ->

            val idIndex =
                cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID
                )

            val nameIndex =
                cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                )

            val numberIndex =
                cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )

            val normalizedIndex =
                cursor.getColumnIndex(
                    ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
                )

            while (cursor.moveToNext()) {

                val id =
                    cursor.getString(idIndex)
                        ?: continue

                val name =
                    cursor.getString(nameIndex)
                        ?.trim()
                        .orEmpty()

                val number =
                    cursor.getString(numberIndex)
                        ?.trim()
                        .orEmpty()

                val normalized =
                    if (normalizedIndex >= 0) {
                        cursor.getString(normalizedIndex)
                            ?.trim()
                            .orEmpty()
                    } else {
                        ""
                    }

                if (number.isBlank()) {
                    continue
                }

                contacts.add(
                    PhoneContactUi(
                        id = id,
                        displayName =
                            name.ifBlank {
                                number
                            },
                        phoneNumber =
                            number,
                        normalizedNumber =
                            normalized
                    )
                )
            }
        }

        return contacts
            .distinctBy {
                normalizePhoneNumber(
                    it.normalizedNumber
                        .ifBlank {
                            it.phoneNumber
                        }
                )
            }
    }

    fun normalizePhoneNumber(
        number: String
    ): String {

        return number
            .trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
    }
}