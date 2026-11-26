package cl.duoc.mpazpro.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Entity
@Table(name = "assignments")
public class AssignmentEntity {

    @Id
    private Integer unitId;

    @Min(1)
    @Max(5)
    private int maxAttempts = 2;

    private boolean assigned = false;
    private String startDate = "";
    private String endDate = "";

    public AssignmentEntity() {}

    public AssignmentEntity(Integer unitId, int maxAttempts, boolean assigned, String startDate, String endDate) {
        this.unitId = unitId;
        this.maxAttempts = maxAttempts;
        this.assigned = assigned;
        this.startDate = startDate != null ? startDate : "";
        this.endDate = endDate != null ? endDate : "";
    }

    public Integer getUnitId() { return unitId; }
    public void setUnitId(Integer unitId) { this.unitId = unitId; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public boolean isAssigned() { return assigned; }
    public void setAssigned(boolean assigned) { this.assigned = assigned; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate != null ? startDate : ""; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate != null ? endDate : ""; }
}
