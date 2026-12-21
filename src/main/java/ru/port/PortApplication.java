// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает org.springframework.boot.SpringApplication для использования в этом файле.
import org.springframework.boot.SpringApplication;
// Подключает org.springframework.boot.autoconfigure.SpringBootApplication для использования в этом файле.
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Включает автоконфигурацию и поиск компонентов Spring Boot.
@SpringBootApplication
// Объявляет класс запуска приложения.
public class PortApplication {
    // Объявляет точку входа приложения и принимает аргументы запуска.
    public static void main(String[] args) {
        // Запускает Spring Boot с настройками приложения и аргументами командной строки.
        SpringApplication.run(PortApplication.class, args);
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
