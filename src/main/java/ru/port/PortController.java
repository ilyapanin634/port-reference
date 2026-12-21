// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает java.security.Principal для использования в этом файле.
import java.security.Principal;
// Подключает java.time.* для использования в этом файле.
import java.time.*;
// Подключает java.time.format.DateTimeParseException для использования в этом файле.
import java.time.format.DateTimeParseException;
// Подключает java.util.* для использования в этом файле.
import java.util.*;
// Подключает java.util.stream.Stream для использования в этом файле.
import java.util.stream.Stream;
// Подключает org.springframework.beans.factory.annotation.Value для использования в этом файле.
import org.springframework.beans.factory.annotation.Value;
// Подключает org.springframework.dao.DataIntegrityViolationException для использования в этом файле.
import org.springframework.dao.DataIntegrityViolationException;
// Подключает org.springframework.security.core.Authentication для использования в этом файле.
import org.springframework.security.core.Authentication;
// Подключает org.springframework.stereotype.Controller для использования в этом файле.
import org.springframework.stereotype.Controller;
// Подключает org.springframework.ui.Model для использования в этом файле.
import org.springframework.ui.Model;
// Подключает org.springframework.web.bind.annotation.* для использования в этом файле.
import org.springframework.web.bind.annotation.*;
// Подключает org.springframework.web.servlet.mvc.support.RedirectAttributes для использования в этом файле.
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Регистрирует класс как обработчик HTTP-запросов Spring MVC.
@Controller
// Связывает формы и страницы приложения с данными.
class PortController {
    // Хранит репозиторий учётных записей.
    private final Accounts accounts;
    // Хранит репозиторий портового расписания.
    private final Schedule schedule;

    // Принимает зависимости или данные для инициализации объекта.
    PortController(Accounts accounts, Schedule schedule) {
        // Сохраняет в объекте репозиторий учётных записей для дальнейших вызовов.
        this.accounts = accounts;
        // Сохраняет в объекте репозиторий портового расписания для дальнейших вызовов.
        this.schedule = schedule;
    // Завершает текущую конструкцию.
    }

    // Выполняет следующий метод перед обработчиком для заполнения общей модели.
    @ModelAttribute
    // Добавляет в модель признаки доступа для меню.
    void navigation(Authentication auth, Model model) {
        // Передаёт в модель признак роли диспетчера для отображения в шаблоне.
        model.addAttribute("operator", hasRole(auth, "DISPATCHER"));
        // Передаёт в модель признак роли администратора для отображения в шаблоне.
        model.addAttribute("administrator", hasRole(auth, "ADMIN"));
        // Передаёт в модель признак входа в систему для отображения в шаблоне.
        model.addAttribute("signedIn", auth != null);
    // Завершает текущую конструкцию.
    }

