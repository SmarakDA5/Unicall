package com.smarak.unicall.feature.contacts

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.provider.ContactsContract
import com.smarak.core.common.ContactRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ContactsRepository {
    suspend fun loadContacts(context: Context): List<ContactRecord> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val result = linkedMapOf<Long, MutableList<String>>()
        val names = mutableMapOf<Long, Pair<String, String>>() // id -> (lookupKey, displayName)
        val starredMap = mutableMapOf<Long, Boolean>()
        val photoMap = mutableMapOf<Long, String?>()

        runCatching {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.STARRED,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ),
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val keyIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val starIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)
                val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val num = cursor.getString(numIdx).orEmpty().trim()
                    if (num.isNotBlank()) {
                        val list = result.getOrPut(id) { mutableListOf() }
                        if (num !in list) list.add(num)
                    }
                    names.putIfAbsent(id, cursor.getString(keyIdx).orEmpty() to cursor.getString(nameIdx).orEmpty())
                    starredMap[id] = cursor.getInt(starIdx) == 1
                    photoMap[id] = cursor.getString(photoIdx)
                }
            }
        }

        result.map { (id, nums) ->
            val (key, display) = names[id] ?: ("" to "Unknown")
            ContactRecord(
                id = id,
                lookupKey = key,
                displayName = display.ifBlank { nums.firstOrNull().orEmpty() },
                phoneNumbers = nums,
                photoUri = photoMap[id],
                starred = starredMap[id] == true,
            )
        }
    }

    suspend fun createContact(context: Context, name: String, phone: String, email: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val ops = arrayListOf<ContentProviderOperation>()
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                        .build(),
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                        .build(),
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.trim())
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        .build(),
                )
                if (email.isNotBlank()) {
                    ops.add(
                        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email.trim())
                            .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                            .build(),
                    )
                }
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                true
            }.getOrDefault(false)
        }

    suspend fun toggleStarred(context: Context, contactId: Long, starred: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
                context.contentResolver.update(
                    ContactsContract.Contacts.CONTENT_URI,
                    values,
                    "${ContactsContract.Contacts._ID} = ?",
                    arrayOf(contactId.toString()),
                ) > 0
            }.getOrDefault(false)
        }

    suspend fun deleteContact(context: Context, lookupKey: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = ContactsContract.Contacts.getLookupUri(0, lookupKey) ?: return@withContext false
                context.contentResolver.delete(uri, null, null) > 0
            }.getOrDefault(false)
        }
}
