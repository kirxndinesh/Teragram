package com.teragram.core

import kotlinx.serialization.Serializable

/**
 * A message from core that people will read (APP-6). Core stays free of UI resources, so it names
 * the message by [key] (a string resource in `ui`, `strings_core.xml`) with its [args], and keeps
 * the [english] text as a fallback for logs and for keys the UI doesn't know.
 */
@Serializable
data class UserText(val key: String, val args: List<String> = emptyList(), val english: String) {
    override fun toString() = english
}
