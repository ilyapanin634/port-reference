package ru.port;

import jakarta.persistence.*;

@Entity
@Table(name = "vessel")
public class Vessel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String name;
    public String code;
    public String kind;
    public String flag;

}
