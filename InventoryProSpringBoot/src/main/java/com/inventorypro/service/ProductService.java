package com.inventorypro.service;

import com.inventorypro.model.*;
import com.inventorypro.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    @Autowired private ProductRepository     productRepo;
    @Autowired private UserRepository        userRepo;
    @Autowired private TransactionRepository transRepo;
    @Autowired private AuditLogRepository    auditRepo;
    public List<Product> getAllProducts() {
        return productRepo.findAll();
    }
    public List<Product> searchProducts(String keyword) {
        return productRepo.findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(
                keyword, keyword);
    }
    public Optional<Product> getProductById(int id) {
        return productRepo.findById(id);
    }
    @Transactional
    public Product saveProduct(Product p) {
        return productRepo.save(p);
    }
    @Transactional
    public void deleteProduct(int id) {
        productRepo.deleteById(id);
    }
    public Optional<User> validateUser(String username, String password) {
        return userRepo.findByUsernameAndPassword(username, password);
    }
    public Optional<User> findUser(String username) {
        return userRepo.findByUsername(username);
    }
    public List<Transaction> getAllTransactions() {
        return transRepo.findTop100ByOrderByIdDesc();
    }
    @Transactional
    public void addTransaction(int productId, String type, int qty,
                               String user, String note) {
        transRepo.save(new Transaction(productId, type, qty, user, note));
    }

    // ── Audit Logs ────────────────────────────────────────

    public List<AuditLog> getAllAuditLogs() {
        return auditRepo.findTop100ByOrderByIdDesc();
    }

    @Transactional
    public void logAudit(String username, String action, String description) {
        auditRepo.save(new AuditLog(username, action, description));
    }
}
