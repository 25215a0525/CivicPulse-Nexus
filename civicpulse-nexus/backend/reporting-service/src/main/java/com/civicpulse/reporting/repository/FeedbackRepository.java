package com.civicpulse.reporting.repository;

import com.civicpulse.reporting.entity.Feedback;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {
    @Query("select avg(feedback.rating) from Feedback feedback")
    Double averageRating();
}
