package cl.duoc.mpazpro.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "didactic_units")
public class DidacticUnitEntity {

    @Id
    private Integer id;

    @NotBlank
    private String subject;

    @NotBlank
    private String title;

    @NotBlank
    private String objectiveCode;

    @Column(length = 1000)
    @NotBlank
    private String objective;

    @Column(length = 2000)
    @NotBlank
    private String explanation;

    @Column(length = 1500)
    @NotBlank
    private String example;

    @Column(length = 1000)
    @NotBlank
    private String question;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "unit_choices", joinColumns = @JoinColumn(name = "unit_id"))
    @OrderColumn(name = "choice_order")
    @Column(name = "choice_text")
    private List<String> choices = new ArrayList<>();

    @Min(0)
    @Max(3)
    private int correctChoice;

    private String imagePath = "";

    @NotBlank
    private String status = "BORRADOR";

    public DidacticUnitEntity() {}

    public DidacticUnitEntity(Integer id, String subject, String title, String objectiveCode,
                              String objective, String explanation, String example, String question,
                              List<String> choices, int correctChoice, String imagePath, String status) {
        this.id = id;
        this.subject = subject;
        this.title = title;
        this.objectiveCode = objectiveCode;
        this.objective = objective;
        this.explanation = explanation;
        this.example = example;
        this.question = question;
        this.choices = new ArrayList<>(choices);
        this.correctChoice = correctChoice;
        this.imagePath = imagePath != null ? imagePath : "";
        this.status = status != null ? status : "BORRADOR";
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getObjectiveCode() { return objectiveCode; }
    public void setObjectiveCode(String objectiveCode) { this.objectiveCode = objectiveCode; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getExample() { return example; }
    public void setExample(String example) { this.example = example; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public List<String> getChoices() { return choices; }
    public void setChoices(List<String> choices) { this.choices = choices != null ? new ArrayList<>(choices) : new ArrayList<>(); }
    public int getCorrectChoice() { return correctChoice; }
    public void setCorrectChoice(int correctChoice) { this.correctChoice = correctChoice; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath != null ? imagePath : ""; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
