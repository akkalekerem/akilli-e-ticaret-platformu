package com.eticaret.repository;

import com.eticaret.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY deseni - Veri erişimi bu arayüzlerin arkasına gizlenir.
 * Servis katmanı SQL veya JPA ayrıntısı bilmez; testlerde kolayca mock'lanabilir.
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
