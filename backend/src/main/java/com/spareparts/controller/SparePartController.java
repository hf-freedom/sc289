package com.spareparts.controller;

import com.spareparts.model.SparePart;
import com.spareparts.service.SparePartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/spare-parts")
@CrossOrigin(origins = "*")
public class SparePartController {

    @Autowired
    private SparePartService sparePartService;

    @GetMapping
    public ResponseEntity<List<SparePart>> getAllSpareParts() {
        return ResponseEntity.ok(sparePartService.getAllSpareParts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getSparePartById(@PathVariable String id) {
        return ResponseEntity.ok(sparePartService.getSparePartWithDetails(id));
    }

    @PostMapping
    public ResponseEntity<SparePart> createSparePart(@RequestBody SparePart sparePart) {
        return ResponseEntity.ok(sparePartService.createSparePart(sparePart));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SparePart> updateSparePart(
            @PathVariable String id,
            @RequestBody SparePart sparePart) {
        return ResponseEntity.ok(sparePartService.updateSparePart(id, sparePart));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSparePart(@PathVariable String id) {
        sparePartService.deleteSparePart(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/stock-in")
    public ResponseEntity<SparePart> stockIn(
            @PathVariable String id,
            @RequestBody Map<String, Integer> request) {
        int quantity = request.get("quantity");
        return ResponseEntity.ok(sparePartService.stockIn(id, quantity));
    }

    @GetMapping("/{id}/substitutes")
    public ResponseEntity<List<SparePart>> getSubstitutes(@PathVariable String id) {
        return ResponseEntity.ok(sparePartService.getSubstitutes(id));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<SparePart>> getLowStockSpareParts() {
        return ResponseEntity.ok(sparePartService.getLowStockSpareParts());
    }
}
