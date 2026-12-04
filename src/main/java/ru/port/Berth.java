package ru.port;

import jakarta.persistence.*;

@Entity
@Table(name = "berth")
public class Berth {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String name;
    public String terminal;
    public String purpose;

}
