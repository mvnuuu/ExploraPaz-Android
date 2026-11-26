package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.model.TeacherNoteEntity;
import cl.duoc.mpazpro.backend.repository.TeacherNoteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes")
public class TeacherNoteController {

    private final TeacherNoteRepository repository;

    public TeacherNoteController(TeacherNoteRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<TeacherNoteEntity> findAll() {
        return repository.findAll();
    }

    @PutMapping("/{unitId}")
    public ResponseEntity<TeacherNoteEntity> saveNote(@PathVariable Integer unitId, @RequestBody Map<String, String> body) {
        String note = body.getOrDefault("note", "");
        return ResponseEntity.ok(repository.save(new TeacherNoteEntity(unitId, note)));
    }
}
