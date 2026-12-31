package ru.titeha.svetoplan.core.model

/**
 * Пара «город → IANA-пояс» для офлайн-таблицы.
 *
 * @property city название города (как в интерфейсе)
 * @property zoneId IANA-идентификатор часового пояса, например `Europe/Moscow`
 */
data class CityZone(
  val city: String,
  val zoneId: String,
)

/**
 * Офлайн-таблица городов РФ/СНГ и их IANA-часовых поясов.
 *
 * Источник данных для `app/src/main/assets/cities.json` (загрузка в UI — M1-04a); копия в коде и
 * в JSON должна совпадать — это проверяет тест. Смещения в таблице не хранятся: стандартное
 * смещение и правила переходов на летное время берутся из [ZoneId] (§4.5), а не из таблицы.
 */
object TimeZoneTable {

  /** Все города и их пояса. Порядок — по меридиану с запада на восток. */
  val cities: List<CityZone> = listOf(
    // UTC+2 (Europe/Kaliningrad)
    CityZone("Калининград", "Europe/Kaliningrad"),
    CityZone("Балтийск", "Europe/Kaliningrad"),

    // UTC+3 (Europe/Moscow)
    CityZone("Москва", "Europe/Moscow"),
    CityZone("Санкт-Петербург", "Europe/Moscow"),
    CityZone("Сочи", "Europe/Moscow"),
    CityZone("Мурманск", "Europe/Moscow"),
    CityZone("Казань", "Europe/Moscow"),
    CityZone("Нижний Новгород", "Europe/Moscow"),
    CityZone("Волгоград", "Europe/Moscow"),
    CityZone("Саранск", "Europe/Moscow"),
    CityZone("Йошкар-Ола", "Europe/Moscow"),
    CityZone("Чебоксары", "Europe/Moscow"),
    CityZone("Иваново", "Europe/Moscow"),
    CityZone("Тверь", "Europe/Moscow"),
    CityZone("Рязань", "Europe/Moscow"),
    CityZone("Калуга", "Europe/Moscow"),
    CityZone("Брянск", "Europe/Moscow"),
    CityZone("Курск", "Europe/Moscow"),
    CityZone("Белгород", "Europe/Moscow"),
    CityZone("Воронеж", "Europe/Moscow"),
    CityZone("Смоленск", "Europe/Moscow"),
    CityZone("Псков", "Europe/Moscow"),
    CityZone("Великий Новгород", "Europe/Moscow"),
    CityZone("Ростов-на-Дону", "Europe/Moscow"),
    CityZone("Краснодар", "Europe/Moscow"),
    CityZone("Ставрополь", "Europe/Moscow"),
    CityZone("Тула", "Europe/Moscow"),
    CityZone("Липецк", "Europe/Moscow"),
    CityZone("Орёл", "Europe/Moscow"),
    CityZone("Ярославль", "Europe/Moscow"),
    CityZone("Архангельск", "Europe/Moscow"),
    CityZone("Петрозаводск", "Europe/Moscow"),
    CityZone("Череповец", "Europe/Moscow"),
    CityZone("Кострома", "Europe/Moscow"),
    CityZone("Вологда", "Europe/Moscow"),
    CityZone("Сыктывкар", "Europe/Moscow"),
    CityZone("Владикавказ", "Europe/Moscow"),
    CityZone("Грозный", "Europe/Moscow"),
    CityZone("Махачкала", "Europe/Moscow"),
    CityZone("Элиста", "Europe/Moscow"),
    CityZone("Симферополь", "Europe/Moscow"),
    CityZone("Севастополь", "Europe/Moscow"),
    CityZone("Набережные Челны", "Europe/Moscow"),

    // UTC+4 (Europe/Samara, Europe/Saratov, Europe/Astrakhan)
    CityZone("Самара", "Europe/Samara"),
    CityZone("Тольятти", "Europe/Samara"),
    CityZone("Ижевск", "Europe/Samara"),
    CityZone("Саратов", "Europe/Saratov"),
    CityZone("Энгельс", "Europe/Saratov"),
    CityZone("Астрахань", "Europe/Astrakhan"),

    // UTC+5 (Asia/Yekaterinburg)
    CityZone("Екатеринбург", "Asia/Yekaterinburg"),
    CityZone("Челябинск", "Asia/Yekaterinburg"),
    CityZone("Тюмень", "Asia/Yekaterinburg"),
    CityZone("Оренбург", "Asia/Yekaterinburg"),
    CityZone("Курган", "Asia/Yekaterinburg"),
    CityZone("Магнитогорск", "Asia/Yekaterinburg"),
    CityZone("Уфа", "Asia/Yekaterinburg"),
    CityZone("Пермь", "Asia/Yekaterinburg"),
    CityZone("Тобольск", "Asia/Yekaterinburg"),

    // UTC+6 (Asia/Omsk)
    CityZone("Омск", "Asia/Omsk"),

    // UTC+7 (Asia/Novosibirsk, Asia/Krasnoyarsk)
    CityZone("Новосибирск", "Asia/Novosibirsk"),
    CityZone("Барнаул", "Asia/Novosibirsk"),
    CityZone("Кемерово", "Asia/Novosibirsk"),
    CityZone("Рубцовск", "Asia/Novosibirsk"),
    CityZone("Красноярск", "Asia/Krasnoyarsk"),
    CityZone("Норильск", "Asia/Krasnoyarsk"),
    CityZone("Абакан", "Asia/Krasnoyarsk"),
    CityZone("Кызыл", "Asia/Krasnoyarsk"),

    // UTC+8 (Asia/Irkutsk, Asia/Chita)
    CityZone("Иркутск", "Asia/Irkutsk"),
    CityZone("Улан-Удэ", "Asia/Irkutsk"),
    CityZone("Братск", "Asia/Irkutsk"),
    CityZone("Чита", "Asia/Chita"),

    // UTC+9 (Asia/Yakutsk)
    CityZone("Якутск", "Asia/Yakutsk"),
    CityZone("Нерюнгри", "Asia/Yakutsk"),
    CityZone("Благовещенск", "Asia/Yakutsk"),

    // UTC+10 (Asia/Vladivostok)
    CityZone("Владивосток", "Asia/Vladivostok"),
    CityZone("Хабаровск", "Asia/Vladivostok"),
    CityZone("Уссурийск", "Asia/Vladivostok"),

    // UTC+11 (Asia/Sakhalin, Asia/Magadan)
    CityZone("Южно-Сахалинск", "Asia/Sakhalin"),
    CityZone("Корсаков", "Asia/Sakhalin"),
    CityZone("Холмск", "Asia/Sakhalin"),
    CityZone("Магадан", "Asia/Magadan"),

    // UTC+12 (Asia/Kamchatka, Asia/Anadyr)
    CityZone("Петропавловск-Камчатский", "Asia/Kamchatka"),
    CityZone("Анадырь", "Asia/Anadyr"),

    // СНГ
    CityZone("Минск", "Europe/Minsk"),
    CityZone("Кишинёв", "Europe/Chisinau"),
    CityZone("Тирасполь", "Europe/Chisinau"),
    CityZone("Алматы", "Asia/Almaty"),
    CityZone("Астана", "Asia/Almaty"),
    CityZone("Шымкент", "Asia/Almaty"),
    CityZone("Ташкент", "Asia/Tashkent"),
    CityZone("Душанбе", "Asia/Dushanbe"),
    CityZone("Ашхабад", "Asia/Ashgabat"),
    CityZone("Бишкек", "Asia/Bishkek"),
    CityZone("Ереван", "Asia/Yerevan"),
    CityZone("Баку", "Asia/Baku"),
    CityZone("Тбилиси", "Asia/Tbilisi"),
  )

  /** Уникальные IANA-пояса из таблицы (для проверки валидности и синхронизации с cities.json). */
  val zoneIds: Set<String> by lazy { cities.map(CityZone::zoneId).toSet() }
}
