package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.model.AssignmentEntity;
import cl.duoc.mpazpro.backend.model.DidacticUnitEntity;
import cl.duoc.mpazpro.backend.model.ProgressEntity;
import cl.duoc.mpazpro.backend.repository.AssignmentRepository;
import cl.duoc.mpazpro.backend.repository.DidacticUnitRepository;
import cl.duoc.mpazpro.backend.repository.ProgressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressRepository repository;
    private final DidacticUnitRepository unitRepository;
    private final AssignmentRepository assignmentRepository;

    public ProgressController(ProgressRepository repository,
                              DidacticUnitRepository unitRepository,
                              AssignmentRepository assignmentRepository) {
        this.repository = repository;
        this.unitRepository = unitRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @GetMapping
    public List<ProgressEntity> findAll() {
        return repository.findAll();
    }

    @PostMapping("/{unitId}/read")
    public ResponseEntity<ProgressEntity> markRead(@PathVariable Integer unitId) {
        ProgressEntity progress = repository.findById(unitId)
                .orElse(new ProgressEntity(unitId, false, 0, 0, -1, 0L, ""));
        progress.setRead(true);
        return ResponseEntity.ok(repository.save(progress));
    }

    /**
     * Registra un intento del estudiante.
     * El servidor NO confía en el cliente: calcula si la alternativa es correcta
     * con la unidad guardada y rechaza el intento si supera el máximo asignado.
     */
    @PostMapping("/{unitId}/attempt")
    public ResponseEntity<ProgressEntity> recordAttempt(@PathVariable Integer unitId, @RequestBody Map<String, Object> body) {
        Object rawChoice = body.get("choice");
        int choice = rawChoice instanceof Number ? ((Number) rawChoice).intValue() : -1;
        if (choice < 0 || choice > 3) {
            return ResponseEntity.badRequest().build();
        }
        DidacticUnitEntity unit = unitRepository.findById(unitId).orElse(null);
        AssignmentEntity assignment = assignmentRepository.findById(unitId).orElse(null);
        if (unit == null || assignment == null || !assignment.isAssigned()) {
            return ResponseEntity.notFound().build();
        }
        ProgressEntity progress = repository.findById(unitId)
                .orElse(new ProgressEntity(unitId, true, 0, 0, -1, 0L, ""));
        if (progress.getAttempts() >= assignment.getMaxAttempts()) {
            // 409 Conflict: el estudiante ya usó todos sus intentos.
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        boolean correct = choice == unit.getCorrectChoice();
        long now = System.currentTimeMillis();
        progress.setAttempts(progress.getAttempts() + 1);
        if (correct) {
            progress.setCorrectCount(progress.getCorrectCount() + 1);
        }
        progress.setLastChoice(choice);
        progress.setLastEpoch(now);
        String earlier = progress.getHistory();
        progress.setHistory(earlier == null || earlier.isBlank() ? now + ":" + choice : earlier + ";" + now + ":" + choice);
        return ResponseEntity.ok(repository.save(progress));
    }
}
