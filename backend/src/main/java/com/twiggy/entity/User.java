package com.twiggy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true)
    private String email;          // null for eval-token users

    private String passwordHash;   // null for eval-token users

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Diet diet;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> allergens;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String address;

    private double lat;
    private double lng;
    private int budget;            // rupees

    protected User() {
        // needed by JPA
    }

    public User(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public void setProfile(Diet diet, List<String> allergens, String city, String address,
                           double lat, double lng, int budget) {
        this.diet = diet;
        this.allergens = allergens;
        this.city = city;
        this.address = address;
        this.lat = lat;
        this.lng = lng;
        this.budget = budget;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Diet getDiet() { return diet; }
    public List<String> getAllergens() { return allergens; }
    public String getCity() { return city; }
    public String getAddress() { return address; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public int getBudget() { return budget; }
}
