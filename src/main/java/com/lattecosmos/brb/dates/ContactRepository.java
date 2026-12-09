package com.lattecosmos.brb.dates;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, Person> {
}
