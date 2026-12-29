package com.cs7.hcm.errors;

public enum ErrorCode {
    ID_MUST_BE_NUMBER("Ідентифікатор має бути числом"),
    ACCOUNT_NOT_FOUND("Обліковий запис не знайдено"),
    ACCOUNT_LOGIN_EXISTS("Обліковий запис з таким логіном вже існує"),
    ACCOUNT_EMAIL_EXISTS("Обліковий запис з такою електронною поштою вже існує"),
    CURRENT_PASSWORD_INCORRECT("Поточний пароль невірний"),
    NEW_PASSWORD_SAME("Новий пароль має відрізнятися від поточного"),
    CANNOT_CHANGE_OWN_STATUS("Неможливо змінити статус власного облікового запису"),
    CANNOT_CHANGE_OWN_ROLES("Неможливо змінити власні ролі"),
    CANNOT_CHANGE_OWN_ROLE("Неможливо змінити або видалити роль, яку призначено вам"),
    INSUFFICIENT_GRANTS("Неможливо керувати доступом, якого ви не маєте самі"),
    ROLE_NOT_FOUND("Роль не знайдено"),
    ROLE_NAME_EXISTS("Роль з такою назвою вже існує"),
    ROLE_IN_USE("Роль призначено користувачам. Спочатку зніміть її з них"),
    SCOPE_NOT_ALLOWED("Дозвіл не підтримує таку область дії"),
    PERMISSION_NOT_FOUND("Дозвіл не знайдено"),
    PERMISSION_NAME_EXISTS("Дозвіл з такою назвою вже існує"),
    PERSON_NOT_FOUND("Людину не знайдено"),
    PERSON_IN_USE("Неможливо видалити людину, поки є пов'язані з нею записи, наприклад працевлаштування"),
    CONTACT_NOT_FOUND("Контакт не знайдено"),
    CONTACT_RELATIVE_NAME_REQUIRED("Вкажіть ім'я родича"),
    CONTACT_PHONE_INVALID("Некоректний номер телефону. Приклад: +380 44 000 00 00"),
    CONTACT_EMAIL_INVALID("Некоректна електронна пошта. Приклад: name@example.com"),
    CONTACT_MESSENGER_INVALID("Вкажіть ім'я користувача, номер телефону або посилання"),
    POSITION_NOT_FOUND("Посаду не знайдено"),
    POSITION_NAME_EXISTS("Посада з такою назвою вже існує"),
    POSITION_IN_USE("Посаду вказано у працевлаштуваннях, тому її не можна видалити. Її можна зробити неактивною"),
    POSITION_INACTIVE("Посада неактивна, тому її не можна вибрати"),
    DEPARTMENT_NOT_FOUND("Підрозділ не знайдено"),
    DEPARTMENT_NAME_EXISTS("Підрозділ з такою назвою вже існує"),
    DEPARTMENT_IN_USE("Підрозділ вказано у працевлаштуваннях, тому його не можна видалити. Його можна зробити неактивним"),
    DEPARTMENT_INACTIVE("Підрозділ неактивний, тому його не можна вибрати"),
    EMPLOYMENT_NOT_FOUND("Працевлаштування не знайдено"),
    EMPLOYMENT_DATE_TOO_EARLY("Дати роботи на посаді мають бути не раніше 01.01.1900"),
    EMPLOYMENT_END_BEFORE_START("Дата завершення роботи на посаді не може бути раніше дати початку"),
    EMPLOYMENT_POSITION_REPEATED("Одну посаду в тому самому підрозділі вказано кілька разів в один період"),
    EMPLOYMENT_OVERLAPS("Людина вже працює на такій посаді в цьому підрозділі в цей період"),
    EMPLOYMENT_IN_USE("Неможливо видалити працевлаштування, поки в ньому є відсутності або залишки відпусток"),
    PERIOD_TOO_EARLY("Дати мають бути не раніше 01.01.1900"),
    PERIOD_END_BEFORE_START("Дата завершення не може бути раніше дати початку"),
    ABSENCE_NOT_FOUND("Запис про відсутність не знайдено"),
    ABSENCE_TOO_MANY_DAYS("Кількість днів більша, ніж є в цьому періоді"),
    ABSENCE_OUTSIDE_EMPLOYMENT("Відсутність має бути в межах періоду роботи"),
    ABSENCE_OVERLAPS("На ці дні вже записано іншу відсутність"),
    VACATION_BALANCE_NOT_FOUND("Залишок відпустки не знайдено"),
    VACATION_BALANCE_OVERLAPS("Період перетинається з періодом іншого залишку"),
    IMPORT_FILE_INVALID("Не вдалося прочитати файл. Потрібен файл CSV"),
    IMPORT_FILE_EMPTY("Файл не містить жодного запису"),
    IMPORT_FILE_TOO_LARGE("Файл завеликий: не більше 2 МБ"),
    IMPORT_COLUMNS_MISSING("У першому рядку файлу мають бути стовпці «Прізвище» та «Ім'я»"),
    IMPORT_POSITION_COLUMN_MISSING("У першому рядку файлу має бути стовпець «Назва» або «Посада»"),
    IMPORT_DEPARTMENT_COLUMN_MISSING("У першому рядку файлу має бути стовпець «Назва» або «Підрозділ»"),
    IMPORT_TOO_MANY_ROWS("Забагато записів: не більше 5000 в одному файлі"),
    IMPORT_SAME_PERSON("Кілька рядків оновлюють ту саму людину. Залиште один із них"),
    FORBIDDEN("Доступ заборонено"),
    UNAUTHORIZED("Необхідна автентифікація"),
    INVALID_CREDENTIALS("Невірний логін або пароль"),
    TOO_MANY_LOGIN_ATTEMPTS("Забагато спроб входу. Спробуйте за 15 хвилин"),
    INVALID_REFRESH_TOKEN("Недійсний токен оновлення"),
    INVALID_REQUEST("Некоректний запит"),
    INTERNAL_SERVER_ERROR("Внутрішня помилка сервера");

    private final String message;

    ErrorCode(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
