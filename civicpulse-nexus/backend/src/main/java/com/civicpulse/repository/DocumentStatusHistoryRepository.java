package com.civicpulse.repository;

import com.civicpulse.entity.DocumentStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentStatusHistoryRepository extends JpaRepository<DocumentStatusHistory, Long> {
    List<DocumentStatusHistory> findByDocumentIdOrderByCreatedAtAsc(Long documentId);
}
