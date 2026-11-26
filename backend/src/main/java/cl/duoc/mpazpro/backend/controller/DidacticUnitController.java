package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.model.DidacticUnitEntity;
import cl.duoc.mpazpro.backend.repository.DidacticUnitRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/units")
public class DidacticUnitController {

    private final DidacticUnitRepository repository;

    public DidacticUnitController(DidacticUnitRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<DidacticUnitEntity> findAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DidacticUnitEntity> findById(@PathVariable Integer id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<DidacticUnitEntity> create(@Valid @RequestBody DidacticUnitEntity unit) {
        if (unit.getId() == null || unit.getId() == 0) {
            int nextId = repository.findAll().stream()
                    .mapToInt(DidacticUnitEntity::getId)
                    .max()
                    .orElse(0) + 1;
            unit.setId(nextId);
        }
        return ResponseEntity.ok(repository.save(unit));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DidacticUnitEntity> update(@PathVariable Integer id, @Valid @RequestBody DidacticUnitEntity unit) {
        unit.setId(id);
        return ResponseEntity.ok(repository.save(unit));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DidacticUnitEntity> updateStatus(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        if (newStatus == null || newStatus.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return repository.findById(id)
                .map(existing -> {
                    existing.setStatus(newStatus);
                    return ResponseEntity.ok(repository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
