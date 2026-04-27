package project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import project.entity.Trip;
import project.entity.User;
import java.util.List;

public interface TripRepo extends JpaRepository<Trip, Long> {
    List<Trip> findByUser(User user);
}