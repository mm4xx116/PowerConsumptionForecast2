package ua.kpi.powerforecast.domain

/** Тексти помилок для полів форми. null означає, що поле заповнене правильно. */
data class FormErrors(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
    val power: String? = null
) {
    val isEmpty: Boolean get() = name == null && email == null && password == null && power == null
}

/** Правила перевірки форми реєстрації об'єкта споживання. */
object FormValidator {

    const val MIN_PASSWORD = 8
    private val emailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

    fun validate(name: String, email: String, password: String, power: Double?): FormErrors = FormErrors(
        name = if (name.isBlank()) "Введіть назву об'єкта" else null,
        email = when {
            email.isBlank() -> "Введіть email"
            !emailPattern.matches(email.trim()) -> "Формат: name@example.com"
            else -> null
        },
        password = when {
            password.length < MIN_PASSWORD -> "Потрібно щонайменше $MIN_PASSWORD символів"
            password.none { it.isDigit() } -> "Додайте хоча б одну цифру"
            else -> null
        },
        power = when {
            power == null -> "Введіть число"
            power <= 0 -> "Потужність має бути більшою за нуль"
            else -> null
        }
    )
}
