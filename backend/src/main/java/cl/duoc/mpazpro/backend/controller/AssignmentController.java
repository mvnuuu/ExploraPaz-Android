package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.model.AssignmentEntity;
import cl.duoc.mpazpro.backend.repository.AssignmentRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentRepository repository;

    public AssignmentController(AssignmentRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AssignmentEntity> findAll() {
        return repository.findAll();
    }

    @PutMapping("/{unitId}")
    public ResponseEntity<AssignmentEntity> upsert(@PathVariable Integer unitId, @Valid @RequestBody AssignmentEntity assignment) {
        assignment.setUnitId(unitId);
        return ResponseEntity.ok(repository.save(assignment));
    }
}
