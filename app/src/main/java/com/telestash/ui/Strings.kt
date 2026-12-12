package com.telestash.ui

fun counted(
    count: Int,
    singular: String,
    plural: String,
): String = if (count == 1) "1 $singular" else "$count $plural"

fun itemCount(count: Int): String = counted(count, "item", "items")
