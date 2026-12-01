package com.l3m.wificracker

object WordlistGenerator {
    private val base = mutableListOf<String>()

    init {
        base.addAll(listOf(
            "12345678", "123456789", "1234567890", "password", "qwerty123",
            "11111111", "00000000", "88888888", "87654321", "12341234",
            "admin123", "wifi1234", "internet", "telecom", "default"
        ))
        val names = listOf("ivan", "sergey", "alex", "dmitry", "andrey", "masha", "katya", "olga", "nata", "lena")
        val years = (1970..2010).map { it.toString() }
        for (n in names) {
            base.add(n)
            base.add(n + "123")
            base.add(n + "1234")
            for (y in years) base.add(n + y)
        }
        val providers = listOf("mgts", "beeline", "mts", "rostelecom", "ttk", "domru")
        for (p in providers) {
            base.add(p + "123")
            base.add(p + "1234")
            base.add(p + "2024")
            base.add(p + "2025")
        }
        for (i in 10000000..10000999) base.add(i.toString())
        base.addAll(listOf("qwertyui", "1q2w3e4r", "qazwsxedc", "zxcvbnm1"))
    }

    fun candidates(): Sequence<String> = base.asSequence().distinct()
    fun size(): Int = base.distinct().size
}
