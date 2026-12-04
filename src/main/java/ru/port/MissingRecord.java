package ru.port;

@org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NOT_FOUND)
class MissingRecord extends RuntimeException {
}
