// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает java.io.IOException для использования в этом файле.
import java.io.IOException;
// Подключает jakarta.servlet.FilterChain для использования в этом файле.
import jakarta.servlet.FilterChain;
// Подключает jakarta.servlet.ServletException для использования в этом файле.
import jakarta.servlet.ServletException;
// Подключает jakarta.servlet.http.HttpServletRequest для использования в этом файле.
import jakarta.servlet.http.HttpServletRequest;
// Подключает jakarta.servlet.http.HttpServletResponse для использования в этом файле.
import jakarta.servlet.http.HttpServletResponse;
// Подключает org.springframework.boot.ApplicationRunner для использования в этом файле.
import org.springframework.boot.ApplicationRunner;
// Подключает org.springframework.context.annotation.Bean для использования в этом файле.
import org.springframework.context.annotation.Bean;
// Подключает org.springframework.context.annotation.Configuration для использования в этом файле.
import org.springframework.context.annotation.Configuration;
// Подключает org.springframework.core.env.Environment для использования в этом файле.
import org.springframework.core.env.Environment;
// Подключает org.springframework.security.authentication.AnonymousAuthenticationToken для использования в этом файле.
import org.springframework.security.authentication.AnonymousAuthenticationToken;
// Подключает org.springframework.security.config.annotation.web.builders.HttpSecurity для использования в этом файле.
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
// Подключает org.springframework.security.core.context.SecurityContextHolder для использования в этом файле.
import org.springframework.security.core.context.SecurityContextHolder;
// Подключает org.springframework.security.core.userdetails.* для использования в этом файле.
import org.springframework.security.core.userdetails.*;
// Подключает org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder для использования в этом файле.
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// Подключает org.springframework.security.crypto.password.PasswordEncoder для использования в этом файле.
import org.springframework.security.crypto.password.PasswordEncoder;
// Подключает org.springframework.security.web.SecurityFilterChain для использования в этом файле.
import org.springframework.security.web.SecurityFilterChain;
// Подключает org.springframework.security.web.access.intercept.AuthorizationFilter для использования в этом файле.
import org.springframework.security.web.access.intercept.AuthorizationFilter;
// Подключает org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler для использования в этом файле.
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
// Подключает org.springframework.web.filter.OncePerRequestFilter для использования в этом файле.
import org.springframework.web.filter.OncePerRequestFilter;

// Регистрирует класс конфигурации Spring.
@Configuration
// Объединяет настройки входа и контроля доступа.
class SecurityConfig {
    // Регистрирует результат следующего метода как компонент Spring.
    @Bean
    // Создаёт кодировщик BCrypt для хеширования паролей.
    PasswordEncoder passwordEncoder() {
        // Возвращает реализацию BCrypt для хранения и проверки хешей паролей.
        return new BCryptPasswordEncoder();
    // Завершает текущую конструкцию.
    }

    // Регистрирует результат следующего метода как компонент Spring.
    @Bean
    // Создаёт сервис загрузки данных пользователя для входа.
    UserDetailsService userDetailsService(Accounts accounts) {
        // Возвращает функцию, которую Spring вызовет при использовании компонента.
        return username -> {
            // Ищет в базе пользователя по логину, введённому при входе.
            Account account = accounts.find(username);
            // Сообщает сервису входа, что пользователь с таким логином отсутствует.
            if (account == null) throw new UsernameNotFoundException(username);
            // Собирает данные для Spring Security из логина, сохранённого хеша и роли.
            return User.withUsername(account.username).password(account.passwordHash).roles(account.role).build();
        // Завершает текущую конструкцию.
        };
    // Завершает текущую конструкцию.
    }

    // Регистрирует результат следующего метода как компонент Spring.
    @Bean
    // Регистрирует создание начальных учётных записей при запуске.
    ApplicationRunner demoAccounts(Accounts accounts, Environment environment) {
        // Возвращает функцию, которую Spring вызовет при использовании компонента.
        return args -> {
            // При запуске создаёт пользователя admin с ролью ADMIN, если задан пароль и учётной записи ещё нет.
            accounts.seed("admin", environment.getProperty("PORT_ADMIN_PASSWORD", ""), "ADMIN");
            // При запуске создаёт пользователя dispatcher с ролью DISPATCHER, если задан пароль и учётной записи ещё нет.
            accounts.seed("dispatcher", environment.getProperty("PORT_DISPATCHER_PASSWORD", ""), "DISPATCHER");
        // Завершает текущую конструкцию.
        };
    // Завершает текущую конструкцию.
    }

    // Регистрирует результат следующего метода как компонент Spring.
    @Bean
    // Настраивает доступ, вход, выход и проверку актуальности роли.
    SecurityFilterChain security(HttpSecurity http, Accounts accounts) throws Exception {
        // Начинает настройку правил доступа по маршрутам.
        return http.authorizeHttpRequests(auth -> auth
                        // Открывает доступ к входу, регистрации, стилям и странице ошибок до входа.
                        .requestMatchers("/login", "/register", "/style.css", "/error").permitAll()
                        // Требует роль ADMIN для запросов к /admin/**.
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Требует роль DISPATCHER для запросов к /dispatch/**.
                        .requestMatchers("/dispatch/**").hasRole("DISPATCHER")
                        // Требует вход для остальных запросов.
                        .anyRequest().authenticated())
                // Задаёт страницу входа и переход на табло после успешной аутентификации.
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true))
                // Настраивает возврат на страницу входа с отметкой о выходе.
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                // Добавляет фильтр для сверки роли в сессии с ролью в базе.
                .addFilterBefore(new OncePerRequestFilter() {
                    // Проверяет, что следующий метод переопределяет метод родительского класса.
                    @Override
                    // Проверяет текущую учётную запись перед авторизацией запроса.
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                                                    FilterChain chain) throws ServletException, IOException {
                        // Получает сведения об аутентификации из контекста текущего запроса.
                        var authentication = SecurityContextHolder.getContext().getAuthentication();
                        // Проверяет актуальность роли только у вошедшего пользователя.
                        if (authentication != null && !(authentication instanceof AnonymousAuthenticationToken)) {
                            // Загружает актуальную учётную запись вошедшего пользователя.
                            Account current = accounts.find(authentication.getName());
                            // Начинает проверку наличия учётной записи и совпадения роли с ролью в сессии.
                            if (current == null || authentication.getAuthorities().stream()
                                    // Проверяет отсутствие подходящей роли среди полномочий или учётных записей.
                                    .noneMatch(granted -> granted.getAuthority().equals("ROLE_" + current.role))) {
                                // Настраивает возврат на страницу входа с отметкой о выходе.
                                new SecurityContextLogoutHandler().logout(request, response, authentication);
                                // Отправляет браузер на страницу входа с уведомлением об изменении роли.
                                response.sendRedirect(request.getContextPath() + "/login?roleChanged");
                                // Завершает фильтр после перенаправления пользователя.
                                return;
                            // Завершает текущую конструкцию.
                            }
                        // Завершает текущую конструкцию.
                        }
                        // Передаёт запрос следующему фильтру цепочки.
                        chain.doFilter(request, response);
                    // Завершает текущую конструкцию.
                    }
                // Ставит проверку актуальности учётной записи перед фильтром авторизации.
                }, AuthorizationFilter.class)
                // Собирает настроенную цепочку фильтров безопасности.
                .build();
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
