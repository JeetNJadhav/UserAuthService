package com.example.userauthservice.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class PasswordResetToken extends BaseModel{
    @Column(nullable = false, unique = true)
    private String tokenHash;

    @Column(nullable = false)
    private Long expiry;

    @ManyToOne(optional = false)
    private User user;
}
