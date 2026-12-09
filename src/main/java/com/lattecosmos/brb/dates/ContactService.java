package com.lattecosmos.brb.dates;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContactService {

    public record Contacts(String me, String him) {
    }

    private final ContactRepository repository;

    public ContactService(ContactRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Contacts get() {
        return new Contacts(emailOf(Person.ME), emailOf(Person.HIM));
    }

    /** A blank value removes that address. */
    @Transactional
    public Contacts save(String me, String him) {
        put(Person.ME, me);
        put(Person.HIM, him);
        return get();
    }

    /** Everyone who should get date emails. */
    @Transactional(readOnly = true)
    public List<String> recipients() {
        return repository.findAll().stream().map(Contact::getEmail).distinct().toList();
    }

    private void put(Person person, String email) {
        if (email == null || email.isBlank()) {
            repository.deleteById(person);
        } else {
            repository.save(new Contact(person, email.strip().toLowerCase()));
        }
    }

    private String emailOf(Person person) {
        return repository.findById(person).map(Contact::getEmail).orElse(null);
    }
}
