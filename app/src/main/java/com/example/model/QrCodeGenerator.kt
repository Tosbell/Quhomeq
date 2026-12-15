package com.example.model

/**
 * Lightweight, zero-dependency QR Code Version 1–6 (Byte mode, ECC Level L) matrix encoder
 * for offline Contact vCard/MECARD QR sharing without adding heavy barcode libraries.
 */
object QrCodeGenerator {

    fun buildContactMeCard(name: String, phone: String, email: String = "", note: String = ""): String {
        val safeName = name.replace(";", " ").replace(":", " ").trim()
        val safePhone = phone.replace(";", "").trim()
        return buildString {
            append("MECARD:N:").append(safeName).append(';')
            if (safePhone.isNotBlank()) append("TEL:").append(safePhone).append(';')
            if (email.isNotBlank()) append("EMAIL:").append(email.trim()).append(';')
            if (note.isNotBlank()) append("NOTE:").append(note.take(40).replace(";", " ")).append(';')
            append(';')
        }
    }

    fun buildVCardText(name: String, phone: String, email: String = "", note: String = ""): String = buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:$name")
        if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:$phone")
        if (email.isNotBlank()) appendLine("EMAIL:$email")
        if (note.isNotBlank()) appendLine("NOTE:$note")
        append("END:VCARD")
    }

    /**
     * Generates a scannable QR code boolean matrix (true = dark module) for strings up to 130 UTF-8 bytes.
     */
    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        // Byte-mode Level L capacities for Versions 1..6:
        // V1: 17, V2: 32, V3: 53, V4: 78, V5: 106, V6: 134
        val version = when {
            bytes.size <= 17 -> 1
            bytes.size <= 32 -> 2
            bytes.size <= 53 -> 3
            bytes.size <= 78 -> 4
            bytes.size <= 106 -> 5
            else -> 6
        }
        val payload = if (bytes.size > 134) bytes.copyOf(134) else bytes
        return encodeVersionL(payload, version)
    }

    private data class VersionSpec(
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val blocks: Int,
        val alignmentCenters: IntArray
    )

    private val specs = mapOf(
        1 to VersionSpec(26, 7, 1, intArrayOf()),
        2 to VersionSpec(44, 10, 1, intArrayOf(6, 18)),
        3 to VersionSpec(70, 15, 1, intArrayOf(6, 22)),
        4 to VersionSpec(100, 20, 1, intArrayOf(6, 26)),
        5 to VersionSpec(134, 26, 1, intArrayOf(6, 30)),
        6 to VersionSpec(172, 18, 2, intArrayOf(6, 34))
    )

    private fun encodeVersionL(data: ByteArray, version: Int): Array<BooleanArray> {
        val spec = specs[version]!!
        val dataCodewordsCount = spec.totalCodewords - spec.ecCodewordsPerBlock * spec.blocks
        val bits = ArrayList<Int>(dataCodewordsCount * 8)

        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value ushr i) and 1)
        }

        // Byte mode indicator (0100) + 8-bit char count
        appendBits(0b0100, 4)
        appendBits(data.size, 8)
        for (b in data) appendBits(b.toInt() and 0xFF, 8)

        val maxBits = dataCodewordsCount * 8
        val terminator = minOf(4, maxBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < maxBits) {
            appendBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataBytes = IntArray(dataCodewordsCount) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v
        }

        // Split into blocks & compute Reed-Solomon ECC
        val blockSize = dataCodewordsCount / spec.blocks
        val dataBlocks = Array(spec.blocks) { b ->
            dataBytes.copyOfRange(b * blockSize, (b + 1) * blockSize)
        }
        val ecBlocks = Array(spec.blocks) { b ->
            reedSolomonRemainder(dataBlocks[b], spec.ecCodewordsPerBlock)
        }

        val interleaved = ArrayList<Int>(spec.totalCodewords)
        for (i in 0 until blockSize) {
            for (b in 0 until spec.blocks) interleaved.add(dataBlocks[b][i])
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.blocks) interleaved.add(ecBlocks[b][i])
        }

        val size = version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(cr: Int, cc: Int) {
            for (dr in -4..4) {
                for (dc in -4..4) {
                    val r = cr + dr
                    val c = cc + dc
                    if (r in 0 until size && c in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        val dark = dist != 2 && dist != 4
                        setFunc(r, c, dark)
                    }
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(3, size - 4)
        drawFinder(size - 4, 3)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (r in centers) {
            for (c in centers) {
                if ((r == 6 && c == 6) || (r == 6 && c == size - 7) || (r == size - 7 && c == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(r + dr, c + dc, dist != 1)
                    }
                }
            }
        }

        // Reserve format info areas & dark module
        for (i in 0..8) {
            if (!isFunction[8][i]) setFunc(8, i, false)
            if (!isFunction[i][8]) setFunc(i, 8, false)
        }
        for (i in size - 8 until size) {
            setFunc(8, i, false)
            setFunc(i, 8, false)
        }
        setFunc(size - 8, 8, true)

        // Place data bits in upward/downward zigzag
        var bitIndex = 0
        val totalBits = interleaved.size * 8
        var upward = true
        var col = size - 1
        while (col >= 1) {
            if (col == 6) col--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = col - dx
                    if (!isFunction[r][c]) {
                        val bit = if (bitIndex < totalBits) {
                            ((interleaved[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) == 1
                        } else false
                        // Mask 0: (r + c) % 2 == 0
                        modules[r][c] = if ((r + c) % 2 == 0) !bit else bit
                        bitIndex++
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Format bits for ECC Level L (01) + Mask 0 (000) -> 0b01000 -> BCH + XOR 0x5412 = 0x77C4
        val formatBits = 0x77C4
        for (i in 0..5) modules[8][i] = ((formatBits ushr (14 - i)) and 1) == 1
        modules[8][7] = ((formatBits ushr 8) and 1) == 1
        modules[8][8] = ((formatBits ushr 7) and 1) == 1
        modules[7][8] = ((formatBits ushr 6) and 1) == 1
        for (i in 0..5) modules[5 - i][8] = ((formatBits ushr (5 - i)) and 1) == 1

        for (i in 0..6) modules[size - 1 - i][8] = ((formatBits ushr (14 - i)) and 1) == 1
        for (i in 0..7) modules[8][size - 8 + i] = ((formatBits ushr (7 - i)) and 1) == 1

        return modules
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var r = 0
        repeat(8) {
            if ((y and 1) != 0) r = r xor x
            val hi = (x and 0x80) != 0
            x = (x shl 1) and 0xFF
            if (hi) x = x xor 0x1D
            y = y ushr 1
        }
        return r
    }

    private fun reedSolomonRemainder(data: IntArray, degree: Int): IntArray {
        var gen = intArrayOf(1)
        var root = 1
        repeat(degree) {
            val next = IntArray(gen.size + 1)
            for (i in gen.indices) {
                next[i] = next[i] xor gen[i]
                next[i + 1] = next[i + 1] xor gfMultiply(gen[i], root)
            }
            gen = next
            root = gfMultiply(root, 2)
        }
        val rem = IntArray(degree)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (i in 0 until degree) {
                rem[i] = rem[i] xor gfMultiply(gen[i + 1], factor)
            }
        }
        return rem
    }
}
