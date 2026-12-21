// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Преобразует исключение отсутствующей записи в ответ HTTP 404.
@org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NOT_FOUND)
// Объявляет исключение для отсутствующей записи.
class MissingRecord extends RuntimeException {
// Завершает текущую конструкцию.
}
