package com.lattecosmos.brb.dates;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One email address per person (ME / HIM). */
@Entity
@Table(name = "contact")
public class Contact {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 8)
    private Person person;

    @Column(nullable = false, length = 254)
    private String email;

    protected Contact() {
        // for JPA
    }

    public Contact(Person person, String email) {
        this.person = person;
        this.email = email;
    }

    public Person getPerson() {
        return person;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
