package com.cs7.hcm.employment.employment;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PositionRepository extends JpaRepository<Position, Integer> {

    List<Position> findAllByOrderByName();

    Optional<Position> findByNameIgnoreCase(String name);
}
