package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.model.ProgressEntity;
import cl.duoc.mpazpro.backend.repository.ProgressRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressRepository repository;

    public ProgressController(ProgressRepository repository) {
        this.repository = repository;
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

    @PostMapping("/{unitId}/attempt")
    public ResponseEntity<ProgressEntity> recordAttempt(@PathVariable Integer unitId, @RequestBody Map<String, Object> body) {
        int choice = ((Number) body.getOrDefault("choice", -1)).intValue();
        boolean correct = Boolean.TRUE.equals(body.get("correct"));
        if (choice < 0 || choice > 3) {
            return ResponseEntity.badRequest().build();
        }
        ProgressEntity progress = repository.findById(unitId)
                .orElse(new ProgressEntity(unitId, true, 0, 0, -1, 0L, ""));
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
