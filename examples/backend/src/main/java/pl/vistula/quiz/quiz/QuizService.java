package pl.vistula.quiz.quiz;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.quiz.ai.GeneratedQuiz;
import pl.vistula.quiz.ai.InvalidAiOutputException;
import pl.vistula.quiz.ai.QuizGenerator;
import pl.vistula.quiz.ai.QuizOutputValidator;
import pl.vistula.quiz.quiz.QuizDtos.DifficultyRow;
import pl.vistula.quiz.quiz.QuizDtos.GenerateQuizRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuestionRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuestionResponse;
import pl.vistula.quiz.quiz.QuizDtos.QuizDetail;
import pl.vistula.quiz.quiz.QuizDtos.QuizRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuizSummary;
import pl.vistula.quiz.quiz.QuizDtos.StatsResponse;

import java.util.List;

/**
 * Business logic: controller -> SERVICE -> repository / AI generator.
 * Generation flow: call the model -> validate the answer -> retry once if invalid -> save.
 */
@Service
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);
    static final int MAX_ATTEMPTS = 2;

    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final QuizGenerator generator;
    private final QuizOutputValidator validator;

    public QuizService(QuizRepository quizzes, QuestionRepository questions,
                       QuizGenerator generator, QuizOutputValidator validator) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.generator = generator;
        this.validator = validator;
    }

    // ---------- AI generation ----------

    // Not @Transactional on purpose: we must not keep a database transaction open
    // during a slow network call to the model. Only the final save touches the database.
    public QuizDetail generate(GenerateQuizRequest request) {
        String lastRaw = null;
        List<String> lastProblems = List.of();

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                QuizGenerator.GenerationResult result =
                        generator.generate(request.topic().trim(), request.difficulty(), request.questionCount());
                List<String> problems = validator.validate(result.quiz(), request.questionCount());
                if (problems.isEmpty()) {
                    Quiz saved = quizzes.save(toEntity(result, request));
                    log.info("Generated quiz {} on attempt {}", saved.getId(), attempt);
                    return QuizDtos.toDetail(saved);
                }
                log.warn("Attempt {}: model output rejected: {}", attempt, problems);
                lastRaw = result.rawResponse();
                lastProblems = problems;
            } catch (InvalidAiOutputException e) {
                log.warn("Attempt {}: {}", attempt, e.getMessage());
                lastRaw = e.getRawResponse();
                lastProblems = e.getProblems();
            }
        }
        throw new InvalidAiOutputException(
                "The model returned an invalid quiz " + MAX_ATTEMPTS + " times. Please try again.",
                lastRaw, lastProblems);
    }

    private Quiz toEntity(QuizGenerator.GenerationResult result, GenerateQuizRequest request) {
        GeneratedQuiz generated = result.quiz();
        Quiz quiz = new Quiz(generated.title().trim(), request.topic().trim(), request.difficulty(),
                generator.modelName(), truncate(result.rawResponse(), 20000));
        for (GeneratedQuiz.GeneratedQuestion q : generated.questions()) {
            List<String> o = q.options();
            quiz.addQuestion(new Question(q.question().trim(), o.get(0).trim(), o.get(1).trim(), o.get(2).trim(),
                    o.get(3).trim(), q.correctAnswer().trim().toUpperCase(), q.explanation()));
        }
        return quiz;
    }

    // ---------- quizzes CRUD ----------

    @Transactional(readOnly = true)
    public List<QuizSummary> list(Difficulty difficulty, String topic) {
        boolean hasTopic = topic != null && !topic.isBlank();
        List<Quiz> result;
        if (difficulty != null && hasTopic) {
            result = quizzes.findByDifficultyAndTopicContainingIgnoreCaseOrderByCreatedAtDesc(difficulty, topic.trim());
        } else if (difficulty != null) {
            result = quizzes.findByDifficultyOrderByCreatedAtDesc(difficulty);
        } else if (hasTopic) {
            result = quizzes.findByTopicContainingIgnoreCaseOrderByCreatedAtDesc(topic.trim());
        } else {
            result = quizzes.findAllByOrderByCreatedAtDesc();
        }
        return result.stream().map(QuizDtos::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public QuizDetail get(Long id) {
        return QuizDtos.toDetail(findQuiz(id));
    }

    /** Create a quiz by hand (no AI); questions are added afterwards. */
    @Transactional
    public QuizDetail create(QuizRequest request) {
        Quiz quiz = new Quiz(request.title().trim(), request.topic().trim(), request.difficulty(), "manual", null);
        return QuizDtos.toDetail(quizzes.save(quiz));
    }

    @Transactional
    public QuizDetail update(Long id, QuizRequest request) {
        Quiz quiz = findQuiz(id);
        quiz.setTitle(request.title().trim());
        quiz.setTopic(request.topic().trim());
        quiz.setDifficulty(request.difficulty());
        return QuizDtos.toDetail(quiz);   // changes are saved automatically at commit (dirty checking)
    }

    @Transactional
    public void delete(Long id) {
        quizzes.delete(findQuiz(id));     // ON DELETE CASCADE / orphanRemoval removes its questions
    }

    // ---------- questions ----------

    @Transactional
    public QuestionResponse addQuestion(Long quizId, QuestionRequest r) {
        Quiz quiz = findQuiz(quizId);
        Question question = new Question(r.text().trim(), r.optionA().trim(), r.optionB().trim(), r.optionC().trim(),
                r.optionD().trim(), r.correctOption(), r.explanation());
        quiz.addQuestion(question);
        quizzes.saveAndFlush(quiz);       // flush so the new question gets its generated id
        return QuizDtos.toResponse(question);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, QuestionRequest r) {
        Question question = questions.findById(id)
                .orElseThrow(() -> new NotFoundException("Question " + id + " not found"));
        question.update(r.text().trim(), r.optionA().trim(), r.optionB().trim(), r.optionC().trim(),
                r.optionD().trim(), r.correctOption(), r.explanation());
        return QuizDtos.toResponse(question);
    }

    @Transactional
    public void deleteQuestion(Long id) {
        Question question = questions.findById(id)
                .orElseThrow(() -> new NotFoundException("Question " + id + " not found"));
        question.getQuiz().getQuestions().remove(question);   // orphanRemoval deletes the row
    }

    // ---------- statistics (hand-written SQL) ----------

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        List<DifficultyRow> rows = quizzes.statisticsByDifficulty().stream()
                .map(s -> new DifficultyRow(s.getDifficulty(), s.getQuizzes(), s.getQuestions()))
                .toList();
        return new StatsResponse(quizzes.count(), questions.count(), rows);
    }

    private Quiz findQuiz(Long id) {
        return quizzes.findById(id).orElseThrow(() -> new NotFoundException("Quiz " + id + " not found"));
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
