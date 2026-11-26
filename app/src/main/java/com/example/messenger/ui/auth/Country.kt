package com.example.messenger.ui.auth

import androidx.compose.runtime.Immutable

/** Страна для выбора телефонного кода. */
@Immutable
data class Country(
    val iso: String,      // код страны ISO, например "RU"
    val name: String,     // название по-русски
    val dialCode: String, // телефонный код, например "+7"
    val flag: String,     // флаг-эмодзи
    val phoneLength: Int, // сколько цифр в номере без кода страны (по плану нумерации страны)
)

val Countries: List<Country> = listOf(
    Country("RU", "Россия", "+7", "🇷🇺", 10),
    Country("KZ", "Казахстан", "+7", "🇰🇿", 10),
    Country("BY", "Беларусь", "+375", "🇧🇾", 9),
    Country("UA", "Украина", "+380", "🇺🇦", 9),
    Country("UZ", "Узбекистан", "+998", "🇺🇿", 9),
    Country("KG", "Кыргызстан", "+996", "🇰🇬", 9),
    Country("TJ", "Таджикистан", "+992", "🇹🇯", 9),
    Country("TM", "Туркменистан", "+993", "🇹🇲", 8),
    Country("AZ", "Азербайджан", "+994", "🇦🇿", 9),
    Country("AM", "Армения", "+374", "🇦🇲", 8),
    Country("GE", "Грузия", "+995", "🇬🇪", 9),
    Country("MD", "Молдова", "+373", "🇲🇩", 8),
    Country("MN", "Монголия", "+976", "🇲🇳", 8),
    Country("LV", "Латвия", "+371", "🇱🇻", 8),
    Country("LT", "Литва", "+370", "🇱🇹", 8),
    Country("EE", "Эстония", "+372", "🇪🇪", 8),
    Country("FI", "Финляндия", "+358", "🇫🇮", 10),
    Country("PL", "Польша", "+48", "🇵🇱", 9),
    Country("CZ", "Чехия", "+420", "🇨🇿", 9),
    Country("DE", "Германия", "+49", "🇩🇪", 11),
    Country("FR", "Франция", "+33", "🇫🇷", 9),
    Country("IT", "Италия", "+39", "🇮🇹", 10),
    Country("ES", "Испания", "+34", "🇪🇸", 9),
    Country("GB", "Великобритания", "+44", "🇬🇧", 10),
    Country("NL", "Нидерланды", "+31", "🇳🇱", 9),
    Country("SE", "Швеция", "+46", "🇸🇪", 9),
    Country("NO", "Норвегия", "+47", "🇳🇴", 8),
    Country("RS", "Сербия", "+381", "🇷🇸", 9),
    Country("TR", "Турция", "+90", "🇹🇷", 10),
    Country("IL", "Израиль", "+972", "🇮🇱", 9),
    Country("AE", "ОАЭ", "+971", "🇦🇪", 9),
    Country("EG", "Египет", "+20", "🇪🇬", 10),
    Country("IN", "Индия", "+91", "🇮🇳", 10),
    Country("CN", "Китай", "+86", "🇨🇳", 11),
    Country("JP", "Япония", "+81", "🇯🇵", 10),
    Country("KR", "Южная Корея", "+82", "🇰🇷", 10),
    Country("TH", "Таиланд", "+66", "🇹🇭", 9),
    Country("VN", "Вьетнам", "+84", "🇻🇳", 9),
    Country("ID", "Индонезия", "+62", "🇮🇩", 12),
    Country("US", "США", "+1", "🇺🇸", 10),
    Country("CA", "Канада", "+1", "🇨🇦", 10),
    Country("MX", "Мексика", "+52", "🇲🇽", 10),
    Country("BR", "Бразилия", "+55", "🇧🇷", 11),
    Country("AR", "Аргентина", "+54", "🇦🇷", 11),
    Country("AU", "Австралия", "+61", "🇦🇺", 9),
)

fun countryByIso(iso: String): Country = Countries.firstOrNull { it.iso == iso } ?: Countries.first()

/** Поиск по названию («рос») или по коду («+7», «375»). */
fun searchCountries(query: String): List<Country> {
    val q = query.trim()
    if (q.isEmpty()) return Countries
    val digits = q.removePrefix("+")
    return Countries.filter { c ->
        c.name.contains(q, ignoreCase = true) ||
            (digits.isNotEmpty() && digits.all(Char::isDigit) && c.dialCode.removePrefix("+").startsWith(digits))
    }
}
