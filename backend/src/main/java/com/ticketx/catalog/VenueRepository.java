package com.ticketx.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VenueRepository extends JpaRepository<Venue, Long> {
    List<Venue> findByCityId(Long cityId);
    Optional<Venue> findByNameIgnoreCaseAndCityId(String name, Long cityId);
}
