package com.securercs.messenger.contacts

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneNumbers: List<String>,
    val emails: List<String>,
)

class ContactsProvider(private val context: Context) {
    suspend fun getContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        return@withContext try {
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

            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIndex = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                val hasPhoneIndex = c.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                if (idIndex < 0 || nameIndex < 0 || hasPhoneIndex < 0) {
                    Log.e("ContactsProvider", "Required columns not found in cursor")
                    return@withContext emptyList()
                }

                while (c.moveToNext()) {
                    try {
                        val id = c.getString(idIndex)
                        val name = c.getString(nameIndex)
                        val hasPhone = c.getInt(hasPhoneIndex)

                        val phones = mutableListOf<String>()
                        val emails = mutableListOf<String>()

                        if (hasPhone > 0) {
                            try {
                                val phoneCursor = contentResolver.query(
                                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                    arrayOf(id),
                                    null,
                                )

                                phoneCursor?.use { pc ->
                                    val phoneIndex = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                    if (phoneIndex >= 0) {
                                        while (pc.moveToNext()) {
                                            val phone = pc.getString(phoneIndex)
                                            if (phone != null && phone.isNotEmpty()) {
                                                phones.add(phone)
                                            }
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                Log.w("ContactsProvider", "Error reading phone numbers for $id: ${e.message}")
                            }
                        }

                        try {
                            val emailCursor = contentResolver.query(
                                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                                arrayOf(id),
                                null,
                            )

                            emailCursor?.use { ec ->
                                val emailIndex = ec.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                                if (emailIndex >= 0) {
                                    while (ec.moveToNext()) {
                                        val email = ec.getString(emailIndex)
                                        if (email != null && email.isNotEmpty()) {
                                            emails.add(email)
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.w("ContactsProvider", "Error reading emails for $id: ${e.message}")
                        }

                        if (phones.isNotEmpty() || emails.isNotEmpty()) {
                            contacts.add(
                                DeviceContact(
                                    id = id,
                                    name = name ?: "Unknown",
                                    phoneNumbers = phones,
                                    emails = emails,
                                )
                            )
                        }
                    } catch (e: Exception) {
                        Log.w("ContactsProvider", "Error processing contact: ${e.message}")
                    }
                }
            }

            Log.d("ContactsProvider", "Loaded ${contacts.size} contacts")
            contacts
        } catch (e: Exception) {
            Log.e("ContactsProvider", "Error reading contacts: ${e.message}", e)
            emptyList()
        }
    }
}
