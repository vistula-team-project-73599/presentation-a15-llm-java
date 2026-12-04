package pl.vistula.quiz.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    // Spring Data derives the SQL from the method names
    List<Quiz> findAllByOrderByCreatedAtDesc();

    List<Quiz> findByDifficultyOrderByCreatedAtDesc(Difficulty difficulty);

    List<Quiz> findByTopicContainingIgnoreCaseOrderByCreatedAtDesc(String topic);

    List<Quiz> findByDifficultyAndTopicContainingIgnoreCaseOrderByCreatedAtDesc(Difficulty difficulty, String topic);

    /** Result row of the statistics query below (an interface projection). */
    interface DifficultyStats {
        String getDifficulty();
        long getQuizzes();
        long getQuestions();
    }

    // Hand-written SQL: JOIN + GROUP BY. LEFT JOIN keeps quizzes that have no questions.
    @Query(nativeQuery = true, value = """
            select q.difficulty         as difficulty,
                   count(distinct q.id) as quizzes,
                   count(qu.id)         as questions
            from quiz q
            left join question qu on qu.quiz_id = q.id
            group by q.difficulty
            order by q.difficulty
            """)
    List<DifficultyStats> statisticsByDifficulty();
}
