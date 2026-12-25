package com.vetro.os.drop

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * Real NFC Forum Type 4 Tag emulation via Android HCE.
 * When VetroDrop has an active URL, holding the top of the phone to an
 * unlocked iPhone (XS or newer) triggers iOS Background NFC Tag Reading
 * and pops up a native "Open in Safari" banner automatically.
 */
class VetroNfcTagService : HostApduService() {
    private var selectedFile: Int = 0 // 0=none, 1=CC(E103), 2=NDEF(E104)

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        val apdu = commandApdu ?: return SW_FAILED
        if (apdu.size < 4) return SW_FAILED

        val cla = apdu[0].toInt() and 0xFF
        val ins = apdu[1].toInt() and 0xFF
        val p1 = apdu[2].toInt() and 0xFF
        val p2 = apdu[3].toInt() and 0xFF

        // SELECT command
        if (cla == 0x00 && ins == 0xA4) {
            if (p1 == 0x04 && p2 == 0x00 && apdu.size >= 12) {
                val lc = apdu[4].toInt() and 0xFF
                if (apdu.size >= 5 + lc) {
                    val aid = apdu.copyOfRange(5, 5 + lc)
                    if (aid.contentEquals(NDEF_AID)) {
                        selectedFile = 0
                        return SW_OK
                    }
                }
                return SW_NOT_FOUND
            }
            if (p1 == 0x00 && (p2 == 0x0C || p2 == 0x00) && apdu.size >= 7) {
                val f1 = apdu[5].toInt() and 0xFF
                val f2 = apdu[6].toInt() and 0xFF
                return when {
                    f1 == 0xE1 && f2 == 0x03 -> {
                        selectedFile = 1
                        SW_OK
                    }
                    f1 == 0xE1 && f2 == 0x04 -> {
                        selectedFile = 2
                        SW_OK
                    }
                    else -> SW_NOT_FOUND
                }
            }
            return SW_NOT_FOUND
        }

        // READ BINARY
        if (cla == 0x00 && ins == 0xB0) {
            val offset = (p1 shl 8) or p2
            val le = if (apdu.size >= 5) {
                val raw = apdu[4].toInt() and 0xFF
                if (raw == 0) 256 else raw
            } else 0

            val data = when (selectedFile) {
                1 -> CC_FILE
                2 -> {
                    val url = VetroDropState.activeUrl.value
                    if (url.isNullOrBlank()) EMPTY_NDEF_FILE else buildNdefUriFile(url)
                }
                else -> return SW_NOT_FOUND
            }

            if (offset >= data.size) return SW_FAILED
            val end = minOf(data.size, offset + if (le > 0) le else data.size - offset)
            return data.copyOfRange(offset, end) + SW_OK
        }

        return SW_OK
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = 0
    }

    companion object {
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00.toByte())
        private val SW_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        private val SW_FAILED = byteArrayOf(0x6F.toByte(), 0x00.toByte())

        // NFC Forum NDEF Tag Application AID: D2760000850101
        private val NDEF_AID = byteArrayOf(
            0xD2.toByte(), 0x76.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x85.toByte(), 0x01.toByte(), 0x01.toByte()
        )

        // Capability Container (15 bytes)
        private val CC_FILE = byteArrayOf(
            0x00, 0x0F,       // CCLEN = 15
            0x20,             // Mapping Version 2.0
            0x00, 0xFF.toByte(), // MLe max read
            0x00, 0xFF.toByte(), // MLc max write
            0x04, 0x06,       // NDEF File Control TLV (T=04, L=06)
            0xE1.toByte(), 0x04, // File ID E104
            0x04, 0x00,       // Max NDEF size 1024 bytes
            0x00,             // Read access: free
            0xFF.toByte()     // Write access: read-only
        )

        private val EMPTY_NDEF_FILE = byteArrayOf(0x00, 0x00)

        private fun buildNdefUriFile(url: String): ByteArray {
            val (prefixCode, remainder) = when {
                url.startsWith("http://") -> 0x03.toByte() to url.removePrefix("http://")
                url.startsWith("https://") -> 0x04.toByte() to url.removePrefix("https://")
                else -> 0x00.toByte() to url
            }
            val uriBytes = remainder.toByteArray(Charsets.UTF_8)
            val payload = byteArrayOf(prefixCode) + uriBytes
            val ndefRecord = byteArrayOf(
                0xD1.toByte(),         // MB=1, ME=1, CF=0, SR=1, IL=0, TNF=001 (Well-known)
                0x01.toByte(),         // Type length = 1
                payload.size.toByte(), // Payload length
                0x55.toByte()          // 'U' (URI)
            ) + payload
            val nlen = ndefRecord.size
            return byteArrayOf(((nlen shr 8) and 0xFF).toByte(), (nlen and 0xFF).toByte()) + ndefRecord
        }
    }
}
