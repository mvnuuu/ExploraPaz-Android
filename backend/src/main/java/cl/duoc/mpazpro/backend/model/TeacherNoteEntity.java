package cl.duoc.mpazpro.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "teacher_notes")
public class TeacherNoteEntity {

    @Id
    private Integer unitId;

    @Column(length = 1500)
    private String note = "";

    public TeacherNoteEntity() {}

    public TeacherNoteEntity(Integer unitId, String note) {
        this.unitId = unitId;
        this.note = note != null ? note : "";
    }

    public Integer getUnitId() { return unitId; }
    public void setUnitId(Integer unitId) { this.unitId = unitId; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note != null ? note : ""; }
}
