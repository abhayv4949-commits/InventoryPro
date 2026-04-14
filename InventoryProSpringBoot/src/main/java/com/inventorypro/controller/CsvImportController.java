package com.inventorypro.controller;

import com.inventorypro.model.Product;
import com.inventorypro.repository.ProductRepository;
import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/csvimport")
public class CsvImportController {

    @Autowired private ProductRepository productRepo;
    @Autowired private ProductService    productService;

    @GetMapping
    public String page(HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";
        return "csvimport";
    }

    @PostMapping
    public String importCsv(@RequestParam("csvFile") MultipartFile file,
                            HttpSession session,
                            Model model) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";

        String username = (String) session.getAttribute("username");

        if (file == null || file.isEmpty()) {
            model.addAttribute("importErr", "No file selected.");
            return "csvimport";
        }
        if (!file.getOriginalFilename().toLowerCase().endsWith(".csv")) {
            model.addAttribute("importErr", "Only .csv files are supported.");
            return "csvimport";
        }

        try {
            Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
            CSVParser parser = CSVFormat.DEFAULT
                .withFirstRecordAsHeader()
                .withIgnoreHeaderCase()
                .withTrim()
                .parse(reader);

            List<String> errors  = new ArrayList<>();
            int imported = 0;

            for (CSVRecord record : parser) {
                try {
                    String name = record.get("name");
                    if (name == null || name.isBlank()) continue;

                    int qty = Integer.parseInt(record.isMapped("quantity")
                        ? record.get("quantity") : "0");

                    Product p = new Product();
                    p.setName(name.trim());
                    p.setQuantity(qty);

                    if (record.isMapped("category") && !record.get("category").isBlank())
                        p.setCategory(record.get("category").trim());

                    if (record.isMapped("price") && !record.get("price").isBlank())
                        p.setPrice(Double.parseDouble(record.get("price")));
                    else
                        p.setPrice(0.0);

                    if (record.isMapped("reorder_level") && !record.get("reorder_level").isBlank())
                        p.setReorderLevel(Integer.parseInt(record.get("reorder_level")));
                    else
                        p.setReorderLevel(10);

                    productRepo.save(p);
                    imported++;

                } catch (Exception rowEx) {
                    errors.add("Row " + record.getRecordNumber() + ": " + rowEx.getMessage());
                }
            }

            // Log the import to audit log
            productService.logAudit(username, "CSV_IMPORT",
                "Imported " + imported + " products from CSV: " + file.getOriginalFilename());

            String msg = "Successfully imported " + imported + " products.";
            if (!errors.isEmpty())
                msg += " " + errors.size() + " row(s) skipped.";

            model.addAttribute("importMsg", msg);

        } catch (Exception e) {
            model.addAttribute("importErr", "Import failed: " + e.getMessage());
        }

        return "csvimport";
    }
}
