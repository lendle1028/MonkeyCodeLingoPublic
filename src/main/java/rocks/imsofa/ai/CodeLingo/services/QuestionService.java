package rocks.imsofa.ai.CodeLingo.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import rocks.imsofa.ai.CodeLingo.entities.Question;
import rocks.imsofa.ai.CodeLingo.generators.QuestionGenerator;
import rocks.imsofa.ai.CodeLingo.generators.QuestionGenerators;

@Service
public class QuestionService {
    @Autowired
    private QuestionGenerators questionGenerators;

    public QuestionGenerator getQuestionGenerator(String language){
        return questionGenerators.getQuestionGenerator(language);
    }

    public Question generateQuestion(String language, String topic, int level) throws Exception {
        return questionGenerators.getQuestionGenerator(language).generateQuestion(topic, level);
    }
}
