package cl.duoc.mpazpro.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_progress")
public class ProgressEntity {

    @Id
    private Integer unitId;

    private boolean read = false;
    private int attempts = 0;
    private int correctCount = 0;
    private int lastChoice = -1;
    private long lastEpoch = 0L;

    @Column(length = 2000)
    private String history = "";

    public ProgressEntity() {}

    public ProgressEntity(Integer unitId, boolean read, int attempts, int correctCount, int lastChoice, long lastEpoch, String history) {
        this.unitId = unitId;
        this.read = read;
        this.attempts = attempts;
        this.correctCount = correctCount;
        this.lastChoice = lastChoice;
        this.lastEpoch = lastEpoch;
        this.history = history != null ? history : "";
    }

    public Integer getUnitId() { return unitId; }
    public void setUnitId(Integer unitId) { this.unitId = unitId; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public int getLastChoice() { return lastChoice; }
    public void setLastChoice(int lastChoice) { this.lastChoice = lastChoice; }
    public long getLastEpoch() { return lastEpoch; }
    public void setLastEpoch(long lastEpoch) { this.lastEpoch = lastEpoch; }
    public String getHistory() { return history; }
    public void setHistory(String history) { this.history = history != null ? history : ""; }
}
