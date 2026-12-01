package com.teragram.core.drive

import kotlin.random.Random

/** New file and folder ids: 26 lowercase base32 characters (130 random bits), safe in captions. */
object NodeIds {
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz234567"

    fun new(random: Random = Random.Default): String = buildString(26) {
        repeat(26) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }
}
