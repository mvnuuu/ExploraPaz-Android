package cl.duoc.mpazpro.backend.repository;

import cl.duoc.mpazpro.backend.model.TeacherNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherNoteRepository extends JpaRepository<TeacherNoteEntity, Integer> {
}
