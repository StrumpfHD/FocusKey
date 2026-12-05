package com.focuskey.app.security

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import java.security.MessageDigest

class NfcManager(private val context: Context) {

    private val nfcAdapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(context)

    fun isNfcAvailable(): Boolean = nfcAdapter != null
    fun isNfcEnabled(): Boolean = nfcAdapter?.isEnabled == true

    //used to enable the NFC reader
    fun enableReaderMode(
        activity: Activity,
        onTagScanned: (tagIdHex: String) -> Unit
    ) {
        val adapter = nfcAdapter ?: return

        val options = Bundle().apply {
            putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
        }

        val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

        adapter.enableReaderMode(
            activity,
            { tag: Tag ->
                val tagIdHex = tag.id.joinToString("") { "%02X".format(it) }
                if (tagIdHex.isNotEmpty()) {
                    activity.runOnUiThread {
                        onTagScanned(tagIdHex)
                    }
                }
            },
            flags,
            options
        )
    }
    //used to disable the NFC reader
    fun disableReaderMode(activity: Activity) {
        nfcAdapter?.disableReaderMode(activity)
    }

    //getting the hash of the tag id.
    fun hashTagId(rawTagId: String, salt: String = DEFAULT_SALT): String {
        val normalized = rawTagId.trim().uppercase()
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$normalized".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val DEFAULT_SALT = "focuskey_nfc_salt_v1"
    }
}
