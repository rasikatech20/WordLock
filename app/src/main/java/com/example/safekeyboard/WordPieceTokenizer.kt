
package com.example.safekeyboard

import android.content.Context
import java.text.Normalizer
import java.util.Locale


class WordPieceTokenizer(context: Context) {

    companion object {
        private const val MAX_LENGTH = 128
        private const val MAX_WORD_LENGTH = 100
    }

    // Load vocabulary: each line's position is its token ID.
    private val vocabulary: Map<String, Int> =
        context.assets.open("vocab.txt")
            .bufferedReader()
            .useLines { lines ->
                lines.mapIndexed { index, token ->
                    token to index
                }.toMap()
            }

    private val unknownId = vocabulary["[UNK]"]
        ?: error("[UNK] missing from vocabulary")

    private val paddingId = vocabulary["[PAD]"]
        ?: error("[PAD] missing from vocabulary")

    private val clsId = vocabulary["[CLS]"]
        ?: error("[CLS] missing from vocabulary")

    private val sepId = vocabulary["[SEP]"]
        ?: error("[SEP] missing from vocabulary")

    data class TokenizedInput(
        val inputIds: LongArray,
        val attentionMask: LongArray
    )

    // Convert text into basic lowercase tokens.
    private fun basicTokenize(text: String): List<String> {

        val normalized = Normalizer.normalize(
            text.lowercase(Locale.ROOT),
            Normalizer.Form.NFD
        )

        val withoutAccents = normalized.replace(
            Regex("\\p{M}+"),
            ""
        )

        return Regex("[\\p{L}\\p{N}]+|[^\\s\\p{L}\\p{N}]")
            .findAll(withoutAccents)
            .map { it.value }
            .toList()
    }

    // Split words into WordPiece subwords.
    private fun wordPiece(word: String): List<Int> {

        if (word.length > MAX_WORD_LENGTH) {
            return listOf(unknownId)
        }

        val pieces = mutableListOf<Int>()
        var start = 0

        while (start < word.length) {

            var end = word.length
            var foundId: Int? = null

            while (start < end) {

                var piece = word.substring(start, end)

                if (start > 0) {
                    piece = "##$piece"
                }

                val id = vocabulary[piece]

                if (id != null) {
                    foundId = id
                    break
                }

                end--
            }

            if (foundId == null) {
                return listOf(unknownId)
            }

            pieces.add(foundId)
            start = end
        }

        return pieces
    }

    // Prepare the exact 128-position model input.
    fun encode(text: String): TokenizedInput {

        val ids = mutableListOf<Int>()

        // Start token
        ids.add(clsId)

        for (word in basicTokenize(text)) {

            val pieces = wordPiece(word)

            for (id in pieces) {

                // Reserve one position for [SEP].
                if (ids.size >= MAX_LENGTH - 1) {
                    break
                }

                ids.add(id)
            }

            if (ids.size >= MAX_LENGTH - 1) {
                break
            }
        }

        // End token
        ids.add(sepId)

        val attentionMask = MutableList(ids.size) { 1 }

        // Pad to 128 positions.
        while (ids.size < MAX_LENGTH) {
            ids.add(paddingId)
            attentionMask.add(0)
        }

        return TokenizedInput(
            inputIds = ids.map { it.toLong() }.toLongArray(),
            attentionMask = attentionMask.map { it.toLong() }.toLongArray()
        )
    }
}
