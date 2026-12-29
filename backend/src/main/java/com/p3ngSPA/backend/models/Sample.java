package com.p3ngSPA.backend.models;

import jakarta.persistence.Entity;
import lombok.Data;
import jakarta.persistence.Id;

@Entity
@Data
public class Sample {
    @Id
    Integer uniqueIdentifier;

    String firstName;
    String lastName;
}
