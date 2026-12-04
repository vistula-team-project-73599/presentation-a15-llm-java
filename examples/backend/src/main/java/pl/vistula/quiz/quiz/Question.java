package pl.vistula.quiz.quiz;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One row of the QUESTION table. Many questions belong to one quiz (column quiz_id). */
@Entity
@Table(name = "question")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id")          // the FOREIGN KEY column
    private Quiz quiz;

    @Column(name = "sort_order")
    private int sortOrder;

    @Column(name = "question_text")
    private String text;

    @Column(name = "option_a") private String optionA;
    @Column(name = "option_b") private String optionB;
    @Column(name = "option_c") private String optionC;
    @Column(name = "option_d") private String optionD;

    @Column(name = "correct_option")
    private String correctOption;          // "A", "B", "C" or "D"

    private String explanation;

    protected Question() {
    }

    public Question(String text, String optionA, String optionB, String optionC, String optionD,
                    String correctOption, String explanation) {
        update(text, optionA, optionB, optionC, optionD, correctOption, explanation);
    }

    public void update(String text, String optionA, String optionB, String optionC, String optionD,
                       String correctOption, String explanation) {
        this.text = text;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctOption = correctOption;
        this.explanation = explanation;
    }

    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public int getSortOrder() { return sortOrder; }
    void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getText() { return text; }
    public String getOptionA() { return optionA; }
    public String getOptionB() { return optionB; }
    public String getOptionC() { return optionC; }
    public String getOptionD() { return optionD; }
    public String getCorrectOption() { return correctOption; }
    public String getExplanation() { return explanation; }
}
