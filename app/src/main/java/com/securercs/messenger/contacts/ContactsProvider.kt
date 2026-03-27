package com.securercs.messenger.contacts

import android.content.Context
import android.provider.ContactsContract

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneNumbers: List<String>,
    val emails: List<String>,
)

class ContactsProvider(private val context: Context) {
    fun getContacts(): List<DeviceContact> {
        val contacts = mutableListOf<DeviceContact>()
        val contentResolver = context.contentResolver

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.HAS_PHONE_NUMBER,
        )

        val cursor = contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.Contacts.DISPLAY_NAME,
        )

        cursor?.use {
            while (it.moveToNext()) {
                val id = it.getString(it.getColumnIndex(ContactsContract.Contacts._ID))
                val name = it.getString(it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME))
                val hasPhone = it.getInt(it.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER))

                val phones = mutableListOf<String>()
                val emails = mutableListOf<String>()

                if (hasPhone > 0) {
                    val phoneCursor = contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                        arrayOf(id),
                        null,
                    )

                    phoneCursor?.use { pc ->
                        while (pc.moveToNext()) {
                            val phone = pc.getString(
                                pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            )
                            phones.add(phone)
                        }
                    }
                }

                val emailCursor = contentResolver.query(
                    ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                    "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                    arrayOf(id),
                    null,
                )

                emailCursor?.use { ec ->
                    while (ec.moveToNext()) {
                        val email = ec.getString(
                            ec.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                        )
                        emails.add(email)
                    }
                }

                contacts.add(
                    DeviceContact(
                        id = id,
                        name = name ?: "Unknown",
                        phoneNumbers = phones,
                        emails = emails,
                    )
                )
            }
        }

        return contacts
    }
}
