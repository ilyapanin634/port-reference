package ru.port;

import java.security.Principal;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class PortController {
    private final Accounts accounts;
    private final Schedule schedule;

    PortController(Accounts accounts, Schedule schedule) {
        this.accounts = accounts;
        this.schedule = schedule;
    }

    @ModelAttribute
    void navigation(Authentication auth, Model model) {
        model.addAttribute("operator", hasRole(auth, "DISPATCHER"));
        model.addAttribute("administrator", hasRole(auth, "ADMIN"));
        model.addAttribute("signedIn", auth != null);
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(granted -> granted.getAuthority().equals("ROLE_" + role));
    }

    @GetMapping("/login")
    String login() { return "login"; }

    @GetMapping("/register")
    String registration() { return "register"; }

    @PostMapping("/register")
    String register(@RequestParam String username, @RequestParam String password, Model model) {
        try {
            accounts.register(username, password);
            return "redirect:/login?registered";
        } catch (FormException | DataIntegrityViolationException error) {
            model.addAttribute("message", error instanceof FormException ? error.getMessage() : "Этот логин уже занят");
            model.addAttribute("username", username);
            return "register";
        }
    }

    @GetMapping("/")
    String board(@RequestParam Map<String, String> parameters, Model model) {
        List<PortCall> calls = filteredCalls(parameters);
        String sort = parameters.getOrDefault("sort", "");
        Comparator<PortCall> order = switch (sort) {
            case "latest" -> Comparator.comparing((PortCall c) -> c.plannedArrival).reversed();
            case "departure" -> Comparator.comparing(c -> c.plannedDeparture);
            case "vessel" -> Comparator.comparing(c -> c.vessel.name, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(c -> c.plannedArrival);
        };
        model.addAttribute("calls", calls.stream().sorted(order.thenComparing(c -> c.id)).toList());
        model.addAttribute("berths", schedule.berths());
        model.addAttribute("filters", parameters);
        return "board";
    }

    private List<PortCall> filteredCalls(Map<String, String> parameters) {
        String query = parameters.getOrDefault("q", "").strip().toLowerCase(Locale.ROOT);
        String berth = parameters.getOrDefault("berth", "");
        String status = parameters.getOrDefault("status", "");
        LocalDate from = date(parameters.getOrDefault("from", ""));
        LocalDate to = date(parameters.getOrDefault("to", ""));
        if (from != null && to != null && from.isAfter(to)) {
            throw new FormException("Конец периода должен быть не раньше начала");
        }
        return schedule.calls().stream()
                .filter(c -> c.vessel.name.toLowerCase(Locale.ROOT).contains(query)
                        || c.vessel.code.toLowerCase(Locale.ROOT).contains(query))
                .filter(c -> berth.isBlank() || c.berth.id.toString().equals(berth))
                .filter(c -> status.isBlank() || c.getStatus().equals(status))
                .filter(c -> from == null || !c.plannedArrival.toLocalDate().isBefore(from))
                .filter(c -> to == null || !c.plannedArrival.toLocalDate().isAfter(to))
                .toList();
    }

    @GetMapping("/vessels")
    String vessels(Model model) {
        model.addAttribute("vessels", schedule.vessels());
        return "vessels";
    }

    @GetMapping("/vessels/{id}")
    String vessel(@PathVariable long id, Model model) {
        model.addAttribute("vessel", schedule.vessel(id));
        model.addAttribute("calls", schedule.calls().stream().filter(c -> c.vessel.id == id).toList());
        return "vessel";
    }

    @GetMapping("/berths")
    String berths(Model model) {
        model.addAttribute("berths", schedule.berths());
        return "berths";
    }

    @GetMapping("/dispatch/call")
    String callForm(@RequestParam(required = false) Long id, Model model) {
        return editCall(id == null ? new PortCall() : schedule.call(id), model);
    }

    @PostMapping("/dispatch/call")
    String saveCall(@RequestParam(required = false) Long id, @RequestParam long vesselId,
                    @RequestParam long berthId, @RequestParam Map<String, String> form,
                    Model model, RedirectAttributes redirect) {
        PortCall call = new PortCall();
        call.id = id;
        call.vessel = schedule.vessel(vesselId);
        call.berth = schedule.berth(berthId);
        try {
            call.plannedArrival = time(form, "plannedArrival");
            call.plannedDeparture = time(form, "plannedDeparture");
            call.arrivedAt = time(form, "arrivedAt");
            call.mooredAt = time(form, "mooredAt");
            call.departedAt = time(form, "departedAt");
            schedule.saveCall(id, vesselId, berthId, call.plannedArrival, call.plannedDeparture,
                    call.arrivedAt, call.mooredAt, call.departedAt);
        } catch (FormException error) {
            model.addAttribute("message", error.getMessage());
            return editCall(call, model);
        }
        redirect.addFlashAttribute("notice", "Судозаход сохранён.");
        return "redirect:/";
    }

    private String editCall(PortCall call, Model model) {
        model.addAttribute("call", call);
        model.addAttribute("vessels", schedule.vessels());
        model.addAttribute("berths", schedule.berths());
        return "call";
    }

    @PostMapping("/dispatch/call/delete")
    String deleteCall(@RequestParam long id, RedirectAttributes redirect) {
        schedule.delete(PortCall.class, id);
        redirect.addFlashAttribute("notice", "Судозаход удалён.");
        return "redirect:/";
    }

    @GetMapping("/dispatch/{directory:vessel|berth}")
    String catalogForm(@PathVariable String directory, @RequestParam(required = false) Long id, Model model) {
        boolean vessel = directory.equals("vessel");
        if (id == null) return editCatalog(directory, null, "", "", "", "", model);
        if (vessel) {
            Vessel record = schedule.vessel(id);
            return editCatalog(directory, id, record.name, record.code, record.kind, record.flag, model);
        }
        Berth record = schedule.berth(id);
        return editCatalog(directory, id, record.name, record.terminal, record.purpose, "", model);
    }

    @PostMapping("/dispatch/{directory:vessel|berth}")
    String saveCatalog(@PathVariable String directory, @RequestParam(required = false) Long id,
                       @RequestParam String name, @RequestParam String second, @RequestParam String third,
                       @RequestParam(defaultValue = "") String fourth, Model model, RedirectAttributes redirect) {
        try {
            if (directory.equals("vessel")) schedule.saveVessel(id, name, second, third, fourth);
            else schedule.saveBerth(id, name, second, third);
        } catch (FormException | DataIntegrityViolationException error) {
            model.addAttribute("message", error instanceof FormException ? error.getMessage()
                    : "Запись с таким идентификатором или номером уже существует");
            return editCatalog(directory, id, name, second, third, fourth, model);
        }
        redirect.addFlashAttribute("notice", "Запись сохранена.");
        return "redirect:/" + directory + "s";
    }

    private String editCatalog(String directory, Long id, String name, String second, String third,
                               String fourth, Model model) {
        model.addAttribute("directory", directory);
        model.addAttribute("id", id);
        model.addAttribute("fields", List.of(name, second, third, fourth));
        return "catalog-form";
    }

    @PostMapping("/dispatch/{directory:vessel|berth}/delete")
    String deleteCatalog(@PathVariable String directory, @RequestParam long id, RedirectAttributes redirect) {
        try {
            schedule.delete(directory.equals("vessel") ? Vessel.class : Berth.class, id);
            redirect.addFlashAttribute("notice", "Запись удалена.");
        } catch (DataIntegrityViolationException error) {
            redirect.addFlashAttribute("message", "Запись используется в журнале судозаходов.");
        }
        return "redirect:/" + directory + "s";
    }

    @GetMapping("/admin/users")
    String users(Model model, Principal principal) {
        model.addAttribute("users", accounts.list());
        model.addAttribute("currentUser", principal.getName());
        return "users";
    }

    @PostMapping("/admin/users")
    String updateRole(Principal principal, @RequestParam long id, @RequestParam String role,
                      RedirectAttributes redirect) {
        try {
            accounts.changeRole(principal.getName(), id, role);
            redirect.addFlashAttribute("notice", "Роль сохранена.");
        } catch (FormException error) {
            redirect.addFlashAttribute("message", error.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/statistics")
    String statistics(@RequestParam Map<String, String> parameters, Model model) {
        List<PortCall> calls = filteredCalls(parameters);
        OptionalDouble wait = calls.stream().filter(c -> c.arrivedAt != null && c.mooredAt != null)
                .mapToDouble(c -> Duration.between(c.arrivedAt, c.mooredAt).toSeconds() / 60.0).average();
        model.addAttribute("totalUsers", accounts.count());
        model.addAttribute("totalCalls", calls.size());
        model.addAttribute("averageWait", wait.isPresent()
                ? String.format(Locale.forLanguageTag("ru"), "%.1f мин", wait.getAsDouble()) : "Нет данных");
        model.addAttribute("filters", parameters);
        return "statistics";
    }

    @Value("${PORT_AUTHOR_NAME:Не заполнено}")
    private String author;
    @Value("${PORT_AUTHOR_GROUP:Не заполнено}")
    private String group;
    @Value("${PORT_AUTHOR_CONTACT:Не заполнено}")
    private String contact;
    @Value("${PORT_AUTHOR_EXPERIENCE:Не заполнено}")
    private String experience;
    @Value("${PORT_STARTED:04.12.2026}")
    private String started;
    @Value("${PORT_FINISHED:Не заполнено}")
    private String finished;

    @GetMapping("/about")
    String about(Model model) {
        model.addAttribute("author", author);
        model.addAttribute("group", group);
        model.addAttribute("contact", contact);
        model.addAttribute("experience", experience);
        model.addAttribute("started", started);
        model.addAttribute("finished", finished);
        return "about";
    }

    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    @ExceptionHandler(FormException.class)
    String invalid(FormException error, Model model) {
        model.addAttribute("message", error.getMessage());
        return "problem";
    }

    private static LocalDate date(String value) {
        try {
            return value.isBlank() ? null : LocalDate.parse(value);
        } catch (DateTimeParseException error) {
            throw new FormException("Проверьте дату в фильтре");
        }
    }

    private static LocalDateTime time(Map<String, String> form, String field) {
        String value = form.getOrDefault(field, "");
        try {
            return value.isBlank() ? null : LocalDateTime.parse(value);
        } catch (DateTimeParseException error) {
            throw new FormException("Проверьте даты и время судозахода");
        }
    }
}
