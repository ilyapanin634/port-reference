package ru.port;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String username;
    public String passwordHash;
    public String role;

}
