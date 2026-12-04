package ru.port;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "port_call")
public class PortCall {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public Vessel vessel;
    @ManyToOne(optional = false)
    public Berth berth;
    public LocalDateTime plannedArrival;
    public LocalDateTime plannedDeparture;
    public LocalDateTime arrivedAt;
    public LocalDateTime mooredAt;
    public LocalDateTime departedAt;

    public String getStatus() {
        if (departedAt != null) return "DEPARTED";
        if (mooredAt != null) return "MOORED";
        if (arrivedAt != null) return "ARRIVED";
        return "EXPECTED";
    }

    public String getStatusLabel() {
        return switch (getStatus()) {
            case "DEPARTED" -> "Ушло";
            case "MOORED" -> "У причала";
            case "ARRIVED" -> "Прибыло";
            default -> "Ожидается";
        };
    }
}
