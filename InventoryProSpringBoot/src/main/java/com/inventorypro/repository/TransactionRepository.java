package com.inventorypro.repository;

import com.inventorypro.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Integer> {
    List<Transaction> findTop100ByOrderByIdDesc();
    List<Transaction> findAllByOrderByIdDesc();
    List<Transaction> findByProductId(int productId);
}
