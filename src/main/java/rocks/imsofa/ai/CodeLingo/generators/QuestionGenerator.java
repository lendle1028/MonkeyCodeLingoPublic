package rocks.imsofa.ai.CodeLingo.generators;

import rocks.imsofa.ai.CodeLingo.entities.Question;

public interface QuestionGenerator {
    /**
     * generate one question for the given topic and level
     * @param topic
     * @param level
     * @return
     * @throws Exception
     */
    public Question generateQuestion(String topic, int level) throws Exception;
//    public Question generateQuestion(String model, String topic, int level) throws Exception;
}
