package rocks.imsofa.ai.CodeLingo.generators.async;

import rocks.imsofa.ai.CodeLingo.entities.QuestionList;

/**
 * this wrapper is used when other modules have to bypass
 * the cache nature of AsyncQuestionGenerator instances
 * and thus is basically used for testing purpose
 */

public class QuestionGeneratorWrapper {
    public static QuestionList generateQuestionListSync(AsyncQuestionGenerator generator, String topic, int level) throws Exception{
        return generator.generateQuestionListSync(topic, level);
    }
}
