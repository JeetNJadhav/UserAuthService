package com.example.userauthservice.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class UserSession extends BaseModel{

    @Column(nullable = false, unique = true)
    private String token;

    @Column(nullable = false)
    private Long expiry;

    @ManyToOne
    private User user;
}
