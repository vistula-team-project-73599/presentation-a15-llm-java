package pl.vistula.quiz.quiz;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One row of the QUIZ table. A quiz owns its questions (one-to-many). */
@Entity
@Table(name = "quiz")
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private String topic;

    @Enumerated(EnumType.STRING)   // stored as 'EASY' / 'MEDIUM' / 'HARD'
    private Difficulty difficulty;

    private String model;

    @Column(name = "raw_response")
    private String rawResponse;

    @Column(name = "created_at")
    private Instant createdAt;

    // mappedBy = the field in Question that holds the foreign key.
    // cascade + orphanRemoval: saving/deleting a quiz also saves/deletes its questions.
    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<Question> questions = new ArrayList<>();

    protected Quiz() {
    }

    public Quiz(String title, String topic, Difficulty difficulty, String model, String rawResponse) {
        this.title = title;
        this.topic = topic;
        this.difficulty = difficulty;
        this.model = model;
        this.rawResponse = rawResponse;
        this.createdAt = Instant.now();
    }

    /** Keeps both sides of the relationship in sync. */
    public void addQuestion(Question question) {
        question.setQuiz(this);
        question.setSortOrder(questions.size() + 1);
        questions.add(question);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public String getModel() { return model; }
    public String getRawResponse() { return rawResponse; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Question> getQuestions() { return questions; }
}
