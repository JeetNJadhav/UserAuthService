package com.example.userauthservice.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Privileges extends BaseModel{
    @Column(nullable = false, unique = true)
    private String value;
}
