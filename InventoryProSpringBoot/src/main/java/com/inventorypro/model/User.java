package com.inventorypro.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role;   // ADMIN or STAFF

    public User() {}

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public int    getId()                  { return id; }
    public void   setId(int id)            { this.id = id; }
    public String getUsername()            { return username; }
    public void   setUsername(String u)    { this.username = u; }
    public String getPassword()            { return password; }
    public void   setPassword(String p)    { this.password = p; }
    public String getRole()                { return role; }
    public void   setRole(String r)        { this.role = r; }
}
