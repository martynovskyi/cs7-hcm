package com.cs7.hcm.errors;

public enum ErrorCode {
    ID_MUST_BE_NUMBER("Ідентифікатор має бути числом"),
    ACCOUNT_NOT_FOUND("Обліковий запис не знайдено"),
    ACCOUNT_LOGIN_EXISTS("Обліковий запис з таким логіном вже існує"),
    ACCOUNT_EMAIL_EXISTS("Обліковий запис з такою електронною поштою вже існує"),
    DEFAULT_ROLE_NOT_CONFIGURED("Роль за замовчуванням не налаштована"),
    CURRENT_PASSWORD_INCORRECT("Поточний пароль невірний"),
    NEW_PASSWORD_SAME("Новий пароль має відрізнятися від поточного"),
    CANNOT_CHANGE_OWN_STATUS("Неможливо змінити статус власного облікового запису"),
    ROLE_NOT_FOUND("Роль не знайдено"),
    ROLE_NAME_EXISTS("Роль з такою назвою вже існує"),
    PERMISSION_NOT_FOUND("Дозвіл не знайдено"),
    PERMISSION_NAME_EXISTS("Дозвіл з такою назвою вже існує"),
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