    // Проверяет наличие указанной роли в данных аутентификации.
    private boolean hasRole(Authentication auth, String role) {
        // Проверяет наличие аутентификации и перебирает её полномочия для поиска роли.
        return auth != null && auth.getAuthorities().stream()
                // Сопоставляет полномочие Spring Security с ролью, имеющей префикс ROLE_.
                .anyMatch(granted -> granted.getAuthority().equals("ROLE_" + role));
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /login.
    @GetMapping("/login")
    // Возвращает страницу входа.
    String login() { return "login"; }

    // Связывает следующий метод с запросом GET по маршруту /register.
    @GetMapping("/register")
    // Возвращает страницу регистрации.
    String registration() { return "register"; }

    // Связывает следующий метод с запросом POST по маршруту /register.
    @PostMapping("/register")
    // Регистрирует учётную запись с правами читателя.
    String register(@RequestParam String username, @RequestParam String password, Model model) {
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Проверяет и сохраняет данные новой учётной записи.
            accounts.register(username, password);
            // Перенаправляет браузер на /login?registered после обработки запроса.
            return "redirect:/login?registered";
        // Перехватывает FormException | DataIntegrityViolationException для обработки ошибки.
        } catch (FormException | DataIntegrityViolationException error) {
            // Передаёт сообщение проверки формы или пояснение о нарушении уникальности в базе.
            model.addAttribute("message", error instanceof FormException ? error.getMessage() : "Этот логин уже занят");
            // Передаёт в модель логин для отображения в шаблоне.
            model.addAttribute("username", username);
            // Возвращает имя шаблона register для отрисовки страницы.
            return "register";
        // Завершает текущую конструкцию.
        }
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /.
    @GetMapping("/")
    // Подготавливает судозаходы и фильтры для главного табло.
    String board(@RequestParam Map<String, String> parameters, Model model) {
        // Получает судозаходы с учётом фильтров запроса.
        List<PortCall> calls = filteredCalls(parameters);
        // Читает параметр «sort», подставляя запасное значение при его отсутствии.
        String sort = parameters.getOrDefault("sort", "");
        // Выбирает компаратор судозаходов по режиму сортировки.
        Comparator<PortCall> order = switch (sort) {
            // Сортирует записи от более поздних прибытий к ранним.
            case "latest" -> Comparator.comparing((PortCall c) -> c.plannedArrival).reversed();
            // Сортирует записи по плановому отходу.
            case "departure" -> Comparator.comparing(c -> c.plannedDeparture);
            // Сортирует записи по названию судна без учёта регистра.
            case "vessel" -> Comparator.comparing(c -> c.vessel.name, String.CASE_INSENSITIVE_ORDER);
            // По умолчанию сортирует записи по возрастанию планового прибытия.
            default -> Comparator.comparing(c -> c.plannedArrival);
        // Завершает текущую конструкцию.
        };
        // Сортирует судозаходы выбранным способом и использует идентификатор для одинаковых значений.
        model.addAttribute("calls", calls.stream().sorted(order.thenComparing(c -> c.id)).toList());
        // Передаёт в модель список причалов для отображения в шаблоне.
        model.addAttribute("berths", schedule.berths());
        // Передаёт в модель параметры фильтрации для отображения в шаблоне.
        model.addAttribute("filters", parameters);
        // Возвращает имя шаблона board для отрисовки страницы.
        return "board";
    // Завершает текущую конструкцию.
    }

    // Отбирает судозаходы по поиску, причалу, статусу и датам.
    private List<PortCall> filteredCalls(Map<String, String> parameters) {
        // Нормализует поисковую строку для сравнения без учёта регистра.
        String query = parameters.getOrDefault("q", "").strip().toLowerCase(Locale.ROOT);
        // Читает параметр «berth», подставляя запасное значение при его отсутствии.
        String berth = parameters.getOrDefault("berth", "");
        // Читает параметр «status», подставляя запасное значение при его отсутствии.
        String status = parameters.getOrDefault("status", "");
        // Читает параметр «from», подставляя запасное значение при его отсутствии.
        LocalDate from = date(parameters.getOrDefault("from", ""));
        // Читает параметр «to», подставляя запасное значение при его отсутствии.
        LocalDate to = date(parameters.getOrDefault("to", ""));
        // Проверяет порядок начальной и конечной даты фильтра.
        if (from != null && to != null && from.isAfter(to)) {
            // Останавливает операцию с сообщением «Конец периода должен быть не раньше начала».
            throw new FormException("Конец периода должен быть не раньше начала");
        // Завершает текущую конструкцию.
        }
        // Создаёт поток записей расписания для последовательной фильтрации.
        return schedule.calls().stream()
                // Ищет введённую строку в названии судна без учёта регистра.
                .filter(c -> c.vessel.name.toLowerCase(Locale.ROOT).contains(query)
                        // Также включает судозаход, если поисковая строка есть в коде судна.
                        || c.vessel.code.toLowerCase(Locale.ROOT).contains(query))
                // Оставляет записи выбранного причала, если задан фильтр.
                .filter(c -> berth.isBlank() || c.berth.id.toString().equals(berth))
                // Оставляет записи выбранного статуса, если задан фильтр.
                .filter(c -> status.isBlank() || c.getStatus().equals(status))
                // Исключает прибытия раньше начальной даты фильтра.
                .filter(c -> from == null || !c.plannedArrival.toLocalDate().isBefore(from))
                // Исключает прибытия позже конечной даты фильтра.
                .filter(c -> to == null || !c.plannedArrival.toLocalDate().isAfter(to))
                // Собирает отобранные записи в список для дальнейшего использования.
                .toList();
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /vessels.
    @GetMapping("/vessels")
    // Готовит список судов.
    String vessels(Model model) {
        // Передаёт в модель список судов для отображения в шаблоне.
        model.addAttribute("vessels", schedule.vessels());
        // Возвращает имя шаблона vessels для отрисовки страницы.
        return "vessels";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /vessels/{id}.
    @GetMapping("/vessels/{id}")
    // Получает судно по идентификатору.
    String vessel(@PathVariable long id, Model model) {
        // Передаёт в модель судно для отображения в шаблоне.
        model.addAttribute("vessel", schedule.vessel(id));
        // Передаёт в модель список судозаходов для отображения в шаблоне.
        model.addAttribute("calls", schedule.calls().stream().filter(c -> c.vessel.id == id).toList());
        // Возвращает имя шаблона vessel для отрисовки страницы.
        return "vessel";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /berths.
    @GetMapping("/berths")
    // Готовит список причалов.
    String berths(Model model) {
        // Передаёт в модель список причалов для отображения в шаблоне.
        model.addAttribute("berths", schedule.berths());
        // Возвращает имя шаблона berths для отрисовки страницы.
        return "berths";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /dispatch/call.
    @GetMapping("/dispatch/call")
    // Открывает форму нового или существующего судозахода.
    String callForm(@RequestParam(required = false) Long id, Model model) {
        // Готовит модель для формы судозахода.
        return editCall(id == null ? new PortCall() : schedule.call(id), model);
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом POST по маршруту /dispatch/call.
    @PostMapping("/dispatch/call")
    // Принимает данные судозахода для проверки и сохранения.
    String saveCall(@RequestParam(required = false) Long id, @RequestParam long vesselId,
                    // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                    @RequestParam long berthId, @RequestParam Map<String, String> form,
                    // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                    Model model, RedirectAttributes redirect) {
        // Создаёт объект PortCall для заполнения данными в следующих строках.
        PortCall call = new PortCall();
        // Записывает идентификатор записи в объект call.
        call.id = id;
        // Записывает судно в объект call.
        call.vessel = schedule.vessel(vesselId);
        // Записывает причал в объект call.
        call.berth = schedule.berth(berthId);
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Записывает плановое время прибытия в объект call после разбора значения из формы.
            call.plannedArrival = time(form, "plannedArrival");
            // Записывает плановое время отхода в объект call после разбора значения из формы.
            call.plannedDeparture = time(form, "plannedDeparture");
            // Записывает фактическое время прибытия в объект call после разбора значения из формы.
            call.arrivedAt = time(form, "arrivedAt");
            // Записывает фактическое время швартовки в объект call после разбора значения из формы.
            call.mooredAt = time(form, "mooredAt");
            // Записывает фактическое время отхода в объект call после разбора значения из формы.
            call.departedAt = time(form, "departedAt");
            // Передаёт идентификаторы судна и причала и плановые даты для сохранения.
            schedule.saveCall(id, vesselId, berthId, call.plannedArrival, call.plannedDeparture,
                    // Дополняет вызов сохранения фактическими отметками прибытия, швартовки и отхода.
                    call.arrivedAt, call.mooredAt, call.departedAt);
        // Перехватывает FormException для обработки ошибки.
        } catch (FormException error) {
            // Передаёт в модель текст ошибки для отображения в шаблоне.
            model.addAttribute("message", error.getMessage());
            // Готовит модель для формы судозахода.
            return editCall(call, model);
        // Завершает текущую конструкцию.
        }
        // Сохраняет уведомление об успешной операции до следующего запроса после перенаправления.
        redirect.addFlashAttribute("notice", "Судозаход сохранён.");
        // Перенаправляет браузер на / с выбранным разделом, если он добавляется выражением после обработки запроса.
        return "redirect:/";
    // Завершает текущую конструкцию.
    }

    // Готовит модель для формы судозахода.
    private String editCall(PortCall call, Model model) {
        // Передаёт в модель судозаход для отображения в шаблоне.
        model.addAttribute("call", call);
        // Передаёт в модель список судов для отображения в шаблоне.
        model.addAttribute("vessels", schedule.vessels());
        // Передаёт в модель список причалов для отображения в шаблоне.
        model.addAttribute("berths", schedule.berths());
        // Возвращает имя шаблона call для отрисовки страницы.
        return "call";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом POST по маршруту /dispatch/call/delete.
    @PostMapping("/dispatch/call/delete")
    // Удаляет выбранный судозаход.
    String deleteCall(@RequestParam long id, RedirectAttributes redirect) {
        // Передаёт тип записи и идентификатор в репозиторий для удаления.
        schedule.delete(PortCall.class, id);
        // Сохраняет уведомление об успешной операции до следующего запроса после перенаправления.
        redirect.addFlashAttribute("notice", "Судозаход удалён.");
        // Перенаправляет браузер на / с выбранным разделом, если он добавляется выражением после обработки запроса.
        return "redirect:/";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /dispatch/{directory:vessel|berth}.
    @GetMapping("/dispatch/{directory:vessel|berth}")
    // Выбирает данные для формы нужного справочника.
    String catalogForm(@PathVariable String directory, @RequestParam(required = false) Long id, Model model) {
        // Определяет, относится ли запрос к справочнику судов.
        boolean vessel = directory.equals("vessel");
        // Открывает форму с пустыми полями для новой записи справочника.
        if (id == null) return editCatalog(directory, null, "", "", "", "", model);
        // Выбирает ветку заполнения формы судна.
        if (vessel) {
            // Загружает судно по идентификатору для дальнейшей обработки.
            Vessel record = schedule.vessel(id);
            // Наполняет модель формы справочника.
            return editCatalog(directory, id, record.name, record.code, record.kind, record.flag, model);
        // Завершает текущую конструкцию.
        }
        // Загружает причал по идентификатору для дальнейшей обработки.
        Berth record = schedule.berth(id);
        // Наполняет модель формы справочника.
        return editCatalog(directory, id, record.name, record.terminal, record.purpose, "", model);
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом POST по маршруту /dispatch/{directory:vessel|berth}.
    @PostMapping("/dispatch/{directory:vessel|berth}")
    // Обрабатывает сохранение записи справочника.
    String saveCatalog(@PathVariable String directory, @RequestParam(required = false) Long id,
                       // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                       @RequestParam String name, @RequestParam String second, @RequestParam String third,
                       // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                       @RequestParam(defaultValue = "") String fourth, Model model, RedirectAttributes redirect) {
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Передаёт поля судна в репозиторий, когда выбран справочник судов.
            if (directory.equals("vessel")) schedule.saveVessel(id, name, second, third, fourth);
            // Передаёт поля причала в репозиторий, когда выбран справочник причалов.
            else schedule.saveBerth(id, name, second, third);
        // Перехватывает FormException | DataIntegrityViolationException для обработки ошибки.
        } catch (FormException | DataIntegrityViolationException error) {
            // Передаёт сообщение проверки формы или пояснение о нарушении уникальности в базе.
            model.addAttribute("message", error instanceof FormException ? error.getMessage()
                    // Подставляет сообщение о дублирующейся записи при нарушении ограничения базы.
                    : "Запись с таким идентификатором или номером уже существует");
            // Наполняет модель формы справочника.
            return editCatalog(directory, id, name, second, third, fourth, model);
        // Завершает текущую конструкцию.
        }
        // Сохраняет уведомление об успешной операции до следующего запроса после перенаправления.
        redirect.addFlashAttribute("notice", "Запись сохранена.");
        // Перенаправляет на список записей выбранного справочника.
        return "redirect:/" + directory + "s";
    // Завершает текущую конструкцию.
    }

    // Наполняет модель формы справочника.
    private String editCatalog(String directory, Long id, String name, String second, String third,
                               // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                               String fourth, Model model) {
        // Передаёт в модель тип справочника для отображения в шаблоне.
        model.addAttribute("directory", directory);
        // Передаёт в модель идентификатор записи для отображения в шаблоне.
        model.addAttribute("id", id);
        // Передаёт в модель значения полей формы для отображения в шаблоне.
        model.addAttribute("fields", List.of(name, second, third, fourth));
        // Возвращает имя шаблона catalog-form для отрисовки страницы.
        return "catalog-form";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом POST по маршруту /dispatch/{directory:vessel|berth}/delete.
    @PostMapping("/dispatch/{directory:vessel|berth}/delete")
    // Удаляет запись из выбранного справочника.
    String deleteCatalog(@PathVariable String directory, @RequestParam long id, RedirectAttributes redirect) {
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Передаёт тип записи и идентификатор в репозиторий для удаления.
            schedule.delete(directory.equals("vessel") ? Vessel.class : Berth.class, id);
            // Сохраняет уведомление об успешной операции до следующего запроса после перенаправления.
            redirect.addFlashAttribute("notice", "Запись удалена.");
        // Перехватывает DataIntegrityViolationException для обработки ошибки.
        } catch (DataIntegrityViolationException error) {
            // Сохраняет текст ошибки до следующего запроса после перенаправления.
            redirect.addFlashAttribute("message", "Запись используется в журнале судозаходов.");
        // Завершает текущую конструкцию.
        }
        // Перенаправляет на список записей выбранного справочника.
        return "redirect:/" + directory + "s";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /admin/users.
    @GetMapping("/admin/users")
    // Готовит страницу управления пользователями.
    String users(Model model, Principal principal) {
        // Передаёт в модель значение «users» для отображения в шаблоне.
        model.addAttribute("users", accounts.list());
        // Передаёт в модель логин текущего пользователя для отображения в шаблоне.
        model.addAttribute("currentUser", principal.getName());
        // Возвращает имя шаблона users для отрисовки страницы.
        return "users";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом POST по маршруту /admin/users.
    @PostMapping("/admin/users")
    // Обрабатывает запрос на изменение роли.
    String updateRole(Principal principal, @RequestParam long id, @RequestParam String role,
                      // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                      RedirectAttributes redirect) {
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Передаёт логин администратора, идентификатор пользователя и выбранную роль в репозиторий.
            accounts.changeRole(principal.getName(), id, role);
            // Сохраняет уведомление об успешной операции до следующего запроса после перенаправления.
            redirect.addFlashAttribute("notice", "Роль сохранена.");
        // Перехватывает FormException для обработки ошибки.
        } catch (FormException error) {
            // Сохраняет текст ошибки до следующего запроса после перенаправления.
            redirect.addFlashAttribute("message", error.getMessage());
        // Завершает текущую конструкцию.
        }
        // Перенаправляет браузер на /admin/users после обработки запроса.
        return "redirect:/admin/users";
    // Завершает текущую конструкцию.
    }

    // Связывает следующий метод с запросом GET по маршруту /statistics.
    @GetMapping("/statistics")
    // Готовит показатели для страницы статистики.
    String statistics(@RequestParam Map<String, String> parameters, Model model) {
        // Получает судозаходы с учётом фильтров запроса.
        List<PortCall> calls = filteredCalls(parameters);
        // Отбирает записи с обеими отметками времени для расчёта ожидания.
        OptionalDouble wait = calls.stream().filter(c -> c.arrivedAt != null && c.mooredAt != null)
                // Пересчитывает ожидание между прибытием и швартовкой в минуты и вычисляет среднее.
                .mapToDouble(c -> Duration.between(c.arrivedAt, c.mooredAt).toSeconds() / 60.0).average();
        // Передаёт в модель число пользователей для отображения в шаблоне.
        model.addAttribute("totalUsers", accounts.count());
        // Передаёт в модель число отобранных судозаходов для отображения в шаблоне.
        model.addAttribute("totalCalls", calls.size());
        // Передаёт в модель форматированное среднее время ожидания или сообщение об отсутствии данных.
        model.addAttribute("averageWait", wait.isPresent()
                // Форматирует среднее ожидание по русской локали или выводит сообщение об отсутствии данных.
                ? String.format(Locale.forLanguageTag("ru"), "%.1f мин", wait.getAsDouble()) : "Нет данных");
        // Передаёт в модель параметры фильтрации для отображения в шаблоне.
        model.addAttribute("filters", parameters);
        // Возвращает имя шаблона statistics для отрисовки страницы.
        return "statistics";
    // Завершает текущую конструкцию.
    }

    // Берёт настройку PORT_AUTHOR_NAME из окружения с запасным значением «Не заполнено».
    @Value("${PORT_AUTHOR_NAME:Не заполнено}")
    // Хранит имя автора.
    private String author;
    // Берёт настройку PORT_AUTHOR_GROUP из окружения с запасным значением «Не заполнено».
    @Value("${PORT_AUTHOR_GROUP:Не заполнено}")
    // Хранит учебная группа.
    private String group;
    // Берёт настройку PORT_AUTHOR_CONTACT из окружения с запасным значением «Не заполнено».
    @Value("${PORT_AUTHOR_CONTACT:Не заполнено}")
    // Хранит контакт автора.
    private String contact;
    // Берёт настройку PORT_AUTHOR_EXPERIENCE из окружения с запасным значением «Не заполнено».
    @Value("${PORT_AUTHOR_EXPERIENCE:Не заполнено}")
    // Хранит опыт автора.
    private String experience;
    // Берёт настройку PORT_STARTED из окружения с запасным значением «04.12.2026».
    @Value("${PORT_STARTED:04.12.2026}")
    // Хранит дата начала работы.
    private String started;
    // Берёт настройку PORT_FINISHED из окружения с запасным значением «Не заполнено».
    @Value("${PORT_FINISHED:Не заполнено}")
    // Хранит дата завершения работы.
    private String finished;

    // Связывает следующий метод с запросом GET по маршруту /about.
    @GetMapping("/about")
    // Наполняет модель страницы сведений об авторе.
    String about(Model model) {
        // Передаёт в модель имя автора для отображения в шаблоне.
        model.addAttribute("author", author);
        // Передаёт в модель учебная группа для отображения в шаблоне.
        model.addAttribute("group", group);
        // Передаёт в модель контакт автора для отображения в шаблоне.
        model.addAttribute("contact", contact);
        // Передаёт в модель опыт автора для отображения в шаблоне.
        model.addAttribute("experience", experience);
        // Передаёт в модель дата начала работы для отображения в шаблоне.
        model.addAttribute("started", started);
        // Передаёт в модель дата завершения работы для отображения в шаблоне.
        model.addAttribute("finished", finished);
        // Возвращает имя шаблона about для отрисовки страницы.
        return "about";
    // Завершает текущую конструкцию.
    }

    // Задаёт HTTP 400 для ответа об ошибке во входных данных.
    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    // Назначает следующий метод обработчиком исключений проверки формы.
    @ExceptionHandler(FormException.class)
    // Обрабатывает ошибку проверки данных формы.
    String invalid(FormException error, Model model) {
        // Передаёт в модель текст ошибки для отображения в шаблоне.
        model.addAttribute("message", error.getMessage());
        // Возвращает имя шаблона problem для отрисовки страницы.
        return "problem";
    // Завершает текущую конструкцию.
    }

    // Преобразует строку фильтра в календарную дату.
    private static LocalDate date(String value) {
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Возвращает null для пустого поля либо разбирает дату из строки.
            return value.isBlank() ? null : LocalDate.parse(value);
        // Перехватывает DateTimeParseException для обработки ошибки.
        } catch (DateTimeParseException error) {
            // Останавливает операцию с сообщением «Проверьте дату в фильтре».
            throw new FormException("Проверьте дату в фильтре");
        // Завершает текущую конструкцию.
        }
    // Завершает текущую конструкцию.
    }

    // Извлекает из формы дату и время события.
    private static LocalDateTime time(Map<String, String> form, String field) {
        // Берёт строку нужного поля формы или пустую строку.
        String value = form.getOrDefault(field, "");
        // Начинает операцию, ошибку которой обрабатывает следующий блок catch.
        try {
            // Возвращает null для пустого поля либо разбирает дату и время из строки.
            return value.isBlank() ? null : LocalDateTime.parse(value);
        // Перехватывает DateTimeParseException для обработки ошибки.
        } catch (DateTimeParseException error) {
            // Останавливает операцию с сообщением «Проверьте даты и время судозахода».
            throw new FormException("Проверьте даты и время судозахода");
        // Завершает текущую конструкцию.
        }
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
